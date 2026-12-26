import { IntruderLogEntry, VaultMediaItem } from '../types/launcher';
import {
  decryptBytesWithKey,
  encryptBytesWithKey,
  getOrCreateLocalAesKey,
  normalizeRecoveryKey,
  packPortableVaultBlob,
  unpackPortableVaultBlob,
} from './vaultCrypto';

const DB_NAME = 'glassvault_encrypted_db';
const DB_VERSION = 1;
const STORE_MEDIA = 'vault_media';
const STORE_META = 'vault_meta';
const STORE_INTRUDERS = 'intruder_logs';

function openVaultDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_MEDIA)) db.createObjectStore(STORE_MEDIA);
      if (!db.objectStoreNames.contains(STORE_META)) db.createObjectStore(STORE_META);
      if (!db.objectStoreNames.contains(STORE_INTRUDERS)) db.createObjectStore(STORE_INTRUDERS);
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

async function idbGet<T>(storeName: string, key: string): Promise<T | undefined> {
  const db = await openVaultDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(storeName, 'readonly');
    const req = tx.objectStore(storeName).get(key);
    req.onsuccess = () => resolve(req.result as T | undefined);
    req.onerror = () => reject(req.error);
  });
}

async function idbPut(storeName: string, key: string, value: unknown): Promise<void> {
  const db = await openVaultDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(storeName, 'readwrite');
    tx.objectStore(storeName).put(value, key);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

async function idbDelete(storeName: string, key: string): Promise<void> {
  const db = await openVaultDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(storeName, 'readwrite');
    tx.objectStore(storeName).delete(key);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

async function idbGetAll<T>(storeName: string): Promise<T[]> {
  const db = await openVaultDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(storeName, 'readonly');
    const req = tx.objectStore(storeName).getAll();
    req.onsuccess = () => resolve((req.result as T[]) || []);
    req.onerror = () => reject(req.error);
  });
}

function bytesToBase64(bytes: Uint8Array): string {
  const chunk = 0x8000;
  const parts: string[] = [];
  for (let i = 0; i < bytes.length; i += chunk) {
    parts.push(String.fromCharCode(...bytes.subarray(i, i + chunk)));
  }
  return btoa(parts.join(''));
}

