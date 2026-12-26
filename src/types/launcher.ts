export enum IconPackStyle {
  VIVID_GLASS = 'vivid_glass',
  OBSIDIAN_MONO = 'obsidian_mono',
  NEON_RIM = 'neon_rim',
  PASTEL_FROST = 'pastel_frost',
  ADAPTIVE_ORIGINAL = 'adaptive_original',
}

export enum DisguisePreset {
  NONE = 'none',
  NOTES = 'notes',
  CALCULATOR = 'calculator',
  CLOCK = 'clock',
}

export enum ControlCenterTheme {
  AURORA_CYAN = 'aurora',
  EMERALD_GLASS = 'emerald',
  SUNSET_CORAL = 'sunset',
  ROYAL_VIOLET = 'violet',
  OBSIDIAN_CLEAR = 'obsidian',
  CUSTOM_ACCENT = 'custom',
}

export const CONTROL_CENTER_THEME_HEX: Record<ControlCenterTheme, string> = {
  [ControlCenterTheme.AURORA_CYAN]: '#22D3EE',
  [ControlCenterTheme.EMERALD_GLASS]: '#10B981',
  [ControlCenterTheme.SUNSET_CORAL]: '#FB7185',
  [ControlCenterTheme.ROYAL_VIOLET]: '#A855F7',
  [ControlCenterTheme.OBSIDIAN_CLEAR]: '#E2E8F0',
  [ControlCenterTheme.CUSTOM_ACCENT]: '#38BDF8',
};

export enum ControlCenterLayout {
  COMPACT_GRID = 'compact',
  SLIDERS_FIRST = 'sliders',
  CAPSULE_DOCK = 'capsule',
}

export enum MeshPreset {
  AURORA_MESH = 'aurora_mesh',
  EMERALD_NEBULA = 'emerald_nebula',
  SUNSET_SILK = 'sunset_silk',
  OBSIDIAN_PRISM = 'obsidian_prism',
  PASTEL_DAWN = 'pastel_dawn',
}

export const MESH_PRESET_COLORS: Record<
  MeshPreset,
  { label: string; primary: string; secondary: string; tertiary: string }
> = {
  [MeshPreset.AURORA_MESH]: {
    label: 'Aurora Mesh',
    primary: '#0F172A',
    secondary: '#0891B2',
    tertiary: '#6366F1',
  },
  [MeshPreset.EMERALD_NEBULA]: {
    label: 'Emerald Nebula',
    primary: '#052E16',
    secondary: '#059669',
    tertiary: '#2DD4BF',
  },
  [MeshPreset.SUNSET_SILK]: {
    label: 'Sunset Silk',
    primary: '#2E1065',
    secondary: '#E11D48',
    tertiary: '#F59E0B',
  },
  [MeshPreset.OBSIDIAN_PRISM]: {
    label: 'Obsidian Prism',
    primary: '#09090B',
    secondary: '#334155',
    tertiary: '#94A3B8',
  },
  [MeshPreset.PASTEL_DAWN]: {
    label: 'Pastel Dawn',
    primary: '#1E293B',
    secondary: '#38BDF8',
    tertiary: '#F472B6',
  },
};

export enum ClockStyle {
  GLASS_STACKED = 'glass_stacked',
  MINIMAL_PILL = 'minimal_pill',
  ANALOG_CHRONO = 'analog_chrono',
  EDITORIAL_SPLIT = 'editorial_split',
  DIGITAL_MATRIX = 'digital_matrix',
}

export enum LockAnimationStyle {
  CRT_OFF = 'crt',
  GLASS_BLUR_FADE = 'blur',
  SHUTTER_SLIDE = 'shutter',
  RIPPLE_COLLAPSE = 'ripple',
}

export enum ThemeMode {
  DARK_GLASS = 'dark_glass',
  LIGHT = 'light',
  SYSTEM = 'system',
}

export enum AppLanguage {
  SYSTEM = 'system',
  ENGLISH = 'en',
  BANGLA = 'bn',
}

export enum DrawerLayoutMode {
  VERTICAL = 'vertical',
  HORIZONTAL = 'horizontal',
}

export enum LauncherTab {
  HOME = 'home',
  DRAWER = 'drawer',
  CONTROL = 'control',
  STUDIO = 'studio',
  VAULT = 'vault',
  SETTINGS = 'settings',
}

export interface DockSlot {
  role: 'dialer' | 'messages' | 'browser' | 'camera';
  packageName: string | null;
}

export interface HomeWidgetItem {
  id: string;
  type: 'clock' | 'quick_actions' | 'vault_summary' | 'note';
  title: string;
  x: number;
  y: number;
  w: number;
  h: number;
  content?: string;
}

