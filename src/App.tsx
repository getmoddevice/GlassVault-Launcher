import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Grid3X3,
  Home,
  Lock,
  Palette,
  Settings,
  Shield,
  SlidersHorizontal,
} from 'lucide-react';
import { LockAnimationOverlay, WallpaperBackground } from './components/GlassWidgets';
import { DEFAULT_APPFILTER_XML, parseAppFilterXml } from './lib/defaultAppFilter';
import { getStrings, resolveLanguage } from './lib/i18n';
import {
  deleteVaultMediaItem,
  importMediaFile,
  listIntruderLogs,
  listVaultMediaItems,
  recordIntruderEvent,
} from './lib/mediaVaultStore';
import {
  generateRecoveryKey,
  hashSecret,
  normalizeRecoveryKey,
  verifySecret,
} from './lib/vaultCrypto';
import { ControlCenterScreen } from './screens/ControlCenterScreen';
import { HomeAndDrawerScreen } from './screens/HomeAndDrawerScreen';
import { SettingsAboutScreen } from './screens/SettingsAboutScreen';
import { StudioScreen } from './screens/StudioScreen';
import { VaultScreen } from './screens/VaultScreen';
import {
  AppFilterConfig,
  AppOverride,
  CONTROL_CENTER_THEME_HEX,
  ControlCenterTheme,
  ControlTilesState,
  DEFAULT_APPS,
  DEFAULT_PREFERENCES,
  DEFAULT_TILES,
  DEFAULT_VAULT_META,
  DockSlot,
  HomeWidgetItem,
  IntruderLogEntry,
  LauncherPreferences,
  LauncherTab,
  ThemeMode,
  VaultMediaItem,
  VaultPersistedMeta,
  VaultSecurityState,
} from './types/launcher';

const PREFS_KEY = 'glassvault_prefs_v1';
const VAULT_META_KEY = 'glassvault_vault_meta_v1';
const CUSTOM_APPFILTER_KEY = 'glassvault_appfilter_xml_v1';

function loadJson<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return { ...fallback, ...(JSON.parse(raw) as Partial<T>) };
  } catch {
    return fallback;
  }
}

