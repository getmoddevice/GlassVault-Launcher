import React from 'react';
import {
  BatteryCharging,
  Bluetooth,
  Flashlight,
  Moon,
  RotateCw,
  Signal,
  Sun,
  Volume2,
  Wifi,
  WifiHigh,
} from 'lucide-react';
import { getStrings } from '../lib/i18n';
import {
  ControlCenterLayout,
  ControlCenterTheme,
  ControlTilesState,
  LauncherPreferences,
} from '../types/launcher';

interface ControlCenterScreenProps {
  preferences: LauncherPreferences;
  tilesState: ControlTilesState;
  accentColor: string;
  isDark: boolean;
  onSelectTheme: (theme: ControlCenterTheme) => void;
  onSelectCustomAccent: (hex: string) => void;
  onSelectLayout: (layout: ControlCenterLayout) => void;
  onTileToggle: (tileId: keyof Omit<ControlTilesState, 'brightness' | 'volume'>) => void;
  onBrightnessChange: (value: number) => void;
  onVolumeChange: (value: number) => void;
}

const CUSTOM_PALETTE = ['#38BDF8', '#10B981', '#F43F5E', '#A855F7', '#F59E0B', '#EC4899'];

export const ControlCenterScreen: React.FC<ControlCenterScreenProps> = ({
  preferences,
  tilesState,
  accentColor,
  isDark,
  onSelectTheme,
  onSelectCustomAccent,
  onSelectLayout,
  onTileToggle,
  onBrightnessChange,
  onVolumeChange,
}) => {
  const s = getStrings(preferences.language);
  const cardSurface = isDark
    ? 'bg-slate-900/55 border-white/15 text-slate-50'
    : 'bg-white/75 border-slate-900/10 text-slate-900';

  const themeLabels: Record<ControlCenterTheme, string> = {
    [ControlCenterTheme.AURORA_CYAN]: s.ccThemeAurora,
    [ControlCenterTheme.EMERALD_GLASS]: s.ccThemeEmerald,
    [ControlCenterTheme.SUNSET_CORAL]: s.ccThemeSunset,
    [ControlCenterTheme.ROYAL_VIOLET]: s.ccThemeViolet,
    [ControlCenterTheme.OBSIDIAN_CLEAR]: s.ccThemeObsidian,
    [ControlCenterTheme.CUSTOM_ACCENT]: s.ccThemeCustom,
  };

  const tiles: Array<{
    id: keyof Omit<ControlTilesState, 'brightness' | 'volume'>;
    label: string;
    icon: React.ReactNode;
    active: boolean;
  }> = [
    { id: 'wifiEnabled', label: s.tileWifi, icon: <Wifi size={20} />, active: tilesState.wifiEnabled },
    { id: 'bluetoothEnabled', label: s.tileBluetooth, icon: <Bluetooth size={20} />, active: tilesState.bluetoothEnabled },
    { id: 'mobileDataEnabled', label: s.tileMobileData, icon: <Signal size={20} />, active: tilesState.mobileDataEnabled },
    { id: 'flashlightEnabled', label: s.tileFlashlight, icon: <Flashlight size={20} />, active: tilesState.flashlightEnabled },
    { id: 'dndEnabled', label: s.tileDnd, icon: <Moon size={20} />, active: tilesState.dndEnabled },
    { id: 'autoRotateEnabled', label: s.tileRotation, icon: <RotateCw size={20} />, active: tilesState.autoRotateEnabled },
    { id: 'batterySaverEnabled', label: s.tileBattery, icon: <BatteryCharging size={20} />, active: tilesState.batterySaverEnabled },
    { id: 'hotspotEnabled', label: s.tileHotspot, icon: <WifiHigh size={20} />, active: tilesState.hotspotEnabled },
  ];

  const isCapsule = preferences.controlCenterLayout === ControlCenterLayout.CAPSULE_DOCK;

  const tilesBlock = (
    <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
      {tiles.map((tile) => (
        <button
          key={tile.id}
          onClick={() => onTileToggle(tile.id)}
          className={`glass-surface flex items-center gap-3 border px-4 py-4 text-left transition-all active:scale-[0.98] ${
            isCapsule ? 'rounded-full' : 'rounded-2xl'
          } ${cardSurface}`}
          style={{
            borderColor: tile.active ? accentColor : undefined,
            backgroundColor: tile.active ? `${accentColor}30` : undefined,
          }}
        >
          <div style={{ color: tile.active ? accentColor : undefined }} className="shrink-0">
            {tile.icon}
          </div>
          <div className="min-w-0">
            <div className={`truncate text-sm ${tile.active ? 'font-semibold' : 'font-medium'}`}>
              {tile.label}
            </div>
            <div className="text-[11px] opacity-65">{tile.active ? 'On' : 'Off'}</div>
          </div>
        </button>
      ))}
    </div>
  );

  const slidersBlock = (
    <div
      className={`glass-surface rounded-3xl border p-6 flex flex-col gap-5 ${cardSurface}`}
      style={{ borderColor: `${accentColor}45` }}
    >
      <div className="flex flex-col gap-2">
        <div className="flex items-center justify-between text-sm font-medium">
          <span className="flex items-center gap-2">
            <Sun size={18} style={{ color: accentColor }} />
            {s.sliderBrightness}
          </span>
          <span className="font-mono-nums text-xs opacity-75">
            {Math.round(tilesState.brightness * 100)}%
          </span>
        </div>
        <input
          type="range"
          min={0.15}
          max={1}
          step={0.01}
          value={tilesState.brightness}
          onChange={(e) => onBrightnessChange(Number(e.target.value))}
          className="h-2 w-full cursor-pointer rounded-full accent-cyan-400"
          style={{ accentColor }}
        />
      </div>

      <div className="flex flex-col gap-2">
        <div className="flex items-center justify-between text-sm font-medium">
          <span className="flex items-center gap-2">
            <Volume2 size={18} style={{ color: accentColor }} />
            {s.sliderVolume}
          </span>
          <span className="font-mono-nums text-xs opacity-75">
            {Math.round(tilesState.volume * 100)}%
          </span>
        </div>
        <input
          type="range"
          min={0}
          max={1}
          step={0.01}
          value={tilesState.volume}
          onChange={(e) => onVolumeChange(Number(e.target.value))}
          className="h-2 w-full cursor-pointer rounded-full accent-cyan-400"
          style={{ accentColor }}
        />
      </div>
    </div>
  );

  return (
    <div className="mx-auto flex w-full max-w-6xl flex-col gap-6 px-4 py-6 sm:px-6">
      <div>
        <h1 className="font-display text-2xl font-bold tracking-tight">{s.ccTitle}</h1>
        <p className="mt-1 text-sm opacity-70">
          Interactive toggle tiles, brightness preview, media volume, and glass accent themes.
        </p>
      </div>

      {/* Theme & Layout Selector */}
      <div
        className={`glass-surface rounded-3xl border p-6 flex flex-col gap-5 ${cardSurface}`}
        style={{ borderColor: `${accentColor}40` }}
      >
        <div className="flex flex-col gap-2.5">
          <span className="text-xs font-semibold" style={{ color: accentColor }}>
            {s.ccThemeLabel}
          </span>
          <div className="flex flex-wrap gap-2">
            {Object.values(ControlCenterTheme).map((theme) => (
              <button
                key={theme}
                onClick={() => onSelectTheme(theme)}
                className={`rounded-xl border px-3.5 py-2 text-xs font-medium transition-colors whitespace-nowrap ${
                  preferences.controlCenterTheme === theme
                    ? 'text-slate-950 border-transparent'
                    : 'border-white/15 bg-white/5 hover:bg-white/15'
                }`}
                style={
                  preferences.controlCenterTheme === theme
                    ? { backgroundColor: accentColor }
                    : undefined
                }
              >
                {themeLabels[theme]}
              </button>
            ))}
          </div>

          {preferences.controlCenterTheme === ControlCenterTheme.CUSTOM_ACCENT && (
            <div className="mt-1 flex items-center gap-3">
              {CUSTOM_PALETTE.map((hex) => (
                <button
                  key={hex}
                  onClick={() => onSelectCustomAccent(hex)}
                  aria-label={`Select accent ${hex}`}
                  className="h-8 w-8 rounded-full transition-transform hover:scale-110"
                  style={{
                    backgroundColor: hex,
                    border:
                      preferences.customAccentHex === hex
                        ? '3px solid #FFFFFF'
                        : '1px solid rgba(255,255,255,0.45)',
                  }}
                />
              ))}
            </div>
          )}
        </div>

        <div className="flex flex-col gap-2.5">
          <span className="text-xs font-semibold" style={{ color: accentColor }}>
            {s.ccLayoutLabel}
          </span>
          <div className="inline-flex w-fit flex-wrap gap-1 rounded-xl bg-black/20 p-1">
            {[
              { id: ControlCenterLayout.COMPACT_GRID, label: s.ccLayoutCompact },
              { id: ControlCenterLayout.SLIDERS_FIRST, label: s.ccLayoutSliders },
              { id: ControlCenterLayout.CAPSULE_DOCK, label: s.ccLayoutCapsule },
            ].map((layout) => (
              <button
                key={layout.id}
                onClick={() => onSelectLayout(layout.id)}
                className={`rounded-lg px-3.5 py-2 text-xs font-medium transition-colors whitespace-nowrap ${
                  preferences.controlCenterLayout === layout.id
                    ? 'text-slate-950'
                    : 'opacity-75 hover:opacity-100'
                }`}
                style={
                  preferences.controlCenterLayout === layout.id
                    ? { backgroundColor: accentColor }
                    : undefined
                }
              >
                {layout.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      {preferences.controlCenterLayout === ControlCenterLayout.SLIDERS_FIRST ? (
        <>
          {slidersBlock}
          {tilesBlock}
        </>
      ) : (
        <>
          {tilesBlock}
          {slidersBlock}
        </>
      )}
    </div>
  );
};
