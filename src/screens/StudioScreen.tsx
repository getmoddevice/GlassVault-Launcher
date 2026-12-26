import React, { useRef } from 'react';
import { Image as ImageIcon, Lock, Upload } from 'lucide-react';
import { ClockWidget, GlassAppIcon } from '../components/GlassWidgets';
import { getStrings } from '../lib/i18n';
import {
  AppFilterConfig,
  ClockStyle,
  ControlCenterLayout,
  ControlCenterTheme,
  IconPackStyle,
  LauncherPreferences,
  LockAnimationStyle,
  MESH_PRESET_COLORS,
  MeshPreset,
} from '../types/launcher';

interface StudioScreenProps {
  preferences: LauncherPreferences;
  appFilter: AppFilterConfig;
  accentColor: string;
  isDark: boolean;
  onSelectIconPack: (pack: IconPackStyle) => void;
  onToggleParallax: (enabled: boolean) => void;
  onImportAppFilter: (xmlContent: string) => void;
  onSelectHomeMesh: (mesh: MeshPreset) => void;
  onSelectLockMesh: (mesh: MeshPreset) => void;
  onSelectHomeWallpaper: (dataUrl: string | null) => void;
  onSelectLockWallpaper: (dataUrl: string | null) => void;
  onHomeBlurChange: (blur: number) => void;
  onLockBlurChange: (blur: number) => void;
  onSelectClockStyle: (style: ClockStyle) => void;
  onSelectLockAnim: (anim: LockAnimationStyle) => void;
  onToggleReducedMotion: (enabled: boolean) => void;
  onPreviewLock: () => void;
  onSelectCcTheme: (theme: ControlCenterTheme) => void;
  onSelectCcLayout: (layout: ControlCenterLayout) => void;
}

