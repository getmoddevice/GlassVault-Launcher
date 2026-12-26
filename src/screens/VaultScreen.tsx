import React, { useRef, useState } from 'react';
import {
  Archive,
  Download,
  Eye,
  EyeOff,
  FileKey2,
  ImagePlus,
  KeyRound,
  Lock,
  LockOpen,
  ShieldAlert,
  Trash2,
  X,
} from 'lucide-react';
import { getStrings } from '../lib/i18n';
import {
  decryptMediaObjectUrl,
  exportPortableVaultArchive,
  exportRecoveryBackupBlob,
  importPortableVaultArchive,
  triggerDownload,
} from '../lib/mediaVaultStore';
import {
  IntruderLogEntry,
  LauncherAppInfo,
  LauncherPreferences,
  VaultMediaItem,
  VaultSecurityState,
} from '../types/launcher';

interface VaultScreenProps {
  vaultState: VaultSecurityState;
  preferences: LauncherPreferences;
  apps: LauncherAppInfo[];
  vaultMedia: VaultMediaItem[];
  intruderLogs: IntruderLogEntry[];
  generatedRecoveryKey: string | null;
  cooldownRemainingSec: number;
  accentColor: string;
  isDark: boolean;
  onConfigureLock: (pin: string, pattern: string) => Promise<void>;
  onAttemptUnlock: (secret: string, isPattern: boolean) => Promise<boolean>;
  onUnlockWithRecoveryKey: (keyInput: string) => Promise<boolean>;
  onLockNow: () => void;
  onHidePackage: (pkg: string) => void;
  onUnhidePackage: (pkg: string) => void;
  onImportMedia: (file: File) => Promise<void>;
  onDeleteMedia: (id: string) => Promise<void>;
  onRefreshVault: () => Promise<void>;
  onRegenerateRecoveryKey: () => Promise<void>;
  onSaveContactHint: (hint: string) => void;
  onUpdateHardening: (patch: Partial<Pick<VaultSecurityState, 'flagSecureEnabled' | 'recentsBlurEnabled' | 'flipToLockEnabled' | 'intruderSelfieOptIn'>>) => void;
  onNotice: (msg: string) => void;
}

type VaultSubTab = 'apps' | 'media' | 'recovery' | 'hardening';

