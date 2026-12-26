import React, { useEffect, useMemo, useState } from 'react';
import {
  Calculator,
  Calendar,
  Camera,
  Clock,
  CloudSun,
  Compass,
  FileText,
  Folder,
  Globe,
  Lock,
  Mail,
  MessageSquare,
  Mic,
  Music,
  Phone,
  Settings,
  Shield,
  Terminal,
  User,
  Wallet,
  Image as ImageIcon,
} from 'lucide-react';
import { computeGlassPalette } from '../lib/glassIconEngine';
import { formatLocalizedClock } from '../lib/i18n';
import {
  AppLanguage,
  AppOverride,
  ClockStyle,
  DisguisePreset,
  IconPackStyle,
  LockAnimationStyle,
  MESH_PRESET_COLORS,
  MeshPreset,
} from '../types/launcher';

export function AppGlyph({ iconKey, size = 24 }: { iconKey: string; size?: number }) {
  const props = { size, strokeWidth: 1.9 };
  switch (iconKey) {
    case 'phone': return <Phone {...props} />;
    case 'messages': return <MessageSquare {...props} />;
    case 'browser': return <Globe {...props} />;
    case 'camera': return <Camera {...props} />;
    case 'gallery': return <ImageIcon {...props} />;
    case 'calculator': return <Calculator {...props} />;
    case 'clock': return <Clock {...props} />;
    case 'calendar': return <Calendar {...props} />;
    case 'files': return <Folder {...props} />;
    case 'notes': return <FileText {...props} />;
    case 'music': return <Music {...props} />;
    case 'maps': return <Compass {...props} />;
    case 'mail': return <Mail {...props} />;
    case 'contacts': return <User {...props} />;
    case 'weather': return <CloudSun {...props} />;
    case 'settings': return <Settings {...props} />;
    case 'terminal': return <Terminal {...props} />;
    case 'recorder': return <Mic {...props} />;
    case 'wallet': return <Wallet {...props} />;
    case 'vault': return <Shield {...props} />;
    default: return <Folder {...props} />;
  }
}

interface GlassAppIconProps {
  iconKey: string;
  dominantHue: number;
  packStyle: IconPackStyle;
  override?: AppOverride | null;
  parallaxEnabled: boolean;
  isDark?: boolean;
  size?: number;
}

export const GlassAppIcon: React.FC<GlassAppIconProps> = ({
  iconKey,
  dominantHue,
  packStyle,
  override,
  parallaxEnabled,
  isDark = true,
  size = 60,
}) => {
  const [tilt, setTilt] = useState({ pitch: 0, roll: 0 });

  const activeStyle = override?.overridePack ?? packStyle;
  const activeHue = override?.customHue ?? dominantHue;
  const palette = useMemo(
    () => computeGlassPalette(activeHue, activeStyle, isDark),
    [activeHue, activeStyle, isDark]
  );

  const disguise = override?.disguisePreset ?? DisguisePreset.NONE;
  const resolvedGlyph =
    disguise === DisguisePreset.NOTES
      ? 'notes'
      : disguise === DisguisePreset.CALCULATOR
      ? 'calculator'
      : disguise === DisguisePreset.CLOCK
      ? 'clock'
      : iconKey;

  const handleMove = (e: React.MouseEvent<HTMLDivElement>) => {
    if (!parallaxEnabled) return;
    const rect = e.currentTarget.getBoundingClientRect();
    const rx = (e.clientX - rect.left) / rect.width - 0.5;
    const ry = (e.clientY - rect.top) / rect.height - 0.5;
    setTilt({ pitch: -ry * 18, roll: rx * 18 });
  };

  const handleLeave = () => setTilt({ pitch: 0, roll: 0 });

  const sheenX = 28 + tilt.roll * 1.4;
  const sheenY = 22 - tilt.pitch * 1.4;
  const radius = Math.round(size * 0.28);

  return (
    <div
      onMouseMove={handleMove}
      onMouseLeave={handleLeave}
      className="relative flex items-center justify-center select-none transition-transform duration-150 ease-out"
      style={{
        width: size,
        height: size,
        borderRadius: radius,
        background: `linear-gradient(145deg, ${palette.baseTop}, ${palette.baseBottom})`,
        boxShadow: `0 ${Math.round(size * 0.12)}px ${Math.round(size * 0.28)}px ${palette.shadow}, inset 0 1px 1px ${palette.innerBevel}`,
        border: `${activeStyle === IconPackStyle.NEON_RIM ? 2 : 1}px solid ${palette.rimGlow}`,
        transform: parallaxEnabled
          ? `perspective(420px) rotateX(${tilt.pitch}deg) rotateY(${tilt.roll}deg)`
          : undefined,
      }}
    >
      <div
        className="pointer-events-none absolute inset-0"
        style={{
          borderRadius: radius,
          background: `radial-gradient(circle at ${sheenX}% ${sheenY}%, rgba(255,255,255,0.42), transparent 62%)`,
        }}
      />
      <div className="relative z-10 flex items-center justify-center" style={{ color: palette.glyphTint }}>
        <AppGlyph iconKey={resolvedGlyph} size={Math.round(size * 0.46)} />
      </div>
    </div>
  );
};