function base64ToBytes(b64: string): Uint8Array {
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

/**
 * Strips EXIF metadata from images by re-encoding through an offscreen canvas.
 */
async function stripExifInMemory(
  bytes: Uint8Array,
  mimeType: string
): Promise<{ clean: Uint8Array; stripped: boolean }> {
  if (!mimeType.startsWith('image/')) return { clean: bytes, stripped: false };
  try {
    const blob = new Blob([new Uint8Array(bytes)], { type: mimeType });
    const bitmap = await createImageBitmap(blob);
    const canvas = document.createElement('canvas');
    canvas.width = bitmap.width;
    canvas.height = bitmap.height;
    const ctx = canvas.getContext('2d');
    if (!ctx) return { clean: bytes, stripped: false };
    ctx.drawImage(bitmap, 0, 0);
    bitmap.close();
    const outMime = mimeType.includes('png') ? 'image/png' : 'image/jpeg';
    const cleanBlob: Blob | null = await new Promise((resolve) =>
      canvas.toBlob(resolve, outMime, 0.94)
    );
    if (!cleanBlob) return { clean: bytes, stripped: false };
    const cleanBuf = await cleanBlob.arrayBuffer();
    return { clean: new Uint8Array(cleanBuf), stripped: true };
  } catch {
    return { clean: bytes, stripped: false };
  }
}

export async function listVaultMediaItems(): Promise<VaultMediaItem[]> {
  try {
    const encIndex = await idbGet<Uint8Array>(STORE_META, 'index');
    if (!encIndex) return [];
    const key = await getOrCreateLocalAesKey();
    const dec = await decryptBytesWithKey(encIndex, key);
    const text = new TextDecoder().decode(dec);
    return JSON.parse(text) as VaultMediaItem[];
  } catch {
    return [];
  }
}

async function saveVaultIndex(items: VaultMediaItem[]): Promise<void> {
  const key = await getOrCreateLocalAesKey();
  const payload = new TextEncoder().encode(JSON.stringify(items));
  const enc = await encryptBytesWithKey(payload, key);
  await idbPut(STORE_META, 'index', enc);
}

export async function importMediaFile(file: File): Promise<VaultMediaItem> {
  const buf = await file.arrayBuffer();
  const raw = new Uint8Array(buf);
  const mime = file.type || 'application/octet-stream';
  const { clean, stripped } = await stripExifInMemory(raw, mime);

  const id = crypto.randomUUID();
  const key = await getOrCreateLocalAesKey();
  const encrypted = await encryptBytesWithKey(clean, key);
  await idbPut(STORE_MEDIA, id, encrypted);

  const item: VaultMediaItem = {
    id,
    originalName: file.name,
    mimeType: mime,
    sizeBytes: clean.byteLength,
    addedAtEpochMs: Date.now(),
    exifStripped: stripped,
  };
  const updated = [...(await listVaultMediaItems()), item];
  await saveVaultIndex(updated);
  return item;
}

export async function decryptMediaObjectUrl(itemId: string, mimeType: string): Promise<string | null> {
  const encrypted = await idbGet<Uint8Array>(STORE_MEDIA, itemId);
  if (!encrypted) return null;
  const key = await getOrCreateLocalAesKey();
  const plain = await decryptBytesWithKey(encrypted, key);
  const blob = new Blob([new Uint8Array(plain)], { type: mimeType });
  return URL.createObjectURL(blob);
}

export async function deleteVaultMediaItem(itemId: string): Promise<void> {
  await idbDelete(STORE_MEDIA, itemId);
  const updated = (await listVaultMediaItems()).filter((x) => x.id !== itemId);
  await saveVaultIndex(updated);
}

export async function exportPortableVaultArchive(passphrase: string): Promise<{ blob: Blob; count: number }> {
  if (passphrase.length < 4) throw new Error('Passphrase must be at least 4 characters');
  const items = await listVaultMediaItems();
  const key = await getOrCreateLocalAesKey();
  const exported: Array<Record<string, unknown>> = [];

  for (const item of items) {
    const encrypted = await idbGet<Uint8Array>(STORE_MEDIA, item.id);
    if (!encrypted) continue;
    const plain = await decryptBytesWithKey(encrypted, key);
    exported.push({
      id: item.id,
      name: item.originalName,
      mime: item.mimeType,
      addedAt: item.addedAtEpochMs,
      exifStripped: item.exifStripped,
      dataB64: bytesToBase64(plain),
    });
  }

  const payload = new TextEncoder().encode(JSON.stringify({ items: exported }));
  const packed = await packPortableVaultBlob(payload, passphrase);
  return {
    blob: new Blob([new Uint8Array(packed)], { type: 'application/octet-stream' }),
    count: exported.length,
  };
}

export async function importPortableVaultArchive(file: File, passphrase: string): Promise<number> {
  const blobBytes = new Uint8Array(await file.arrayBuffer());
  const plain = await unpackPortableVaultBlob(blobBytes, passphrase);
  const parsed = JSON.parse(new TextDecoder().decode(plain)) as {
    items: Array<{
      name: string;
      mime: string;
      addedAt?: number;
      exifStripped?: boolean;
      dataB64: string;
    }>;
  };
  const key = await getOrCreateLocalAesKey();
  const existing = await listVaultMediaItems();
  let count = 0;

  for (const entry of parsed.items || []) {
    const newId = crypto.randomUUID();
    const raw = base64ToBytes(entry.dataB64);
    await idbPut(STORE_MEDIA, newId, await encryptBytesWithKey(raw, key));
    existing.push({
      id: newId,
      originalName: entry.name,
      mimeType: entry.mime || 'application/octet-stream',
      sizeBytes: raw.byteLength,
      addedAtEpochMs: entry.addedAt || Date.now(),
      exifStripped: entry.exifStripped ?? true,
    });
    count++;
  }
  await saveVaultIndex(existing);
  return count;
}

export async function exportRecoveryBackupBlob(recoveryKey: string, contactHint: string): Promise<Blob> {
  const normalized = normalizeRecoveryKey(recoveryKey);
  const payload = new TextEncoder().encode(
    JSON.stringify({
      app: 'GlassVault Launcher',
      developer: 'GETMODDEVICE — Md Jubair',
      exportedAt: Date.now(),
      hint: contactHint,
      recoveryKeyCheck: normalized.slice(-4),
    })
  );
  const packed = await packPortableVaultBlob(payload, normalized);
  return new Blob([new Uint8Array(packed)], { type: 'application/octet-stream' });
}

export async function listIntruderLogs(): Promise<IntruderLogEntry[]> {
  try {
    const all = await idbGetAll<IntruderLogEntry>(STORE_INTRUDERS);
    return all.sort((a, b) => b.timestampEpochMs - a.timestampEpochMs);
  } catch {
    return [];
  }
}

export async function recordIntruderEvent(failedAttemptCount: number, hasSnapshot = false): Promise<void> {
  const entry: IntruderLogEntry = {
    id: crypto.randomUUID(),
    timestampEpochMs: Date.now(),
    failedAttemptCount,
    hasSnapshot,
  };
  await idbPut(STORE_INTRUDERS, entry.id, entry);
}

export function triggerDownload(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