export interface AppOverride {
  packageName: string;
  customLabel: string;
  customHue: number | null;
  disguisePreset: DisguisePreset;
  overridePack: IconPackStyle | null;
}

export interface LauncherAppInfo {
  packageName: string;
  className: string;
  label: string;
  iconKey: string;
  dominantHue: number;
  category: string;
  isSystemApp: boolean;
  launchUrl?: string;
}

export interface AppFilterConfig {
  mappings: Record<string, string>;
  iconBacks: string[];
  iconUpons: string[];
  scaleFactor: number;
}

export interface VaultMediaItem {
  id: string;
  originalName: string;
  mimeType: string;
  sizeBytes: number;
  addedAtEpochMs: number;
  exifStripped: boolean;
}

export interface IntruderLogEntry {
  id: string;
  timestampEpochMs: number;
  failedAttemptCount: number;
  hasSnapshot: boolean;
}

export interface ControlTilesState {
  wifiEnabled: boolean;
  bluetoothEnabled: boolean;
  mobileDataEnabled: boolean;
  flashlightEnabled: boolean;
  dndEnabled: boolean;
  autoRotateEnabled: boolean;
  batterySaverEnabled: boolean;
  hotspotEnabled: boolean;
  brightness: number;
  volume: number;
}

export interface VaultPersistedMeta {
  pinHash: string | null;
  patternHash: string | null;
  recoveryHash: string | null;
  recoveryLast4: string;
  localContactHint: string;
  failedAttempts: number;
  cooldownUntilEpochMs: number;
  flagSecureEnabled: boolean;
  recentsBlurEnabled: boolean;
  flipToLockEnabled: boolean;
  intruderSelfieOptIn: boolean;
}

export interface VaultSecurityState {
  isConfigured: boolean;
  isUnlocked: boolean;
  failedAttempts: number;
  cooldownUntilEpochMs: number;
  biometricAvailable: boolean;
  hasPin: boolean;
  hasPattern: boolean;
  recoveryKeyLast4: string;
  localContactHint: string;
  flagSecureEnabled: boolean;
  recentsBlurEnabled: boolean;
  flipToLockEnabled: boolean;
  intruderSelfieOptIn: boolean;
}

export interface LauncherPreferences {
  iconPackStyle: IconPackStyle;
  parallaxTiltEnabled: boolean;
  controlCenterTheme: ControlCenterTheme;
  customAccentHex: string;
  controlCenterLayout: ControlCenterLayout;
  homeMeshPreset: MeshPreset;
  lockMeshPreset: MeshPreset;
  homeWallpaperUri: string | null;
  lockWallpaperUri: string | null;
  homeBlurRadius: number;
  lockBlurRadius: number;
  clockStyle: ClockStyle;
  lockAnimationStyle: LockAnimationStyle;
  reducedMotion: boolean;
  themeMode: ThemeMode;
  language: AppLanguage;
  drawerLayoutMode: DrawerLayoutMode;
  dockSlots: DockSlot[];
  homeWidgets: HomeWidgetItem[];
  hiddenPackages: string[];
  appOverrides: Record<string, AppOverride>;
}

export const DEFAULT_PREFERENCES: LauncherPreferences = {
  iconPackStyle: IconPackStyle.VIVID_GLASS,
  parallaxTiltEnabled: true,
  controlCenterTheme: ControlCenterTheme.AURORA_CYAN,
  customAccentHex: '#38BDF8',
  controlCenterLayout: ControlCenterLayout.COMPACT_GRID,
  homeMeshPreset: MeshPreset.AURORA_MESH,
  lockMeshPreset: MeshPreset.SUNSET_SILK,
  homeWallpaperUri: null,
  lockWallpaperUri: null,
  homeBlurRadius: 10,
  lockBlurRadius: 16,
  clockStyle: ClockStyle.GLASS_STACKED,
  lockAnimationStyle: LockAnimationStyle.CRT_OFF,
  reducedMotion: false,
  themeMode: ThemeMode.DARK_GLASS,
  language: AppLanguage.ENGLISH,
  drawerLayoutMode: DrawerLayoutMode.VERTICAL,
  dockSlots: [
    { role: 'dialer', packageName: 'com.android.dialer' },
    { role: 'messages', packageName: 'com.android.mms' },
    { role: 'browser', packageName: 'com.android.chrome' },
    { role: 'camera', packageName: 'com.android.camera2' },
  ],
  homeWidgets: [
    { id: 'w-clock-1', type: 'clock', title: 'Clock', x: 24, y: 24, w: 320, h: 170 },
    { id: 'w-quick-1', type: 'quick_actions', title: 'Quick Actions', x: 24, y: 214, w: 320, h: 120 },
  ],
  hiddenPackages: [],
  appOverrides: {},
};