export const StudioScreen: React.FC<StudioScreenProps> = ({
  preferences,
  appFilter,
  accentColor,
  isDark,
  onSelectIconPack,
  onToggleParallax,
  onImportAppFilter,
  onSelectHomeMesh,
  onSelectLockMesh,
  onSelectHomeWallpaper,
  onSelectLockWallpaper,
  onHomeBlurChange,
  onLockBlurChange,
  onSelectClockStyle,
  onSelectLockAnim,
  onToggleReducedMotion,
  onPreviewLock,
  onSelectCcTheme,
  onSelectCcLayout,
}) => {
  const s = getStrings(preferences.language);
  const homeImgRef = useRef<HTMLInputElement>(null);
  const lockImgRef = useRef<HTMLInputElement>(null);
  const xmlRef = useRef<HTMLInputElement>(null);

  const cardSurface = isDark
    ? 'bg-slate-900/55 border-white/15 text-slate-50'
    : 'bg-white/75 border-slate-900/10 text-slate-900';

  const readFileAsDataUrl = (file: File, cb: (url: string) => void) => {
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') cb(reader.result);
    };
    reader.readAsDataURL(file);
  };

  const packLabels: Record<IconPackStyle, string> = {
    [IconPackStyle.VIVID_GLASS]: s.packVividGlass,
    [IconPackStyle.OBSIDIAN_MONO]: s.packObsidianMono,
    [IconPackStyle.NEON_RIM]: s.packNeonRim,
    [IconPackStyle.PASTEL_FROST]: s.packPastelFrost,
    [IconPackStyle.ADAPTIVE_ORIGINAL]: s.packAdaptiveOriginal,
  };

  const clockLabels: Record<ClockStyle, string> = {
    [ClockStyle.GLASS_STACKED]: s.clockGlassStacked,
    [ClockStyle.MINIMAL_PILL]: s.clockMinimalPill,
    [ClockStyle.ANALOG_CHRONO]: s.clockAnalogChrono,
    [ClockStyle.EDITORIAL_SPLIT]: s.clockEditorialSplit,
    [ClockStyle.DIGITAL_MATRIX]: s.clockDigitalMatrix,
  };

  const lockAnimLabels: Record<LockAnimationStyle, string> = {
    [LockAnimationStyle.CRT_OFF]: s.lockAnimCrt,
    [LockAnimationStyle.GLASS_BLUR_FADE]: s.lockAnimBlur,
    [LockAnimationStyle.SHUTTER_SLIDE]: s.lockAnimShutter,
    [LockAnimationStyle.RIPPLE_COLLAPSE]: s.lockAnimRipple,
  };

  return (
    <div className="mx-auto flex w-full max-w-6xl flex-col gap-6 px-4 py-6 sm:px-6">
      <div>
        <h1 className="font-display text-2xl font-bold tracking-tight">{s.studioTitle}</h1>
        <p className="mt-1 text-sm opacity-70">
          Customize procedural 3D glass icons, appfilter.xml mappings, dual wallpapers, clock faces, and lock animations.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* 3D Glass Icon Pack Section */}
        <section
          className={`glass-surface rounded-3xl border p-6 flex flex-col gap-5 ${cardSurface}`}
          style={{ borderColor: `${accentColor}45` }}
        >
          <h2 className="font-display text-base font-semibold" style={{ color: accentColor }}>
            {s.iconPackTitle}
          </h2>

          <div className="flex items-center justify-around py-2">
            {[
              { key: 'phone', hue: 145 },
              { key: 'camera', hue: 25 },
              { key: 'browser', hue: 205 },
              { key: 'vault', hue: 275 },
            ].map((item) => (
              <GlassAppIcon
                key={item.key}
                iconKey={item.key}
                dominantHue={item.hue}
                packStyle={preferences.iconPackStyle}
                parallaxEnabled={preferences.parallaxTiltEnabled}
                isDark={isDark}
                size={60}
              />
            ))}
          </div>

          <div className="flex flex-wrap gap-2">
            {Object.values(IconPackStyle).map((pack) => (
              <button
                key={pack}
                onClick={() => onSelectIconPack(pack)}
                className={`rounded-xl border px-3 py-2 text-xs font-medium transition-colors whitespace-nowrap ${
                  preferences.iconPackStyle === pack
                    ? 'text-slate-950 border-transparent'
                    : 'border-white/15 bg-white/5 hover:bg-white/15'
                }`}
                style={preferences.iconPackStyle === pack ? { backgroundColor: accentColor } : undefined}
              >
                {packLabels[pack]}
              </button>
            ))}
          </div>

          <label className="flex items-center justify-between text-sm">
            <span>{s.parallaxTiltLabel}</span>
            <input
              type="checkbox"
              checked={preferences.parallaxTiltEnabled}
              onChange={(e) => onToggleParallax(e.target.checked)}
              className="h-5 w-5 accent-cyan-400"
              style={{ accentColor }}
            />
          </label>

          <div className="flex flex-col gap-2 border-t border-white/10 pt-4">
            <input
              ref={xmlRef}
              type="file"
              accept=".xml,text/xml,application/xml"
              className="hidden"
              onChange={(e) => {
                const f = e.target.files?.[0];
                if (!f) return;
                f.text().then(onImportAppFilter);
                e.target.value = '';
              }}
            />
            <button
              onClick={() => xmlRef.current?.click()}
              className="flex items-center justify-center gap-2 rounded-xl border border-white/20 bg-white/5 py-2.5 text-xs font-medium hover:bg-white/15 transition-colors"
            >
              <Upload size={14} />
              <span>{s.importAppfilter}</span>
            </button>
            <div className="text-xs opacity-65 font-mono-nums">
              {s.appfilterLoaded} {Object.keys(appFilter.mappings).length} · Scale {appFilter.scaleFactor.toFixed(2)}
            </div>
          </div>
        </section>

        {/* Clocks & Lock Animations */}
        <section
          className={`glass-surface rounded-3xl border p-6 flex flex-col gap-5 ${cardSurface}`}
          style={{ borderColor: `${accentColor}45` }}
        >
          <h2 className="font-display text-base font-semibold" style={{ color: accentColor }}>
            {s.clockStyleLabel}
          </h2>

          <ClockWidget
            style={preferences.clockStyle}
            language={preferences.language}
            accentColor={accentColor}
            isDark={isDark}
            compact={true}
          />

          <div className="flex flex-wrap gap-2">
            {Object.values(ClockStyle).map((style) => (
              <button
                key={style}
                onClick={() => onSelectClockStyle(style)}
                className={`rounded-xl border px-3 py-1.5 text-xs font-medium transition-colors whitespace-nowrap ${
                  preferences.clockStyle === style
                    ? 'text-slate-950 border-transparent'
                    : 'border-white/15 bg-white/5 hover:bg-white/15'
                }`}
                style={preferences.clockStyle === style ? { backgroundColor: accentColor } : undefined}
              >
                {clockLabels[style]}
              </button>
            ))}
          </div>

          <div className="flex flex-col gap-3 border-t border-white/10 pt-4">
            <h3 className="text-sm font-semibold" style={{ color: accentColor }}>
              {s.lockAnimLabel}
            </h3>
            <div className="flex flex-wrap gap-2">
              {Object.values(LockAnimationStyle).map((anim) => (
                <button
                  key={anim}
                  onClick={() => onSelectLockAnim(anim)}
                  className={`rounded-xl border px-3 py-1.5 text-xs font-medium transition-colors whitespace-nowrap ${
                    preferences.lockAnimationStyle === anim
                      ? 'text-slate-950 border-transparent'
                      : 'border-white/15 bg-white/5 hover:bg-white/15'
                  }`}
                  style={
                    preferences.lockAnimationStyle === anim ? { backgroundColor: accentColor } : undefined
                  }
                >
                  {lockAnimLabels[anim]}
                </button>
              ))}
            </div>
            <label className="flex items-center justify-between text-sm">
              <span>{s.reducedMotion}</span>
              <input
                type="checkbox"
                checked={preferences.reducedMotion}
                onChange={(e) => onToggleReducedMotion(e.target.checked)}
                className="h-5 w-5 accent-cyan-400"
                style={{ accentColor }}
              />
            </label>
            <button
              onClick={onPreviewLock}
              className="flex items-center justify-center gap-2 rounded-xl py-2.5 text-sm font-semibold text-slate-950 transition-transform active:scale-[0.98]"
              style={{ backgroundColor: accentColor }}
            >
              <Lock size={15} />
              <span>{s.previewLockAnim}</span>
            </button>
          </div>
        </section>

        {/* Home Wallpaper Card */}
        <WallpaperCard
          title={s.wallpaperHome}
          meshPreset={preferences.homeMeshPreset}
          blurRadius={preferences.homeBlurRadius}
          accentColor={accentColor}
          isDark={isDark}
          meshLabel={s.meshGenerator}
          blurLabel={s.blurIntensity}
          pickLabel={s.pickGallery}
          fileInputRef={homeImgRef}
          onPickFile={(f) => readFileAsDataUrl(f, onSelectHomeWallpaper)}
          onSelectMesh={(m) => {
            onSelectHomeWallpaper(null);
            onSelectHomeMesh(m);
          }}
          onBlurChange={onHomeBlurChange}
        />

        {/* Lock Wallpaper Card */}
        <WallpaperCard
          title={s.wallpaperLock}
          meshPreset={preferences.lockMeshPreset}
          blurRadius={preferences.lockBlurRadius}
          accentColor={accentColor}
          isDark={isDark}
          meshLabel={s.meshGenerator}
          blurLabel={s.blurIntensity}
          pickLabel={s.pickGallery}
          fileInputRef={lockImgRef}
          onPickFile={(f) => readFileAsDataUrl(f, onSelectLockWallpaper)}
          onSelectMesh={(m) => {
            onSelectLockWallpaper(null);
            onSelectLockMesh(m);
          }}
          onBlurChange={onLockBlurChange}
        />
      </div>

      {/* Control Center Preset Quick Switcher */}
      <section
        className={`glass-surface rounded-3xl border p-6 flex flex-wrap items-center justify-between gap-4 ${cardSurface}`}
        style={{ borderColor: `${accentColor}40` }}
      >
        <div className="flex flex-col gap-2">
          <span className="text-xs font-semibold" style={{ color: accentColor }}>
            {s.ccThemeLabel}
          </span>
          <div className="flex flex-wrap gap-2">
            {Object.values(ControlCenterTheme).map((t) => (
              <button
                key={t}
                onClick={() => onSelectCcTheme(t)}
                className={`rounded-xl border px-3 py-1.5 text-xs font-medium ${
                  preferences.controlCenterTheme === t
                    ? 'text-slate-950 border-transparent'
                    : 'border-white/15 bg-white/5 hover:bg-white/15'
                }`}
                style={preferences.controlCenterTheme === t ? { backgroundColor: accentColor } : undefined}
              >
                {t}
              </button>
            ))}
          </div>
        </div>
        <div className="flex flex-col gap-2">
          <span className="text-xs font-semibold" style={{ color: accentColor }}>
            {s.ccLayoutLabel}
          </span>
          <div className="inline-flex gap-1 rounded-xl bg-black/20 p-1">
            {Object.values(ControlCenterLayout).map((l) => (
              <button
                key={l}
                onClick={() => onSelectCcLayout(l)}
                className={`rounded-lg px-3 py-1.5 text-xs font-medium ${
                  preferences.controlCenterLayout === l ? 'text-slate-950' : 'opacity-75'
                }`}
                style={preferences.controlCenterLayout === l ? { backgroundColor: accentColor } : undefined}
              >
                {l}
              </button>
            ))}
          </div>
        </div>
      </section>
    </div>
  );
};