export const VaultScreen: React.FC<VaultScreenProps> = ({
  vaultState,
  preferences,
  apps,
  vaultMedia,
  intruderLogs,
  generatedRecoveryKey,
  cooldownRemainingSec,
  accentColor,
  isDark,
  onConfigureLock,
  onAttemptUnlock,
  onUnlockWithRecoveryKey,
  onLockNow,
  onHidePackage,
  onUnhidePackage,
  onImportMedia,
  onDeleteMedia,
  onRefreshVault,
  onRegenerateRecoveryKey,
  onSaveContactHint,
  onUpdateHardening,
  onNotice,
}) => {
  const s = getStrings(preferences.language);
  const [subTab, setSubTab] = useState<VaultSubTab>('apps');

  // Setup state
  const [setupPin, setSetupPin] = useState('');
  const [setupPattern, setSetupPattern] = useState<number[]>([]);
  const [setupError, setSetupError] = useState('');

  // Unlock state
  const [unlockMode, setUnlockMode] = useState<'pin' | 'pattern' | 'recovery'>('pin');
  const [pinInput, setPinInput] = useState('');
  const [recoveryInput, setRecoveryInput] = useState('');
  const [authError, setAuthError] = useState('');

  // Media vault state
  const mediaInputRef = useRef<HTMLInputElement>(null);
  const archiveInputRef = useRef<HTMLInputElement>(null);
  const [previewItem, setPreviewItem] = useState<{ item: VaultMediaItem; url: string } | null>(null);
  const [archivePass, setArchivePass] = useState('');
  const [archiveDialog, setArchiveDialog] = useState<'export' | 'import' | null>(null);
  const [pendingArchiveFile, setPendingArchiveFile] = useState<File | null>(null);

  // Recovery hint state
  const [hintDraft, setHintDraft] = useState(vaultState.localContactHint);

  const cardSurface = isDark
    ? 'bg-slate-900/55 border-white/15 text-slate-50'
    : 'bg-white/75 border-slate-900/10 text-slate-900';

  const formatBytes = (bytes: number) => {
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  };

  // --- SETUP SCREEN ---
  if (!vaultState.isConfigured) {
    const handleSetup = async (e: React.FormEvent) => {
      e.preventDefault();
      setSetupError('');
      const cleanPin = setupPin.replace(/\D/g, '');
      const patternStr = setupPattern.join('');
      if (cleanPin && (cleanPin.length < 4 || cleanPin.length > 8)) {
        setSetupError('PIN must be 4–8 digits.');
        return;
      }
      if (!cleanPin && patternStr.length < 4) {
        setSetupError('Enter a 4–8 digit PIN or select at least 4 pattern dots.');
        return;
      }
      await onConfigureLock(cleanPin, patternStr);
      setSetupPin('');
      setSetupPattern([]);
    };

    return (
      <div className="mx-auto flex w-full max-w-xl flex-col gap-6 px-4 py-8 sm:px-6">
        <div
          className={`glass-surface rounded-3xl border p-8 flex flex-col gap-6 ${cardSurface}`}
          style={{ borderColor: `${accentColor}50` }}
        >
          <div className="flex items-center gap-3">
            <Lock size={26} style={{ color: accentColor }} />
            <div>
              <h1 className="font-display text-xl font-bold">{s.vaultSetupTitle}</h1>
              <p className="text-xs opacity-70">{s.recoveryZeroBilling}</p>
            </div>
          </div>

          <form onSubmit={handleSetup} className="flex flex-col gap-5">
            <label className="flex flex-col gap-1.5 text-xs font-medium">
              <span>{s.vaultPinLabel}</span>
              <input
                type="password"
                inputMode="numeric"
                maxLength={8}
                value={setupPin}
                onChange={(e) => setSetupPin(e.target.value.replace(/\D/g, ''))}
                placeholder="••••"
                className="rounded-xl border border-white/15 bg-white/5 px-4 py-3 text-base tracking-[0.3em] font-mono-nums outline-none focus:border-cyan-400"
              />
            </label>

            <div className="flex flex-col gap-2">
              <div className="flex items-center justify-between text-xs font-medium">
                <span>{s.vaultPatternLabel} (optional)</span>
                {setupPattern.length > 0 && (
                  <button
                    type="button"
                    onClick={() => setSetupPattern([])}
                    className="opacity-70 hover:underline"
                  >
                    Clear ({setupPattern.length})
                  </button>
                )}
              </div>
              <PatternPad
                selected={setupPattern}
                accentColor={accentColor}
                onToggle={(n) =>
                  setSetupPattern((prev) => (prev.includes(n) ? prev : [...prev, n]))
                }
              />
            </div>

            {setupError && <p className="text-xs font-medium text-rose-400">{setupError}</p>}

            <button
              type="submit"
              className="rounded-xl py-3 text-sm font-semibold text-slate-950 transition-transform active:scale-[0.98]"
              style={{ backgroundColor: accentColor }}
            >
              Create Encrypted Vault
            </button>
          </form>
        </div>
      </div>
    );
  }

  // --- LOCKED GATE ---
  if (!vaultState.isUnlocked) {
    const handlePinSubmit = async (e: React.FormEvent) => {
      e.preventDefault();
      if (cooldownRemainingSec > 0) return;
      setAuthError('');
      const ok = await onAttemptUnlock(pinInput, false);
      if (!ok) {
        setAuthError(`${s.vaultInvalidAuth} (${vaultState.failedAttempts + 1}/5)`);
        setPinInput('');
      }
    };

    const handlePatternUnlock = async (dots: number[]) => {
      if (cooldownRemainingSec > 0 || dots.length < 4) return;
      setAuthError('');
      const ok = await onAttemptUnlock(dots.join(''), true);
      if (!ok) setAuthError(`${s.vaultInvalidAuth} (${vaultState.failedAttempts + 1}/5)`);
    };

    const handleRecoverySubmit = async (e: React.FormEvent) => {
      e.preventDefault();
      setAuthError('');
      const ok = await onUnlockWithRecoveryKey(recoveryInput);
      if (!ok) setAuthError('Recovery key did not match.');
    };

    return (
      <div className="mx-auto flex w-full max-w-md flex-col gap-6 px-4 py-10 sm:px-6">
        <div
          className={`glass-surface rounded-3xl border p-8 flex flex-col gap-5 ${cardSurface}`}
          style={{ borderColor: `${accentColor}50` }}
        >
          <div className="flex flex-col items-center text-center gap-2">
            <div
              className="flex h-14 w-14 items-center justify-center rounded-2xl border"
              style={{ borderColor: accentColor, backgroundColor: `${accentColor}22` }}
            >
              <Lock size={26} style={{ color: accentColor }} />
            </div>
            <h1 className="font-display text-xl font-bold">{s.vaultTitle}</h1>
            <p className="text-xs opacity-70">{s.vaultLockedSubtitle}</p>
          </div>

          {cooldownRemainingSec > 0 && (
            <div className="rounded-xl border border-rose-400/40 bg-rose-500/15 px-4 py-2.5 text-center text-xs font-semibold text-rose-300 font-mono-nums">
              {s.vaultCooldownMsg} {cooldownRemainingSec}s
            </div>
          )}

          {authError && cooldownRemainingSec <= 0 && (
            <div className="text-center text-xs font-medium text-rose-400">{authError}</div>
          )}

          <div className="flex gap-1 rounded-xl bg-black/20 p-1">
            {vaultState.hasPin && (
              <button
                onClick={() => setUnlockMode('pin')}
                className={`flex-1 rounded-lg py-1.5 text-xs font-medium ${
                  unlockMode === 'pin' ? 'text-slate-950' : 'opacity-75'
                }`}
                style={unlockMode === 'pin' ? { backgroundColor: accentColor } : undefined}
              >
                {s.vaultChoosePin}
              </button>
            )}
            {vaultState.hasPattern && (
              <button
                onClick={() => setUnlockMode('pattern')}
                className={`flex-1 rounded-lg py-1.5 text-xs font-medium ${
                  unlockMode === 'pattern' ? 'text-slate-950' : 'opacity-75'
                }`}
                style={unlockMode === 'pattern' ? { backgroundColor: accentColor } : undefined}
              >
                {s.vaultChoosePattern}
              </button>
            )}
            <button
              onClick={() => setUnlockMode('recovery')}
              className={`flex-1 rounded-lg py-1.5 text-xs font-medium ${
                unlockMode === 'recovery' ? 'text-slate-950' : 'opacity-75'
              }`}
              style={unlockMode === 'recovery' ? { backgroundColor: accentColor } : undefined}
            >
              Key
            </button>
          </div>

          {unlockMode === 'pin' && vaultState.hasPin && (
            <form onSubmit={handlePinSubmit} className="flex flex-col gap-3">
              <input
                type="password"
                inputMode="numeric"
                maxLength={8}
                value={pinInput}
                onChange={(e) => setPinInput(e.target.value.replace(/\D/g, ''))}
                placeholder="••••"
                disabled={cooldownRemainingSec > 0}
                className="rounded-xl border border-white/15 bg-white/5 px-4 py-3 text-center text-lg tracking-[0.4em] font-mono-nums outline-none focus:border-cyan-400"
              />
              <button
                type="submit"
                disabled={cooldownRemainingSec > 0 || pinInput.length < 4}
                className="rounded-xl py-2.5 text-sm font-semibold text-slate-950 disabled:opacity-40"
                style={{ backgroundColor: accentColor }}
              >
                Unlock
              </button>
            </form>
          )}

          {unlockMode === 'pattern' && vaultState.hasPattern && (
            <UnlockPatternBox
              accentColor={accentColor}
              disabled={cooldownRemainingSec > 0}
              onSubmit={handlePatternUnlock}
            />
          )}

          {unlockMode === 'recovery' && (
            <form onSubmit={handleRecoverySubmit} className="flex flex-col gap-3">
              <input
                type="text"
                value={recoveryInput}
                onChange={(e) => setRecoveryInput(e.target.value)}
                placeholder="XXXX-XXXX-XXXX-XXXX-XXXX-XXXX"
                className="rounded-xl border border-white/15 bg-white/5 px-3 py-2.5 text-xs font-mono-nums uppercase outline-none focus:border-cyan-400"
              />
              <button
                type="submit"
                className="rounded-xl py-2.5 text-sm font-semibold text-slate-950"
                style={{ backgroundColor: accentColor }}
              >
                {s.recoverWithKey}
              </button>
            </form>
          )}
        </div>
      </div>
    );
  }

  // --- UNLOCKED VAULT ---
  const openPreview = async (item: VaultMediaItem) => {
    try {
      const url = await decryptMediaObjectUrl(item.id, item.mimeType);
      if (url) setPreviewItem({ item, url });
    } catch {
      onNotice('Unable to decrypt media item.');
    }
  };

  const closePreview = () => {
    if (previewItem) URL.revokeObjectURL(previewItem.url);
    setPreviewItem(null);
  };

  const handleExportArchive = async () => {
    try {
      const { blob, count } = await exportPortableVaultArchive(archivePass);
      triggerDownload(blob, `glassvault-backup-${Date.now()}.vault`);
      onNotice(`Exported ${count} items (.vault)`);
      setArchiveDialog(null);
      setArchivePass('');
    } catch (err) {
      onNotice(err instanceof Error ? err.message : 'Export failed');
    }
  };

  const handleImportArchive = async () => {
    if (!pendingArchiveFile) return;
    try {
      const count = await importPortableVaultArchive(pendingArchiveFile, archivePass);
      await onRefreshVault();
      onNotice(`Imported ${count} items (.vault)`);
      setArchiveDialog(null);
      setArchivePass('');
      setPendingArchiveFile(null);
    } catch (err) {
      onNotice(err instanceof Error ? err.message : 'Invalid archive or passphrase');
    }
  };

  return (
    <div className="mx-auto flex w-full max-w-6xl flex-col gap-6 px-4 py-6 sm:px-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <LockOpen size={24} style={{ color: accentColor }} />
          <div>
            <h1 className="font-display text-2xl font-bold tracking-tight">{s.vaultTitle}</h1>
            <p className="text-xs opacity-70">
              {preferences.hiddenPackages.length} {s.hiddenAppsCount} · {vaultMedia.length} encrypted files
            </p>
          </div>
        </div>
        <button
          onClick={onLockNow}
          className="flex items-center gap-2 rounded-xl border border-white/20 bg-white/10 px-4 py-2 text-xs font-semibold hover:bg-white/15"
        >
          <Lock size={14} />
          <span>{s.vaultLockNow}</span>
        </button>
      </div>

      {/* Sub-navigation Tabs */}
      <div className="inline-flex w-fit flex-wrap gap-1 rounded-xl bg-black/20 p-1">
        {(
          [
            { id: 'apps', label: s.vaultTabApps },
            { id: 'media', label: s.vaultTabMedia },
            { id: 'recovery', label: s.vaultTabRecovery },
            { id: 'hardening', label: s.vaultTabHardening },
          ] as Array<{ id: VaultSubTab; label: string }>
        ).map((tab) => (
          <button
            key={tab.id}
            onClick={() => setSubTab(tab.id)}
            className={`rounded-lg px-4 py-2 text-xs font-medium transition-colors whitespace-nowrap ${
              subTab === tab.id ? 'text-slate-950' : 'opacity-75 hover:opacity-100'
            }`}
            style={subTab === tab.id ? { backgroundColor: accentColor } : undefined}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {subTab === 'apps' && (
        <div className="flex flex-col gap-4">
          <div className={`glass-surface rounded-2xl border p-4 text-xs leading-relaxed opacity-85 ${cardSurface}`}>
            <strong className="font-semibold" style={{ color: accentColor }}>
              {s.nonRootNoteTitle}:
            </strong>{' '}
            {s.nonRootNoteBody}
          </div>

          <div className={`glass-surface rounded-3xl border overflow-hidden ${cardSurface}`}>
            <div className="divide-y divide-white/10">
              {apps
                .filter((a) => a.packageName !== 'com.getmoddevice.glassvaultlauncher')
                .map((app) => {
                  const isHidden = preferences.hiddenPackages.includes(app.packageName);
                  return (
                    <div
                      key={app.packageName}
                      className="flex items-center justify-between gap-4 px-5 py-3.5 hover:bg-white/5"
                    >
                      <div className="min-w-0">
                        <div className="truncate text-sm font-medium">{app.label}</div>
                        <div className="truncate text-xs opacity-55">{app.packageName}</div>
                      </div>
                      <button
                        onClick={() =>
                          isHidden ? onUnhidePackage(app.packageName) : onHidePackage(app.packageName)
                        }
                        className={`flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-medium whitespace-nowrap ${
                          isHidden
                            ? 'text-slate-950 border-transparent'
                            : 'border-white/20 bg-white/5 hover:bg-white/15'
                        }`}
                        style={isHidden ? { backgroundColor: accentColor } : undefined}
                      >
                        {isHidden ? <Eye size={13} /> : <EyeOff size={13} />}
                        <span>{isHidden ? s.unhideApp : s.hideInVault}</span>
                      </button>
                    </div>
                  );
                })}
            </div>
          </div>
        </div>
      )}

      {subTab === 'media' && (
        <div className="flex flex-col gap-5">
          <div className="flex flex-wrap gap-3">
            <input
              ref={mediaInputRef}
              type="file"
              accept="image/*,video/*,application/pdf,text/plain"
              className="hidden"
              onChange={(e) => {
                const f = e.target.files?.[0];
                if (f) void onImportMedia(f);
                e.target.value = '';
              }}
            />
            <button
              onClick={() => mediaInputRef.current?.click()}
              className="flex items-center gap-2 rounded-xl px-4 py-2.5 text-xs font-semibold text-slate-950"
              style={{ backgroundColor: accentColor }}
            >
              <ImagePlus size={15} />
              <span>{s.importMediaVault}</span>
            </button>

            <button
              onClick={() => setArchiveDialog('export')}
              className={`glass-surface flex items-center gap-2 rounded-xl border px-4 py-2.5 text-xs font-medium hover:bg-white/10 ${cardSurface}`}
            >
              <Download size={15} />
              <span>{s.exportVaultArchive}</span>
            </button>

            <input
              ref={archiveInputRef}
              type="file"
              accept=".vault,application/octet-stream"
              className="hidden"
              onChange={(e) => {
                const f = e.target.files?.[0];
                if (f) {
                  setPendingArchiveFile(f);
                  setArchiveDialog('import');
                }
                e.target.value = '';
              }}
            />
            <button
              onClick={() => archiveInputRef.current?.click()}
              className={`glass-surface flex items-center gap-2 rounded-xl border px-4 py-2.5 text-xs font-medium hover:bg-white/10 ${cardSurface}`}
            >
              <Archive size={15} />
              <span>{s.importVaultArchive}</span>
            </button>
          </div>

          {vaultMedia.length === 0 ? (
            <div className={`glass-surface rounded-3xl border p-10 text-center text-sm opacity-75 ${cardSurface}`}>
              No encrypted files yet. Import an image or document to store it with Web Crypto AES-256-GCM.
            </div>
          ) : (
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {vaultMedia.map((item) => (
                <div
                  key={item.id}
                  className={`glass-surface flex flex-col justify-between gap-4 rounded-2xl border p-5 ${cardSurface}`}
                >
                  <div>
                    <div className="truncate text-sm font-semibold">{item.originalName}</div>
                    <div className="mt-1 text-xs opacity-65 font-mono-nums">
                      {formatBytes(item.sizeBytes)} · {item.exifStripped ? s.exifStrippedBadge : 'AES-256-GCM'}
                    </div>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      onClick={() => void openPreview(item)}
                      className="flex-1 rounded-xl border border-white/20 bg-white/5 py-2 text-xs font-medium hover:bg-white/15"
                    >
                      Decrypt & Preview
                    </button>
                    <button
                      onClick={() => void onDeleteMedia(item.id)}
                      aria-label={`Delete ${item.originalName}`}
                      className="rounded-xl border border-rose-400/30 bg-rose-500/10 p-2 text-rose-300 hover:bg-rose-500/20"
                    >
                      <Trash2 size={14} />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {subTab === 'recovery' && (
        <div
          className={`glass-surface rounded-3xl border p-6 flex flex-col gap-5 max-w-2xl ${cardSurface}`}
          style={{ borderColor: `${accentColor}45` }}
        >
          <div className="flex items-center gap-2.5">
            <KeyRound size={20} style={{ color: accentColor }} />
            <h2 className="font-display text-lg font-semibold">{s.recoveryKeyTitle}</h2>
          </div>

          <div className="rounded-2xl border border-white/15 bg-black/25 px-4 py-3 font-mono-nums text-sm tracking-wider">
            {generatedRecoveryKey || `••••-••••-••••-••••-••••-${vaultState.recoveryKeyLast4 || '••••'}`}
          </div>

          <button
            onClick={() => void onRegenerateRecoveryKey()}
            className="w-fit rounded-xl border border-white/20 bg-white/10 px-4 py-2 text-xs font-medium hover:bg-white/15"
          >
            {s.generateRecoveryKey}
          </button>

          <label className="flex flex-col gap-1.5 text-xs font-medium">
            <span>{s.recoveryHintLabel}</span>
            <div className="flex gap-2">
              <input
                type="text"
                value={hintDraft}
                onChange={(e) => setHintDraft(e.target.value)}
                placeholder="backup-note@local"
                className="flex-1 rounded-xl border border-white/15 bg-white/5 px-3 py-2 text-sm outline-none focus:border-cyan-400"
              />
              <button
                onClick={() => {
                  onSaveContactHint(hintDraft);
                  onNotice('Local hint saved.');
                }}
                className="rounded-xl px-4 py-2 text-xs font-semibold text-slate-950"
                style={{ backgroundColor: accentColor }}
              >
                Save
              </button>
            </div>
          </label>

          <button
            onClick={async () => {
              const keyToUse = generatedRecoveryKey || vaultState.recoveryKeyLast4;
              if (!generatedRecoveryKey) {
                onNotice('Regenerate a recovery key first so it can be verified and exported.');
                return;
              }
              const blob = await exportRecoveryBackupBlob(keyToUse, hintDraft);
              triggerDownload(blob, `glassvault-recovery-${Date.now()}.vault`);
              onNotice('Encrypted recovery backup downloaded.');
            }}
            className="flex w-fit items-center gap-2 rounded-xl px-4 py-2.5 text-xs font-semibold text-slate-950"
            style={{ backgroundColor: accentColor }}
          >
            <FileKey2 size={15} />
            <span>{s.exportRecoveryBackup}</span>
          </button>

          <p className="text-xs opacity-65">{s.recoveryZeroBilling}</p>
        </div>
      )}

      {subTab === 'hardening' && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <div className={`glass-surface rounded-3xl border p-6 flex flex-col gap-4 ${cardSurface}`}>
            {(
              [
                { key: 'flagSecureEnabled', label: s.hardeningFlagSecure },
                { key: 'recentsBlurEnabled', label: s.hardeningRecentsBlur },
                { key: 'flipToLockEnabled', label: s.hardeningFlipLock },
                { key: 'intruderSelfieOptIn', label: s.hardeningIntruderSelfie },
              ] as const
            ).map((opt) => (
              <label key={opt.key} className="flex items-center justify-between gap-4 py-1 text-sm">
                <span>{opt.label}</span>
                <input
                  type="checkbox"
                  checked={vaultState[opt.key]}
                  onChange={(e) => onUpdateHardening({ [opt.key]: e.target.checked })}
                  className="h-5 w-5 accent-cyan-400"
                  style={{ accentColor }}
                />
              </label>
            ))}
          </div>

          <div className={`glass-surface rounded-3xl border p-6 flex flex-col gap-4 ${cardSurface}`}>
            <div className="flex items-center gap-2">
              <ShieldAlert size={18} style={{ color: accentColor }} />
              <h2 className="font-display text-base font-semibold">
                {s.intruderLogsTitle} ({intruderLogs.length})
              </h2>
            </div>
            {intruderLogs.length === 0 ? (
              <p className="text-xs opacity-70">No failed unlock events recorded.</p>
            ) : (
              <div className="divide-y divide-white/10">
                {intruderLogs.map((log) => (
                  <div key={log.id} className="flex items-center justify-between py-2.5 text-xs">
                    <span className="font-mono-nums">
                      {new Date(log.timestampEpochMs).toLocaleString()}
                    </span>
                    <span className="text-rose-300 font-semibold font-mono-nums">
                      {log.failedAttemptCount} failed attempts
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Preview Modal */}
      {previewItem && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4 backdrop-blur-md">
          <div className="relative max-w-3xl w-full rounded-3xl border border-white/20 bg-slate-950/95 p-5">
            <div className="mb-3 flex items-center justify-between text-white">
              <div className="truncate pr-4 text-sm font-semibold">{previewItem.item.originalName}</div>
              <button onClick={closePreview} className="rounded-full p-1.5 hover:bg-white/15">
                <X size={18} />
              </button>
            </div>
            {previewItem.item.mimeType.startsWith('image/') ? (
              <img
                src={previewItem.url}
                alt={previewItem.item.originalName}
                className="max-h-[70vh] w-full rounded-2xl object-contain"
              />
            ) : previewItem.item.mimeType.startsWith('video/') ? (
              <video src={previewItem.url} controls className="max-h-[70vh] w-full rounded-2xl" />
            ) : (
              <div className="flex flex-col items-center gap-4 py-10 text-center text-white">
                <p className="text-sm opacity-80">Decrypted in memory ({previewItem.item.mimeType}).</p>
                <a
                  href={previewItem.url}
                  download={previewItem.item.originalName}
                  className="rounded-xl px-4 py-2 text-xs font-semibold text-slate-950"
                  style={{ backgroundColor: accentColor }}
                >
                  Download decrypted copy
                </a>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Portable Archive Passphrase Modal */}
      {archiveDialog && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm">
          <div className={`w-full max-w-sm rounded-3xl border p-6 shadow-2xl ${isDark ? 'bg-slate-900 border-white/15 text-white' : 'bg-white border-slate-900/15 text-slate-900'}`}>
            <h3 className="font-display text-lg font-bold">
              {archiveDialog === 'export' ? s.exportVaultArchive : s.importVaultArchive}
            </h3>
            <p className="mt-1 text-xs opacity-70">Enter a passphrase (4+ chars) to encrypt/decrypt the .vault container.</p>
            <input
              type="password"
              value={archivePass}
              onChange={(e) => setArchivePass(e.target.value)}
              placeholder="Passphrase"
              className="mt-4 w-full rounded-xl border border-white/15 bg-white/5 px-3 py-2.5 text-sm outline-none focus:border-cyan-400"
            />
            <div className="mt-5 flex justify-end gap-2">
              <button
                onClick={() => {
                  setArchiveDialog(null);
                  setArchivePass('');
                  setPendingArchiveFile(null);
                }}
                className="rounded-xl px-4 py-2 text-xs font-medium hover:bg-white/10"
              >
                {s.cancel}
              </button>
              <button
                onClick={() => void (archiveDialog === 'export' ? handleExportArchive() : handleImportArchive())}
                className="rounded-xl px-4 py-2 text-xs font-semibold text-slate-950"
                style={{ backgroundColor: accentColor }}
              >
                {archiveDialog === 'export' ? 'Export' : 'Import'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

const PatternPad: React.FC<{
  selected: number[];
  accentColor: string;
  onToggle: (n: number) => void;
}> = ({ selected, accentColor, onToggle }) => (
  <div className="mx-auto grid grid-cols-3 gap-4 py-2 w-fit">
    {[1, 2, 3, 4, 5, 6, 7, 8, 9].map((n) => {
      const idx = selected.indexOf(n);
      const active = idx >= 0;
      return (
        <button
          key={n}
          type="button"
          onClick={() => onToggle(n)}
          className="flex h-14 w-14 items-center justify-center rounded-full border-2 text-xs font-bold transition-all active:scale-95"
          style={{
            borderColor: active ? accentColor : 'rgba(148,163,184,0.35)',
            backgroundColor: active ? `${accentColor}30` : 'transparent',
            color: active ? accentColor : undefined,
          }}
        >
          {active ? idx + 1 : '•'}
        </button>
      );
    })}
  </div>
);

const UnlockPatternBox: React.FC<{
  accentColor: string;
  disabled: boolean;
  onSubmit: (dots: number[]) => Promise<void>;
}> = ({ accentColor, disabled, onSubmit }) => {
  const [dots, setDots] = useState<number[]>([]);
  return (
    <div className={`flex flex-col gap-3 ${disabled ? 'pointer-events-none opacity-45' : ''}`}>
      <PatternPad
        selected={dots}
        accentColor={accentColor}
        onToggle={(n) => setDots((prev) => (prev.includes(n) ? prev : [...prev, n]))}
      />
      <div className="flex gap-2">
        <button
          type="button"
          onClick={() => setDots([])}
          className="flex-1 rounded-xl border border-white/15 py-2 text-xs font-medium hover:bg-white/10"
        >
          Clear
        </button>
        <button
          type="button"
          disabled={dots.length < 4}
          onClick={async () => {
            await onSubmit(dots);
            setDots([]);
          }}
          className="flex-1 rounded-xl py-2 text-xs font-semibold text-slate-950 disabled:opacity-40"
          style={{ backgroundColor: accentColor }}
        >
          Unlock ({dots.length})
        </button>
      </div>
    </div>
  );
};
