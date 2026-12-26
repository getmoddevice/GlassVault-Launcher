/**
 * Local-only cryptographic engine using the Web Crypto API:
 * - Salted PBKDF2-HMAC-SHA256 credential hashing (PIN, Pattern, Recovery Key)
 * - AES-256-GCM encryption/decryption for private vault media (IndexedDB)
 * - Portable passphrase-encrypted .vault archive serialization (GVLT v1 header)
 */

const PBKDF2_ITERATIONS = 120_000;
const VAULT_MAGIC = 'GVLT';
const VAULT_FORMAT_VERSION = 1;
const MASTER_KEY_STORAGE = 'glassvault_master_key_jwk_v1';

function toBase64(bytes: Uint8Array): string {
  let bin = '';
  for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin).replace(/=+$/, '');
}

function fromBase64(b64: string): Uint8Array {
  const padded = b64 + '='.repeat((4 - (b64.length % 4)) % 4);
  const bin = atob(padded);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

export function generateSalt(length = 16): Uint8Array {
  return crypto.getRandomValues(new Uint8Array(length));
}

function timingSafeEqual(a: Uint8Array, b: Uint8Array): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a[i] ^ b[i];
  return diff === 0;
}

async function derivePbkdf2Bits(secret: string, salt: Uint8Array): Promise<Uint8Array> {
  const enc = new TextEncoder();
  const baseKey = await crypto.subtle.importKey(
    'raw',
    enc.encode(secret),
    'PBKDF2',
    false,
    ['deriveBits']
  );
  const saltCopy = new Uint8Array(salt);
  const bits = await crypto.subtle.deriveBits(
    { name: 'PBKDF2', hash: 'SHA-256', salt: saltCopy, iterations: PBKDF2_ITERATIONS },
    baseKey,
    256
  );
  return new Uint8Array(bits);
}

export async function hashSecret(secret: string): Promise<string> {
  const salt = generateSalt(16);
  const derived = await derivePbkdf2Bits(secret, salt);
  return `${toBase64(salt)}:${toBase64(derived)}`;
}

export async function verifySecret(candidate: string, storedSaltedHash: string): Promise<boolean> {
  const parts = storedSaltedHash.split(':');
  if (parts.length !== 2) return false;
  try {
    const salt = fromBase64(parts[0]);
    const expected = fromBase64(parts[1]);
    const actual = await derivePbkdf2Bits(candidate, salt);
    return timingSafeEqual(expected, actual);
  } catch {
    return false;
  }
}

export function generateRecoveryKey(): string {
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  const rand = crypto.getRandomValues(new Uint8Array(24));
  const groups: string[] = [];
  for (let g = 0; g < 6; g++) {
    let part = '';
    for (let i = 0; i < 4; i++) {
      part += alphabet[rand[g * 4 + i] % alphabet.length];
    }
    groups.push(part);
  }
  return groups.join('-');
}

export function normalizeRecoveryKey(input: string): string {
  return input.toUpperCase().replace(/[-\s]/g, '').trim();
}

export async function getOrCreateLocalAesKey(): Promise<CryptoKey> {
  const existing = localStorage.getItem(MASTER_KEY_STORAGE);
  if (existing) {
    try {
      const jwk = JSON.parse(existing) as JsonWebKey;
      return await crypto.subtle.importKey(
        'jwk',
        jwk,
        { name: 'AES-GCM', length: 256 },
        true,
        ['encrypt', 'decrypt']
      );
    } catch {
      // Regenerate if corrupt
    }
  }
  const key = await crypto.subtle.generateKey({ name: 'AES-GCM', length: 256 }, true, [
    'encrypt',
    'decrypt',
  ]);
  const jwk = await crypto.subtle.exportKey('jwk', key);
  localStorage.setItem(MASTER_KEY_STORAGE, JSON.stringify(jwk));
  return key;
}

export async function encryptBytesWithKey(plaintext: Uint8Array, key: CryptoKey): Promise<Uint8Array> {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const ptCopy = new Uint8Array(plaintext);
  const ct = new Uint8Array(
    await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, key, ptCopy)
  );
  const out = new Uint8Array(4 + iv.length + 4 + ct.length);
  const view = new DataView(out.buffer);
  view.setUint32(0, iv.length, false);
  out.set(iv, 4);
  view.setUint32(4 + iv.length, ct.length, false);
  out.set(ct, 8 + iv.length);
  return out;
}