export function App() {
  const [preferences, setPreferences] = useState<LauncherPreferences>(() =>
    loadJson<LauncherPreferences>(PREFS_KEY, DEFAULT_PREFERENCES)
  );
  const [vaultMeta, setVaultMeta] = useState<VaultPersistedMeta>(() =>
    loadJson<VaultPersistedMeta>(VAULT_META_KEY, DEFAULT_VAULT_META)
  );
  const [tilesState, setTilesState] = useState<ControlTilesState>(DEFAULT_TILES);
  const [activeTab, setActiveTab] = useState<LauncherTab>(LauncherTab.HOME);
  const [appFilter, setAppFilter] = useState<AppFilterConfig>(() => {
    const customXml = localStorage.getItem(CUSTOM_APPFILTER_KEY);
    return parseAppFilterXml(customXml || DEFAULT_APPFILTER_XML);
  });

  const [isVaultUnlocked, setIsVaultUnlocked] = useState(false);
  const [vaultMedia, setVaultMedia] = useState<VaultMediaItem[]>([]);
  const [intruderLogs, setIntruderLogs] = useState<IntruderLogEntry[]>([]);
  const [generatedRecoveryKey, setGeneratedRecoveryKey] = useState<string | null>(null);
  const [cooldownRemainingSec, setCooldownRemainingSec] = useState(0);
  const [isLockPreview, setIsLockPreview] = useState(false);
  const [isPrivacyVeiled, setIsPrivacyVeiled] = useState(false);
  const [toastMsg, setToastMsg] = useState<string | null>(null);

  const showToast = useCallback((msg: string) => {
    setToastMsg(msg);
  }, []);

  useEffect(() => {
    if (!toastMsg) return;
    const t = setTimeout(() => setToastMsg(null), 2800);
    return () => clearTimeout(t);
  }, [toastMsg]);

  // Persist preferences & vault metadata
  useEffect(() => {
    try {
      localStorage.setItem(PREFS_KEY, JSON.stringify(preferences));
    } catch {
      // Ignore storage quota errors
    }
  }, [preferences]);

  useEffect(() => {
    try {
      localStorage.setItem(VAULT_META_KEY, JSON.stringify(vaultMeta));
    } catch {
      // Ignore storage quota errors
    }
  }, [vaultMeta]);

  // Resolve Light / Dark theme class on <html>
  const isDark = useMemo(() => {
    if (preferences.themeMode === ThemeMode.DARK_GLASS) return true;
    if (preferences.themeMode === ThemeMode.LIGHT) return false;
    return typeof window !== 'undefined'
      ? window.matchMedia('(prefers-color-scheme: dark)').matches
      : true;
  }, [preferences.themeMode]);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', isDark);
    document.documentElement.lang = resolveLanguage(preferences.language);
  }, [isDark, preferences.language]);

  // Load vault inventory
  const refreshVault = useCallback(async () => {
    const [media, logs] = await Promise.all([listVaultMediaItems(), listIntruderLogs()]);
    setVaultMedia(media);
    setIntruderLogs(logs);
  }, []);

  useEffect(() => {
    void refreshVault();
  }, [refreshVault]);

  // Cooldown ticker
  useEffect(() => {
    const id = setInterval(() => {
      const rem = vaultMeta.cooldownUntilEpochMs - Date.now();
      setCooldownRemainingSec(rem > 0 ? Math.ceil(rem / 1000) : 0);
    }, 500);
    return () => clearInterval(id);
  }, [vaultMeta.cooldownUntilEpochMs]);

  // Tab-switch privacy blur veil & quick lock on background
  useEffect(() => {
    const onVisibility = () => {
      if (document.hidden) {
        if (vaultMeta.recentsBlurEnabled) setIsPrivacyVeiled(true);
        if (vaultMeta.flipToLockEnabled) setIsVaultUnlocked(false);
      } else {
        setIsPrivacyVeiled(false);
      }
    };
    document.addEventListener('visibilitychange', onVisibility);
    return () => document.removeEventListener('visibilitychange', onVisibility);
  }, [vaultMeta.recentsBlurEnabled, vaultMeta.flipToLockEnabled]);

  const accentColor =
    preferences.controlCenterTheme === ControlCenterTheme.CUSTOM_ACCENT
      ? preferences.customAccentHex
      : CONTROL_CENTER_THEME_HEX[preferences.controlCenterTheme];

  const s = getStrings(preferences.language);

  const vaultState: VaultSecurityState = {
    isConfigured: Boolean(vaultMeta.pinHash || vaultMeta.patternHash),
    isUnlocked: isVaultUnlocked,
    failedAttempts: vaultMeta.failedAttempts,
    cooldownUntilEpochMs: vaultMeta.cooldownUntilEpochMs,
    biometricAvailable: false,
    hasPin: Boolean(vaultMeta.pinHash),
    hasPattern: Boolean(vaultMeta.patternHash),
    recoveryKeyLast4: vaultMeta.recoveryLast4,
    localContactHint: vaultMeta.localContactHint,
    flagSecureEnabled: vaultMeta.flagSecureEnabled,
    recentsBlurEnabled: vaultMeta.recentsBlurEnabled,
    flipToLockEnabled: vaultMeta.flipToLockEnabled,
    intruderSelfieOptIn: vaultMeta.intruderSelfieOptIn,
  };

  // Vault handlers
  const handleConfigureLock = async (pin: string, pattern: string) => {
    const pinHash = pin ? await hashSecret(pin) : null;
    const patternHash = pattern ? await hashSecret(pattern) : null;
    const recoveryKey = generateRecoveryKey();
    const norm = normalizeRecoveryKey(recoveryKey);
    const recoveryHash = await hashSecret(norm);
    setVaultMeta((prev) => ({
      ...prev,
      pinHash,
      patternHash,
      recoveryHash,
      recoveryLast4: norm.slice(-4),
      failedAttempts: 0,
      cooldownUntilEpochMs: 0,
    }));
    setGeneratedRecoveryKey(recoveryKey);
    setIsVaultUnlocked(true);
    showToast('Privacy Vault encrypted & initialized');
  };

  const handleAttemptUnlock = async (secret: string, isPattern: boolean): Promise<boolean> => {
    const storedHash = isPattern ? vaultMeta.patternHash : vaultMeta.pinHash;
    if (!storedHash) return false;
    const ok = await verifySecret(secret, storedHash);
    if (ok) {
      setVaultMeta((prev) => ({ ...prev, failedAttempts: 0, cooldownUntilEpochMs: 0 }));
      setIsVaultUnlocked(true);
      await refreshVault();
      return true;
    }
    const nextCount = vaultMeta.failedAttempts + 1;
    setVaultMeta((prev) => ({
      ...prev,
      failedAttempts: nextCount,
      cooldownUntilEpochMs: nextCount >= 5 ? Date.now() + 30_000 : prev.cooldownUntilEpochMs,
    }));
    if (vaultMeta.intruderSelfieOptIn && nextCount >= 3) {
      await recordIntruderEvent(nextCount, false);
      await refreshVault();
    }
    return false;
  };

  const handleUnlockWithRecoveryKey = async (input: string): Promise<boolean> => {
    if (!vaultMeta.recoveryHash) return false;
    const ok = await verifySecret(normalizeRecoveryKey(input), vaultMeta.recoveryHash);
    if (ok) {
      setVaultMeta((prev) => ({ ...prev, failedAttempts: 0, cooldownUntilEpochMs: 0 }));
      setIsVaultUnlocked(true);
      await refreshVault();
    }
    return ok;
  };

  const handleRegenerateRecoveryKey = async () => {
    const recoveryKey = generateRecoveryKey();
    const norm = normalizeRecoveryKey(recoveryKey);
    const recoveryHash = await hashSecret(norm);
    setVaultMeta((prev) => ({ ...prev, recoveryHash, recoveryLast4: norm.slice(-4) }));
    setGeneratedRecoveryKey(recoveryKey);
    showToast('New 24-character recovery key generated');
  };

  const handleSaveOverride = (override: AppOverride) => {
    setPreferences((prev) => ({
      ...prev,
      appOverrides: { ...prev.appOverrides, [override.packageName]: override },
    }));
    showToast('App customization saved');
  };

  const handleClearOverride = (packageName: string) => {
    setPreferences((prev) => {
      const next = { ...prev.appOverrides };
      delete next[packageName];
      return { ...prev, appOverrides: next };
    });
  };

  const handleHidePackage = (pkg: string) => {
    setPreferences((prev) => ({
      ...prev,
      hiddenPackages: prev.hiddenPackages.includes(pkg)
        ? prev.hiddenPackages
        : [...prev.hiddenPackages, pkg],
    }));
    showToast('App hidden inside Privacy Vault');
  };

  const handleUnhidePackage = (pkg: string) => {
    setPreferences((prev) => ({
      ...prev,
      hiddenPackages: prev.hiddenPackages.filter((p) => p !== pkg),
    }));
  };

  const handleUpdateDockSlot = (role: DockSlot['role'], packageName: string | null) => {
    setPreferences((prev) => ({
      ...prev,
      dockSlots: prev.dockSlots.map((slot) =>
        slot.role === role ? { ...slot, packageName } : slot
      ),
    }));
  };

  const handleUpdateHomeWidgets = (homeWidgets: HomeWidgetItem[]) => {
    setPreferences((prev) => ({ ...prev, homeWidgets }));
  };

  const handleImportAppFilter = (xmlContent: string) => {
    const parsed = parseAppFilterXml(xmlContent);
    const count = Object.keys(parsed.mappings).length;
    if (count > 0) {
      localStorage.setItem(CUSTOM_APPFILTER_KEY, xmlContent);
      setAppFilter(parsed);
      showToast(`appfilter.xml loaded: ${count} mappings`);
    } else {
      showToast('Invalid or empty appfilter.xml');
    }
  };

  const navItems: Array<{ id: LauncherTab; label: string; icon: React.ReactNode }> = [
    { id: LauncherTab.HOME, label: s.navHome, icon: <Home size={16} /> },
    { id: LauncherTab.DRAWER, label: s.navDrawer, icon: <Grid3X3 size={16} /> },
    { id: LauncherTab.CONTROL, label: s.navControl, icon: <SlidersHorizontal size={16} /> },
    { id: LauncherTab.STUDIO, label: s.navStudio, icon: <Palette size={16} /> },
    { id: LauncherTab.VAULT, label: s.navVault, icon: <Shield size={16} /> },
    { id: LauncherTab.SETTINGS, label: s.navSettings, icon: <Settings size={16} /> },
  ];

  const brightnessDim = Math.max(0, (1 - tilesState.brightness) * 0.45);

  return (
    <div
      className={`relative min-h-screen w-full transition-colors ${
        isDark ? 'text-slate-50' : 'text-slate-900'
      }`}
    >
      <WallpaperBackground
        meshPreset={preferences.homeMeshPreset}
        wallpaperUri={preferences.homeWallpaperUri}
        blurRadius={isPrivacyVeiled ? 24 : preferences.homeBlurRadius}
        isDark={isDark}
      />

      {/* Brightness preview dim overlay */}
      {brightnessDim > 0.01 && (
        <div
          className="pointer-events-none fixed inset-0 z-[5] bg-black transition-opacity duration-150"
          style={{ opacity: brightnessDim }}
        />
      )}

      {/* Top Navigation Bar (Desktop 3-zone contract) */}
      <header
        className={`glass-surface sticky top-0 z-30 border-b ${
          isDark
            ? 'border-white/10 bg-slate-950/60'
            : 'border-slate-900/10 bg-white/75'
        }`}
      >
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-8 px-4 sm:px-6">
          <button
            onClick={() => setActiveTab(LauncherTab.HOME)}
            className="font-display text-lg font-bold tracking-tight whitespace-nowrap shrink-0"
          >
            {s.appName}
          </button>

          <nav className="hidden md:flex items-center gap-6 text-sm font-medium">
            {navItems.slice(0, 5).map((item) => {
              const active = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  onClick={() => setActiveTab(item.id)}
                  className={`relative py-1 transition-colors whitespace-nowrap shrink-0 ${
                    active ? 'opacity-100' : 'opacity-65 hover:opacity-100'
                  }`}
                  style={active ? { color: accentColor } : undefined}
                >
                  {item.label}
                </button>
              );
            })}
            <button
              onClick={() => setActiveTab(LauncherTab.SETTINGS)}
              className={`relative py-1 transition-colors whitespace-nowrap shrink-0 ${
                activeTab === LauncherTab.SETTINGS ? 'opacity-100' : 'opacity-65 hover:opacity-100'
              }`}
              style={activeTab === LauncherTab.SETTINGS ? { color: accentColor } : undefined}
            >
              {s.navSettings}
            </button>
          </nav>

          <button
            onClick={() => setIsLockPreview(true)}
            className="flex items-center gap-2 rounded-xl px-4 py-2 text-xs font-semibold text-slate-950 transition-transform active:scale-[0.98] whitespace-nowrap shrink-0"
            style={{ backgroundColor: accentColor }}
          >
            <Lock size={13} />
            <span>{s.tapToLock}</span>
          </button>
        </div>
      </header>

      {/* Main Content */}
      <main
        className={`relative z-10 pb-24 md:pb-10 transition-all duration-200 ${
          isPrivacyVeiled ? 'blur-xl' : ''
        }`}
      >
        {(activeTab === LauncherTab.HOME || activeTab === LauncherTab.DRAWER) && (
          <HomeAndDrawerScreen
            apps={DEFAULT_APPS}
            preferences={preferences}
            accentColor={accentColor}
            isDark={isDark}
            isDrawerMode={activeTab === LauncherTab.DRAWER}
            onOpenDrawer={() => setActiveTab(LauncherTab.DRAWER)}
            onCloseDrawer={() => setActiveTab(LauncherTab.HOME)}
            onOpenControlCenter={() => setActiveTab(LauncherTab.CONTROL)}
            onOpenVault={() => setActiveTab(LauncherTab.VAULT)}
            onOpenSettings={() => setActiveTab(LauncherTab.SETTINGS)}
            onOpenStudio={() => setActiveTab(LauncherTab.STUDIO)}
            onTriggerLock={() => setIsLockPreview(true)}
            onSaveOverride={handleSaveOverride}
            onClearOverride={handleClearOverride}
            onHidePackage={handleHidePackage}
            onUpdateDockSlot={handleUpdateDockSlot}
            onUpdateHomeWidgets={handleUpdateHomeWidgets}
            onLaunchNotice={showToast}
          />
        )}

        {activeTab === LauncherTab.CONTROL && (
          <ControlCenterScreen
            preferences={preferences}
            tilesState={tilesState}
            accentColor={accentColor}
            isDark={isDark}
            onSelectTheme={(controlCenterTheme) =>
              setPreferences((p) => ({ ...p, controlCenterTheme }))
            }
            onSelectCustomAccent={(customAccentHex) =>
              setPreferences((p) => ({ ...p, customAccentHex }))
            }
            onSelectLayout={(controlCenterLayout) =>
              setPreferences((p) => ({ ...p, controlCenterLayout }))
            }
            onTileToggle={(tileId) =>
              setTilesState((prev) => ({ ...prev, [tileId]: !prev[tileId] }))
            }
            onBrightnessChange={(brightness) =>
              setTilesState((prev) => ({ ...prev, brightness }))
            }
            onVolumeChange={(volume) => setTilesState((prev) => ({ ...prev, volume }))}
          />
        )}

        {activeTab === LauncherTab.STUDIO && (
          <StudioScreen
            preferences={preferences}
            appFilter={appFilter}
            accentColor={accentColor}
            isDark={isDark}
            onSelectIconPack={(iconPackStyle) =>
              setPreferences((p) => ({ ...p, iconPackStyle }))
            }
            onToggleParallax={(parallaxTiltEnabled) =>
              setPreferences((p) => ({ ...p, parallaxTiltEnabled }))
            }
            onImportAppFilter={handleImportAppFilter}
            onSelectHomeMesh={(homeMeshPreset) =>
              setPreferences((p) => ({ ...p, homeMeshPreset }))
            }
            onSelectLockMesh={(lockMeshPreset) =>
              setPreferences((p) => ({ ...p, lockMeshPreset }))
            }
            onSelectHomeWallpaper={(homeWallpaperUri) =>
              setPreferences((p) => ({ ...p, homeWallpaperUri }))
            }
            onSelectLockWallpaper={(lockWallpaperUri) =>
              setPreferences((p) => ({ ...p, lockWallpaperUri }))
            }
            onHomeBlurChange={(homeBlurRadius) =>
              setPreferences((p) => ({ ...p, homeBlurRadius }))
            }
            onLockBlurChange={(lockBlurRadius) =>
              setPreferences((p) => ({ ...p, lockBlurRadius }))
            }
            onSelectClockStyle={(clockStyle) =>
              setPreferences((p) => ({ ...p, clockStyle }))
            }
            onSelectLockAnim={(lockAnimationStyle) =>
              setPreferences((p) => ({ ...p, lockAnimationStyle }))
            }
            onToggleReducedMotion={(reducedMotion) =>
              setPreferences((p) => ({ ...p, reducedMotion }))
            }
            onPreviewLock={() => setIsLockPreview(true)}
            onSelectCcTheme={(controlCenterTheme) =>
              setPreferences((p) => ({ ...p, controlCenterTheme }))
            }
            onSelectCcLayout={(controlCenterLayout) =>
              setPreferences((p) => ({ ...p, controlCenterLayout }))
            }
          />
        )}

        {activeTab === LauncherTab.VAULT && (
          <VaultScreen
            vaultState={vaultState}
            preferences={preferences}
            apps={DEFAULT_APPS}
            vaultMedia={vaultMedia}
            intruderLogs={intruderLogs}
            generatedRecoveryKey={generatedRecoveryKey}
            cooldownRemainingSec={cooldownRemainingSec}
            accentColor={accentColor}
            isDark={isDark}
            onConfigureLock={handleConfigureLock}
            onAttemptUnlock={handleAttemptUnlock}
            onUnlockWithRecoveryKey={handleUnlockWithRecoveryKey}
            onLockNow={() => setIsVaultUnlocked(false)}
            onHidePackage={handleHidePackage}
            onUnhidePackage={handleUnhidePackage}
            onImportMedia={async (file) => {
              const item = await importMediaFile(file);
              await refreshVault();
              showToast(`${item.originalName} · AES-256-GCM`);
            }}
            onDeleteMedia={async (id) => {
              await deleteVaultMediaItem(id);
              await refreshVault();
            }}
            onRefreshVault={refreshVault}
            onRegenerateRecoveryKey={handleRegenerateRecoveryKey}
            onSaveContactHint={(localContactHint) =>
              setVaultMeta((prev) => ({ ...prev, localContactHint }))
            }
            onUpdateHardening={(patch) => setVaultMeta((prev) => ({ ...prev, ...patch }))}
            onNotice={showToast}
          />
        )}

        {activeTab === LauncherTab.SETTINGS && (
          <SettingsAboutScreen
            preferences={preferences}
            accentColor={accentColor}
            isDark={isDark}
            onSelectLanguage={(language) => setPreferences((p) => ({ ...p, language }))}
            onSelectThemeMode={(themeMode) => setPreferences((p) => ({ ...p, themeMode }))}
            onSelectDrawerLayout={(drawerLayoutMode) =>
              setPreferences((p) => ({ ...p, drawerLayoutMode }))
            }
            onOpenStudio={() => setActiveTab(LauncherTab.STUDIO)}
            onOpenControl={() => setActiveTab(LauncherTab.CONTROL)}
          />
        )}
      </main>

      {/* Mobile Bottom Tab Bar */}
      <nav
        className={`glass-surface fixed bottom-0 left-0 right-0 z-30 border-t md:hidden ${
          isDark
            ? 'border-white/10 bg-slate-950/85'
            : 'border-slate-900/10 bg-white/90'
        }`}
      >
        <div className="grid grid-cols-6 h-16 items-center">
          {navItems.map((item) => {
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                onClick={() => setActiveTab(item.id)}
                className={`flex flex-col items-center justify-center gap-1 text-[10px] font-medium transition-colors ${
                  active ? 'opacity-100' : 'opacity-55'
                }`}
                style={active ? { color: accentColor } : undefined}
              >
                {item.icon}
                <span className="truncate max-w-full px-0.5">{item.label}</span>
              </button>
            );
          })}
        </div>
      </nav>

      {/* Lock Screen Animation Preview Overlay */}
      {isLockPreview && (
        <LockAnimationOverlay
          animationStyle={preferences.lockAnimationStyle}
          reducedMotion={preferences.reducedMotion}
          meshPreset={preferences.lockMeshPreset}
          wallpaperUri={preferences.lockWallpaperUri}
          blurRadius={preferences.lockBlurRadius}
          clockStyle={preferences.clockStyle}
          language={preferences.language}
          accentColor={accentColor}
          tapToLockLabel={s.tapToLock}
          onDismiss={() => setIsLockPreview(false)}
        />
      )}

      {/* Privacy Blur Veil */}
      {isPrivacyVeiled && (
        <div className="fixed inset-0 z-40 flex items-center justify-center bg-slate-950/85 backdrop-blur-lg">
          <span className="font-display text-xl font-bold" style={{ color: accentColor }}>
            {s.appName}
          </span>
        </div>
      )}

      {/* Toast Notification */}
      {toastMsg && (
        <div className="fixed bottom-20 left-1/2 z-50 -translate-x-1/2 md:bottom-6 rounded-2xl border border-white/20 bg-slate-900/90 px-4 py-2.5 text-xs font-medium text-white shadow-xl backdrop-blur-md">
          {toastMsg}
        </div>
      )}
    </div>
  );
}

export default App;