interface WallpaperCardProps {
  title: string;
  meshPreset: MeshPreset;
  blurRadius: number;
  accentColor: string;
  isDark: boolean;
  meshLabel: string;
  blurLabel: string;
  pickLabel: string;
  fileInputRef: React.RefObject<HTMLInputElement | null>;
  onPickFile: (file: File) => void;
  onSelectMesh: (mesh: MeshPreset) => void;
  onBlurChange: (blur: number) => void;
}

const WallpaperCard: React.FC<WallpaperCardProps> = ({
  title,
  meshPreset,
  blurRadius,
  accentColor,
  isDark,
  meshLabel,
  blurLabel,
  pickLabel,
  fileInputRef,
  onPickFile,
  onSelectMesh,
  onBlurChange,
}) => {
  const cardSurface = isDark
    ? 'bg-slate-900/55 border-white/15 text-slate-50'
    : 'bg-white/75 border-slate-900/10 text-slate-900';

  return (
    <section
      className={`glass-surface rounded-3xl border p-6 flex flex-col gap-4 ${cardSurface}`}
      style={{ borderColor: `${accentColor}40` }}
    >
      <div className="flex items-center justify-between gap-2">
        <h2 className="font-display text-base font-semibold" style={{ color: accentColor }}>
          {title}
        </h2>
        <input
          ref={fileInputRef}
          type="file"
          accept="image/*"
          className="hidden"
          onChange={(e) => {
            const f = e.target.files?.[0];
            if (f) onPickFile(f);
            e.target.value = '';
          }}
        />
        <button
          onClick={() => fileInputRef.current?.click()}
          className="flex items-center gap-1.5 rounded-xl border border-white/20 bg-white/5 px-3 py-1.5 text-xs font-medium hover:bg-white/15 transition-colors"
        >
          <ImageIcon size={14} />
          <span>{pickLabel}</span>
        </button>
      </div>

      <div className="flex flex-col gap-2">
        <span className="text-xs opacity-75">{meshLabel}</span>
        <div className="flex flex-wrap gap-3">
          {Object.values(MeshPreset).map((preset) => {
            const p = MESH_PRESET_COLORS[preset];
            return (
              <button
                key={preset}
                onClick={() => onSelectMesh(preset)}
                title={p.label}
                aria-label={p.label}
                className="h-11 w-11 rounded-full transition-transform hover:scale-105"
                style={{
                  background: `linear-gradient(135deg, ${p.primary}, ${p.secondary}, ${p.tertiary})`,
                  border:
                    meshPreset === preset
                      ? `3px solid ${accentColor}`
                      : '1px solid rgba(255,255,255,0.35)',
                }}
              />
            );
          })}
        </div>
      </div>

      <label className="flex flex-col gap-1.5 text-xs font-medium">
        <span className="font-mono-nums">
          {blurLabel}: {Math.round(blurRadius)}px
        </span>
        <input
          type="range"
          min={0}
          max={32}
          value={blurRadius}
          onChange={(e) => onBlurChange(Number(e.target.value))}
          className="w-full accent-cyan-400"
          style={{ accentColor }}
        />
      </label>
    </section>
  );
};