export async function decryptBytesWithKey(blob: Uint8Array, key: CryptoKey): Promise<Uint8Array> {
  const view = new DataView(blob.buffer, blob.byteOffset, blob.byteLength);
  const ivLen = view.getUint32(0, false);
  if (ivLen < 12 || ivLen > 32) throw new Error('Invalid GCM IV length');
  const iv = new Uint8Array(blob.slice(4, 4 + ivLen));
  const ctLen = view.getUint32(4 + ivLen, false);
  if (ctLen <= 0) throw new Error('Invalid ciphertext length');
  const ct = new Uint8Array(blob.slice(8 + ivLen, 8 + ivLen + ctLen));
  const pt = await crypto.subtle.decrypt({ name: 'AES-GCM', iv }, key, ct);
  return new Uint8Array(pt);
}

async function deriveAesKeyFromPassphrase(passphrase: string, salt: Uint8Array): Promise<CryptoKey> {
  const enc = new TextEncoder();
  const baseKey = await crypto.subtle.importKey('raw', enc.encode(passphrase), 'PBKDF2', false, [
    'deriveKey',
  ]);
  const saltCopy = new Uint8Array(salt);
  return crypto.subtle.deriveKey(
    { name: 'PBKDF2', hash: 'SHA-256', salt: saltCopy, iterations: PBKDF2_ITERATIONS },
    baseKey,
    { name: 'AES-GCM', length: 256 },
    false,
    ['encrypt', 'decrypt']
  );
}

export async function packPortableVaultBlob(
  payload: Uint8Array,
  passphrase: string
): Promise<Uint8Array> {
  const salt = generateSalt(16);
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const key = await deriveAesKeyFromPassphrase(passphrase, salt);
  const ptCopy = new Uint8Array(payload);
  const ct = new Uint8Array(await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, key, ptCopy));

  const total = 4 + 4 + 4 + salt.length + 4 + iv.length + 4 + ct.length;
  const out = new Uint8Array(total);
  const view = new DataView(out.buffer);
  let offset = 0;

  for (let i = 0; i < 4; i++) out[offset++] = VAULT_MAGIC.charCodeAt(i);
  view.setUint32(offset, VAULT_FORMAT_VERSION, false);
  offset += 4;
  view.setUint32(offset, salt.length, false);
  offset += 4;
  out.set(salt, offset);
  offset += salt.length;
  view.setUint32(offset, iv.length, false);
  offset += 4;
  out.set(iv, offset);
  offset += iv.length;
  view.setUint32(offset, ct.length, false);
  offset += 4;
  out.set(ct, offset);
  return out;
}

export async function unpackPortableVaultBlob(
  blob: Uint8Array,
  passphrase: string
): Promise<Uint8Array> {
  const view = new DataView(blob.buffer, blob.byteOffset, blob.byteLength);
  let offset = 0;
  const magic = String.fromCharCode(blob[0], blob[1], blob[2], blob[3]);
  offset += 4;
  if (magic !== VAULT_MAGIC) throw new Error('Unsupported vault archive header');

  const version = view.getUint32(offset, false);
  offset += 4;
  if (version !== VAULT_FORMAT_VERSION) throw new Error(`Unsupported vault version: ${version}`);

  const saltLen = view.getUint32(offset, false);
  offset += 4;
  if (saltLen < 8 || saltLen > 64) throw new Error('Invalid salt length');
  const salt = blob.slice(offset, offset + saltLen);
  offset += saltLen;

  const ivLen = view.getUint32(offset, false);
  offset += 4;
  if (ivLen < 12 || ivLen > 32) throw new Error('Invalid IV length');
  const iv = new Uint8Array(blob.slice(offset, offset + ivLen));
  offset += ivLen;

  const ctLen = view.getUint32(offset, false);
  offset += 4;
  if (ctLen <= 0) throw new Error('Invalid payload size');
  const ct = new Uint8Array(blob.slice(offset, offset + ctLen));

  const key = await deriveAesKeyFromPassphrase(passphrase, salt);
  const pt = await crypto.subtle.decrypt({ name: 'AES-GCM', iv }, key, ct);
  return new Uint8Array(pt);
}