interface WallpaperBackgroundProps {
  meshPreset: MeshPreset;
  wallpaperUri: string | null;
  blurRadius: number;
  isDark: boolean;
}

export const WallpaperBackground: React.FC<WallpaperBackgroundProps> = ({
  meshPreset,
  wallpaperUri,
  blurRadius,
  isDark,
}) => {
  const mesh = MESH_PRESET_COLORS[meshPreset];

  return (
    <div className="pointer-events-none fixed inset-0 z-0 overflow-hidden">
      {wallpaperUri ? (
        <img
          src={wallpaperUri}
          alt="Wallpaper background"
          referrerPolicy="no-referrer"
          className="h-full w-full object-cover scale-105 transition-all duration-300"
          style={{ filter: `blur(${blurRadius}px)` }}
        />
      ) : (
        <div
          className="h-full w-full scale-105 transition-all duration-500"
          style={{
            background: `radial-gradient(circle at 18% 22%, ${mesh.secondary}bb 0%, transparent 56%), radial-gradient(circle at 82% 70%, ${mesh.tertiary}a0 0%, transparent 55%), ${mesh.primary}`,
            filter: `blur(${Math.max(0, blurRadius * 0.8)}px)`,
          }}
        />
      )}
      <div
        className={`absolute inset-0 transition-colors duration-300 ${
          isDark ? 'bg-slate-950/30' : 'bg-white/60'
        }`}
      />
    </div>
  );
};

interface ClockWidgetProps {
  style: ClockStyle;
  language: AppLanguage;
  accentColor: string;
  isDark: boolean;
  compact?: boolean;
}

export const ClockWidget: React.FC<ClockWidgetProps> = ({
  style,
  language,
  accentColor,
  isDark,
  compact = false,
}) => {
  const [now, setNow] = useState(() => new Date());

  useEffect(() => {
    const id = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(id);
  }, []);

  const { time, date, hh, mm } = useMemo(() => formatLocalizedClock(now, language), [now, language]);

  const cardBase = isDark
    ? 'bg-slate-900/55 border-white/15 text-slate-50'
    : 'bg-white/75 border-slate-900/10 text-slate-900';

  if (style === ClockStyle.MINIMAL_PILL) {
    return (
      <div
        className={`glass-surface flex items-center justify-between gap-4 rounded-full border px-6 py-4 ${cardBase}`}
        style={{ borderColor: `${accentColor}55` }}
      >
        <span className={`font-display font-bold tracking-tight font-mono-nums ${compact ? 'text-2xl' : 'text-3xl'}`}>
          {time}
        </span>
        <span className="text-xs font-medium text-slate-600 dark:text-slate-300 truncate">{date}</span>
      </div>
    );
  }

  if (style === ClockStyle.ANALOG_CHRONO) {
    const hAngle = ((now.getHours() % 12) + now.getMinutes() / 60) * 30 - 90;
    const mAngle = now.getMinutes() * 6 - 90;
    const sAngle = now.getSeconds() * 6 - 90;
    const cx = 40;
    const cy = 40;
    const hand = (deg: number, len: number) => ({
      x: cx + len * Math.cos((deg * Math.PI) / 180),
      y: cy + len * Math.sin((deg * Math.PI) / 180),
    });
    const hEnd = hand(hAngle, 18);
    const mEnd = hand(mAngle, 26);
    const sEnd = hand(sAngle, 30);

    return (
      <div
        className={`glass-surface flex items-center gap-5 rounded-3xl border p-5 ${cardBase}`}
        style={{ borderColor: `${accentColor}55` }}
      >
        <svg width="80" height="80" viewBox="0 0 80 80" className="shrink-0">
          <circle cx={cx} cy={cy} r="36" fill={`${accentColor}22`} stroke={accentColor} strokeWidth="2.5" />
          <line x1={cx} y1={cy} x2={hEnd.x} y2={hEnd.y} stroke={isDark ? '#F8FAFC' : '#0F172A'} strokeWidth="3.8" strokeLinecap="round" />
          <line x1={cx} y1={cy} x2={mEnd.x} y2={mEnd.y} stroke={accentColor} strokeWidth="2.8" strokeLinecap="round" />
          <line x1={cx} y1={cy} x2={sEnd.x} y2={sEnd.y} stroke="#FB7185" strokeWidth="1.8" strokeLinecap="round" />
          <circle cx={cx} cy={cy} r="2.5" fill={accentColor} />
        </svg>
        <div className="min-w-0">
          <div className="font-display text-3xl font-bold tracking-tight font-mono-nums">{time}</div>
          <div className="mt-1 text-sm font-medium truncate" style={{ color: accentColor }}>
            {date}
          </div>
        </div>
      </div>
    );
  }

  if (style === ClockStyle.EDITORIAL_SPLIT) {
    return (
      <div
        className={`glass-surface rounded-3xl border p-5 ${cardBase}`}
        style={{ borderColor: `${accentColor}55` }}
      >
        <div className="flex items-baseline gap-1 font-display leading-none font-mono-nums">
          <span className={`${compact ? 'text-4xl' : 'text-5xl'} font-extrabold tracking-tight`}>{hh}</span>
          <span className={`${compact ? 'text-3xl' : 'text-4xl'} font-light`} style={{ color: accentColor }}>
            :
          </span>
          <span className={`${compact ? 'text-4xl' : 'text-5xl'} font-light`} style={{ color: accentColor }}>
            {mm}
          </span>
        </div>
        <div className="mt-2 text-xs font-medium text-slate-500 dark:text-slate-300">{date}</div>
      </div>
    );
  }

  if (style === ClockStyle.DIGITAL_MATRIX) {
    return (
      <div
        className={`glass-surface rounded-3xl border p-5 ${cardBase}`}
        style={{ borderColor: `${accentColor}66` }}
      >
        <div
          className={`font-mono-nums font-bold tracking-wider ${compact ? 'text-3xl' : 'text-5xl'}`}
          style={{ color: accentColor }}
        >
          {time}
        </div>
        <div className="mt-2 font-mono-nums text-xs text-slate-500 dark:text-slate-300">{date}</div>
      </div>
    );
  }

  // GLASS_STACKED default
  return (
    <div
      className={`glass-surface rounded-3xl border px-6 py-5 ${cardBase}`}
      style={{ borderColor: `${accentColor}55` }}
    >
      <div className="font-display flex flex-col leading-[0.98] font-mono-nums">
        <span className={`${compact ? 'text-4xl' : 'text-5xl'} font-extrabold`} style={{ color: accentColor }}>
          {hh}
        </span>
        <span className={`${compact ? 'text-4xl' : 'text-5xl'} font-light`}>{mm}</span>
      </div>
      <div className="mt-2 text-xs font-medium text-slate-500 dark:text-slate-300">{date}</div>
    </div>
  );
};

