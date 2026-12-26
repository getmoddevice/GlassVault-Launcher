import React from 'react';
import { Globe, Info, LayoutGrid, Palette } from 'lucide-react';
import { getStrings } from '../lib/i18n';
import {
  AppLanguage,
  DrawerLayoutMode,
  LauncherPreferences,
  ThemeMode,
} from '../types/launcher';

interface SettingsAboutScreenProps {
  preferences: LauncherPreferences;
  accentColor: string;
  isDark: boolean;
  onSelectLanguage: (lang: AppLanguage) => void;
  onSelectThemeMode: (mode: ThemeMode) => void;
  onSelectDrawerLayout: (layout: DrawerLayoutMode) => void;
  onOpenStudio: () => void;
  onOpenControl: () => void;
}

export const SettingsAboutScreen: React.FC<SettingsAboutScreenProps> = ({
  preferences,
  accentColor,
  isDark,
  onSelectLanguage,
  onSelectThemeMode,
  onSelectDrawerLayout,
  onOpenStudio,
  onOpenControl,
}) => {
  const s = getStrings(preferences.language);
  const cardSurface = isDark
    ? 'bg-slate-900/55 border-white/15 text-slate-50'
    : 'bg-white/75 border-slate-900/10 text-slate-900';

  return (
    <div className="mx-auto flex w-full max-w-6xl flex-col gap-6 px-4 py-6 sm:px-6">
      <div>
        <h1 className="font-display text-2xl font-bold tracking-tight">{s.navSettings}</h1>
        <p className="mt-1 text-sm opacity-70">
          Language preferences, appearance theme, app drawer layout, and attribution.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="flex flex-col gap-6">
          {/* Language Toggle */}
          <section
            className={`glass-surface rounded-3xl border p-6 flex flex-col gap-4 ${cardSurface}`}
            style={{ borderColor: `${accentColor}40` }}
          >
            <div className="flex items-center gap-2.5">
              <Globe size={18} style={{ color: accentColor }} />
              <h2 className="font-display text-base font-semibold">{s.languageLabel}</h2>
            </div>
            <div className="inline-flex w-fit flex-wrap gap-1 rounded-xl bg-black/20 p-1">
              {[
                { id: AppLanguage.SYSTEM, label: s.langSystem },
                { id: AppLanguage.ENGLISH, label: s.langEnglish },
                { id: AppLanguage.BANGLA, label: s.langBangla },
              ].map((opt) => (
                <button
                  key={opt.id}
                  onClick={() => onSelectLanguage(opt.id)}
                  className={`rounded-lg px-4 py-2 text-xs font-medium transition-colors ${
                    preferences.language === opt.id ? 'text-slate-950' : 'opacity-75 hover:opacity-100'
                  }`}
                  style={preferences.language === opt.id ? { backgroundColor: accentColor } : undefined}
                >
                  {opt.label}
                </button>
              ))}
            </div>
          </section>

          {/* Theme Mode */}
          <section
            className={`glass-surface rounded-3xl border p-6 flex flex-col gap-4 ${cardSurface}`}
            style={{ borderColor: `${accentColor}40` }}
          >
            <div className="flex items-center gap-2.5">
              <Palette size={18} style={{ color: accentColor }} />
              <h2 className="font-display text-base font-semibold">{s.themeModeLabel}</h2>
            </div>
            <div className="inline-flex w-fit flex-wrap gap-1 rounded-xl bg-black/20 p-1">
              {[
                { id: ThemeMode.DARK_GLASS, label: s.themeDarkGlass },
                { id: ThemeMode.LIGHT, label: s.themeLight },
                { id: ThemeMode.SYSTEM, label: s.themeSystem },
              ].map((opt) => (
                <button
                  key={opt.id}
                  onClick={() => onSelectThemeMode(opt.id)}
                  className={`rounded-lg px-4 py-2 text-xs font-medium transition-colors ${
                    preferences.themeMode === opt.id ? 'text-slate-950' : 'opacity-75 hover:opacity-100'
                  }`}
                  style={preferences.themeMode === opt.id ? { backgroundColor: accentColor } : undefined}
                >
                  {opt.label}
                </button>
              ))}
            </div>
          </section>

          {/* Drawer Layout */}
          <section
            className={`glass-surface rounded-3xl border p-6 flex flex-col gap-4 ${cardSurface}`}
            style={{ borderColor: `${accentColor}40` }}
          >
            <div className="flex items-center gap-2.5">
              <LayoutGrid size={18} style={{ color: accentColor }} />
              <h2 className="font-display text-base font-semibold">{s.drawerLayoutLabel}</h2>
            </div>
            <div className="inline-flex w-fit gap-1 rounded-xl bg-black/20 p-1">
              {[
                { id: DrawerLayoutMode.VERTICAL, label: s.drawerVertical },
                { id: DrawerLayoutMode.HORIZONTAL, label: s.drawerHorizontal },
              ].map((opt) => (
                <button
                  key={opt.id}
                  onClick={() => onSelectDrawerLayout(opt.id)}
                  className={`rounded-lg px-4 py-2 text-xs font-medium transition-colors ${
                    preferences.drawerLayoutMode === opt.id
                      ? 'text-slate-950'
                      : 'opacity-75 hover:opacity-100'
                  }`}
                  style={
                    preferences.drawerLayoutMode === opt.id
                      ? { backgroundColor: accentColor }
                      : undefined
                  }
                >
                  {opt.label}
                </button>
              ))}
            </div>
            <div className="flex gap-3 pt-1">
              <button
                onClick={onOpenStudio}
                className="flex-1 rounded-xl py-2.5 text-xs font-semibold text-slate-950"
                style={{ backgroundColor: accentColor }}
              >
                {s.navStudio}
              </button>
              <button
                onClick={onOpenControl}
                className="flex-1 rounded-xl border border-white/20 bg-white/5 py-2.5 text-xs font-semibold hover:bg-white/15"
              >
                {s.navControl}
              </button>
            </div>
          </section>
        </div>

        {/* About & Attribution */}
        <section
          className={`glass-surface rounded-3xl border p-6 flex flex-col gap-5 ${cardSurface}`}
          style={{ borderColor: `${accentColor}50` }}
        >
          <div className="flex items-center gap-2.5">
            <Info size={18} style={{ color: accentColor }} />
            <h2 className="font-display text-lg font-bold">{s.aboutTitle}</h2>
          </div>

          <div className="text-sm opacity-80">{s.aboutVersion}</div>

          <div className="flex items-center gap-4 pt-1">
            <img
              src="/assets/brand_logo.jpg"
              alt="GETMODDEVICE logo"
              referrerPolicy="no-referrer"
              className="h-20 w-20 rounded-2xl object-cover border border-white/20 bg-slate-900"
            />
            <img
              src="/assets/developer_photo.jpg"
              alt="Md Jubair portrait"
              referrerPolicy="no-referrer"
              className="h-20 w-20 rounded-full object-cover border border-white/20 bg-slate-900"
            />
          </div>

          <div className="flex flex-col gap-1">
            <div className="font-display text-lg font-bold" style={{ color: accentColor }}>
              {s.devAttribution}
            </div>
            <div className="text-sm font-medium">{s.devAttributionBn}</div>
            <p className="mt-1 text-xs opacity-70">{s.devCreditNote}</p>
          </div>

          <div className="border-t border-white/10 pt-4 text-xs leading-relaxed opacity-75">
            {s.recoveryZeroBilling}
          </div>
        </section>
      </div>
    </div>
  );
};