export const DEFAULT_TILES: ControlTilesState = {
  wifiEnabled: true,
  bluetoothEnabled: false,
  mobileDataEnabled: true,
  flashlightEnabled: false,
  dndEnabled: false,
  autoRotateEnabled: true,
  batterySaverEnabled: false,
  hotspotEnabled: false,
  brightness: 0.72,
  volume: 0.65,
};

export const DEFAULT_VAULT_META: VaultPersistedMeta = {
  pinHash: null,
  patternHash: null,
  recoveryHash: null,
  recoveryLast4: '',
  localContactHint: '',
  failedAttempts: 0,
  cooldownUntilEpochMs: 0,
  flagSecureEnabled: true,
  recentsBlurEnabled: true,
  flipToLockEnabled: true,
  intruderSelfieOptIn: false,
};

export const DEFAULT_APPS: LauncherAppInfo[] = [
  { packageName: 'com.android.dialer', className: 'MainActivity', label: 'Phone', iconKey: 'phone', dominantHue: 145, category: 'Communication', isSystemApp: true },
  { packageName: 'com.android.mms', className: 'ConversationList', label: 'Messages', iconKey: 'messages', dominantHue: 198, category: 'Communication', isSystemApp: true },
  { packageName: 'com.android.chrome', className: 'Main', label: 'Browser', iconKey: 'browser', dominantHue: 210, category: 'Internet', isSystemApp: true },
  { packageName: 'com.android.camera2', className: 'CameraLauncher', label: 'Camera', iconKey: 'camera', dominantHue: 24, category: 'Media', isSystemApp: true },
  { packageName: 'com.android.gallery3d', className: 'GalleryActivity', label: 'Gallery', iconKey: 'gallery', dominantHue: 320, category: 'Media', isSystemApp: true },
  { packageName: 'com.android.calculator2', className: 'Calculator', label: 'Calculator', iconKey: 'calculator', dominantHue: 38, category: 'Tools', isSystemApp: true },
  { packageName: 'com.android.deskclock', className: 'DeskClock', label: 'Clock', iconKey: 'clock', dominantHue: 258, category: 'Tools', isSystemApp: true },
  { packageName: 'com.android.calendar', className: 'AllInOneActivity', label: 'Calendar', iconKey: 'calendar', dominantHue: 350, category: 'Productivity', isSystemApp: true },
  { packageName: 'com.android.documentsui', className: 'LauncherActivity', label: 'Files', iconKey: 'files', dominantHue: 172, category: 'Tools', isSystemApp: true },
  { packageName: 'com.android.notes', className: 'NotesActivity', label: 'Notes', iconKey: 'notes', dominantHue: 48, category: 'Productivity', isSystemApp: false },
  { packageName: 'com.android.music', className: 'MusicActivity', label: 'Music', iconKey: 'music', dominantHue: 292, category: 'Media', isSystemApp: false },
  { packageName: 'com.android.maps', className: 'MapsActivity', label: 'Maps', iconKey: 'maps', dominantHue: 132, category: 'Navigation', isSystemApp: false },
  { packageName: 'com.android.mail', className: 'MailActivity', label: 'Mail', iconKey: 'mail', dominantHue: 222, category: 'Communication', isSystemApp: false },
  { packageName: 'com.android.contacts', className: 'ContactsActivity', label: 'Contacts', iconKey: 'contacts', dominantHue: 186, category: 'Communication', isSystemApp: true },
  { packageName: 'com.android.weather', className: 'WeatherActivity', label: 'Weather', iconKey: 'weather', dominantHue: 204, category: 'Lifestyle', isSystemApp: false },
  { packageName: 'com.android.settings', className: 'Settings', label: 'Settings', iconKey: 'settings', dominantHue: 215, category: 'System', isSystemApp: true },
  { packageName: 'com.android.terminal', className: 'TerminalActivity', label: 'Terminal', iconKey: 'terminal', dominantHue: 158, category: 'Developer', isSystemApp: false },
  { packageName: 'com.android.recorder', className: 'RecorderActivity', label: 'Recorder', iconKey: 'recorder', dominantHue: 10, category: 'Media', isSystemApp: false },
  { packageName: 'com.android.wallet', className: 'WalletActivity', label: 'Wallet', iconKey: 'wallet', dominantHue: 162, category: 'Finance', isSystemApp: false },
  { packageName: 'com.getmoddevice.glassvaultlauncher', className: 'MainActivity', label: 'Privacy Vault', iconKey: 'vault', dominantHue: 274, category: 'Security', isSystemApp: false },
];