interface LockAnimationOverlayProps {
  animationStyle: LockAnimationStyle;
  reducedMotion: boolean;
  meshPreset: MeshPreset;
  wallpaperUri: string | null;
  blurRadius: number;
  clockStyle: ClockStyle;
  language: AppLanguage;
  accentColor: string;
  tapToLockLabel: string;
  onDismiss: () => void;
}

export const LockAnimationOverlay: React.FC<LockAnimationOverlayProps> = ({
  animationStyle,
  reducedMotion,
  meshPreset,
  wallpaperUri,
  blurRadius,
  clockStyle,
  language,
  accentColor,
  tapToLockLabel,
  onDismiss,
}) => {
  const animClass = reducedMotion
    ? ''
    : animationStyle === LockAnimationStyle.CRT_OFF
    ? 'anim-crt'
    : animationStyle === LockAnimationStyle.SHUTTER_SLIDE
    ? 'anim-shutter'
    : animationStyle === LockAnimationStyle.RIPPLE_COLLAPSE
    ? 'anim-ripple'
    : 'anim-blur';

  const mesh = MESH_PRESET_COLORS[meshPreset];

  return (
    <div
      onClick={onDismiss}
      role="button"
      tabIndex={0}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ' || e.key === 'Escape') onDismiss();
      }}
      className="fixed inset-0 z-50 flex cursor-pointer items-center justify-center bg-slate-950/85 backdrop-blur-md"
    >
      <div className={`relative flex h-full w-full flex-col items-center justify-between px-6 py-16 ${animClass}`}>
        {wallpaperUri ? (
          <img
            src={wallpaperUri}
            alt="Lock screen preview"
            referrerPolicy="no-referrer"
            className="pointer-events-none absolute inset-0 h-full w-full object-cover"
            style={{ filter: `blur(${blurRadius}px)` }}
          />
        ) : (
          <div
            className="pointer-events-none absolute inset-0"
            style={{
              background: `radial-gradient(circle at 24% 25%, ${mesh.secondary}cc 0%, transparent 55%), radial-gradient(circle at 78% 74%, ${mesh.tertiary}b0 0%, transparent 55%), ${mesh.primary}`,
              filter: `blur(${Math.max(0, blurRadius * 0.7)}px)`,
            }}
          />
        )}
        <div className="pointer-events-none absolute inset-0 bg-black/30" />

        <div className="relative z-10 w-full max-w-md">
          <ClockWidget
            style={clockStyle}
            language={language}
            accentColor={accentColor}
            isDark={true}
          />
        </div>

        <div
          className="relative z-10 flex items-center gap-2.5 rounded-full border px-6 py-3 text-sm font-semibold text-white glass-surface"
          style={{ borderColor: accentColor, backgroundColor: `${accentColor}2e` }}
        >
          <Lock size={16} style={{ color: accentColor }} />
          <span>{tapToLockLabel}</span>
          <span aria-hidden="true" className="opacity-50">·</span>
          <span className="text-xs font-medium opacity-80">{animationStyle.toUpperCase()}</span>
        </div>
      </div>
    </div>
  );
};
