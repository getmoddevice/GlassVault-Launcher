import React, { useMemo, useState } from 'react';
import {
  ChevronLeft,
  ChevronRight,
  Lock,
  Plus,
  Search,
  Settings,
  Shield,
  SlidersHorizontal,
  Trash2,
  X,
} from 'lucide-react';
import { ClockWidget, GlassAppIcon } from '../components/GlassWidgets';
import { getStrings } from '../lib/i18n';
import {
  AppOverride,
  DisguisePreset,
  DockSlot,
  DrawerLayoutMode,
  HomeWidgetItem,
  IconPackStyle,
  LauncherAppInfo,
  LauncherPreferences,
} from '../types/launcher';

interface HomeAndDrawerScreenProps {
  apps: LauncherAppInfo[];
  preferences: LauncherPreferences;
  accentColor: string;
  isDark: boolean;
  isDrawerMode: boolean;
  onOpenDrawer: () => void;
  onCloseDrawer: () => void;
  onOpenControlCenter: () => void;
  onOpenVault: () => void;
  onOpenSettings: () => void;
  onOpenStudio: () => void;
  onTriggerLock: () => void;
  onSaveOverride: (override: AppOverride) => void;
  onClearOverride: (packageName: string) => void;
  onHidePackage: (packageName: string) => void;
  onUpdateDockSlot: (role: DockSlot['role'], packageName: string | null) => void;
  onUpdateHomeWidgets: (widgets: HomeWidgetItem[]) => void;
  onLaunchNotice: (msg: string) => void;
}

export function effectiveAppLabel(original: string, override?: AppOverride): string {
  if (!override) return original;
  if (override.customLabel.trim()) return override.customLabel.trim();
  if (override.disguisePreset === DisguisePreset.NOTES) return 'Notes';
  if (override.disguisePreset === DisguisePreset.CALCULATOR) return 'Calculator';
  if (override.disguisePreset === DisguisePreset.CLOCK) return 'Clock';
  return original;
}

export const HomeAndDrawerScreen: React.FC<HomeAndDrawerScreenProps> = ({
  apps,
  preferences,
  accentColor,
  isDark,
  isDrawerMode,
  onOpenDrawer,
  onCloseDrawer,
  onOpenControlCenter,
  onOpenVault,
  onOpenSettings,
  onOpenStudio,
  onTriggerLock,
  onSaveOverride,
  onClearOverride,
  onHidePackage,
  onUpdateDockSlot,
  onUpdateHomeWidgets,
  onLaunchNotice,
}) => {
  const s = getStrings(preferences.language);
  const [query, setQuery] = useState('');
  const [editingApp, setEditingApp] = useState<LauncherAppInfo | null>(null);
  const [dockEditRole, setDockEditRole] = useState<DockSlot['role'] | null>(null);
  const [pageIdx, setPageIdx] = useState(0);
  const [widgetPickerOpen, setWidgetPickerOpen] = useState(false);

  const visibleApps = useMemo(() => {
    const q = query.trim().toLowerCase();
    return apps
      .filter((a) => !preferences.hiddenPackages.includes(a.packageName))
      .filter((a) => {
        if (!q) return true;
        const label = effectiveAppLabel(a.label, preferences.appOverrides[a.packageName]).toLowerCase();
        return label.includes(q) || a.packageName.toLowerCase().includes(q) || a.category.toLowerCase().includes(q);
      });
  }, [apps, preferences.hiddenPackages, preferences.appOverrides, query]);

  const cardSurface = isDark
    ? 'bg-slate-900/55 border-white/15 text-slate-50'
    : 'bg-white/75 border-slate-900/10 text-slate-900';

  const handleLaunch = (app: LauncherAppInfo) => {
    if (app.packageName === 'com.getmoddevice.glassvaultlauncher') {
      onOpenVault();
      return;
    }
    if (app.packageName === 'com.android.settings') {
      onOpenSettings();
      return;
    }
    const label = effectiveAppLabel(app.label, preferences.appOverrides[app.packageName]);
    onLaunchNotice(`${label} · ${app.packageName}`);
  };

  const addWidget = (type: HomeWidgetItem['type']) => {
    const next: HomeWidgetItem = {
      id: `w-${Date.now()}`,
      type,
      title:
        type === 'clock'
          ? 'Clock'
          : type === 'quick_actions'
          ? 'Quick Actions'
          : type === 'vault_summary'
          ? s.openVault
          : 'Note',
      x: 20,
      y: 20,
      w: 320,
      h: 140,
      content: type === 'note' ? 'Offline encrypted notes stay on this device.' : undefined,
    };
    onUpdateHomeWidgets([...preferences.homeWidgets, next]);
    setWidgetPickerOpen(false);
  };

  const removeWidget = (id: string) => {
    onUpdateHomeWidgets(preferences.homeWidgets.filter((w) => w.id !== id));
  };

  const updateWidgetNote = (id: string, content: string) => {
    onUpdateHomeWidgets(
      preferences.homeWidgets.map((w) => (w.id === id ? { ...w, content } : w))
    );
  };

  if (isDrawerMode) {
    const pageSize = 12;
    const totalPages = Math.max(1, Math.ceil(visibleApps.length / pageSize));
    const safePage = Math.min(pageIdx, totalPages - 1);
    const displayed =
      preferences.drawerLayoutMode === DrawerLayoutMode.HORIZONTAL
        ? visibleApps.slice(safePage * pageSize, (safePage + 1) * pageSize)
        : visibleApps;

    return (
      <div className="mx-auto flex w-full max-w-6xl flex-col gap-6 px-4 py-6 sm:px-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="relative flex-1 min-w-[240px]">
            <Search
              size={18}
              className="pointer-events-none absolute left-4 top-1/2 -translate-y-1/2 text-slate-400"
            />
            <input
              type="text"
              value={query}
              onChange={(e) => {
                setQuery(e.target.value);
                setPageIdx(0);
              }}
              placeholder={s.searchAppsHint}
              className={`glass-surface w-full rounded-2xl border py-3 pl-11 pr-10 text-sm outline-none transition-colors focus:border-cyan-400 ${cardSurface}`}
            />
            {query && (
              <button
                onClick={() => setQuery('')}
                className="absolute right-3 top-1/2 -translate-y-1/2 rounded-full p-1 text-slate-400 hover:text-white"
                aria-label="Clear search"
              >
                <X size={16} />
              </button>
            )}
          </div>
          <button
            onClick={onCloseDrawer}
            className={`glass-surface flex items-center gap-2 rounded-2xl border px-4 py-3 text-sm font-medium transition-colors hover:bg-white/10 ${cardSurface}`}
          >
            <X size={16} />
            <span>{s.navHome}</span>
          </button>
        </div>

        <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-300">
          <span>
            {visibleApps.length} {s.navDrawer} · {preferences.hiddenPackages.length} {s.hiddenAppsCount}
          </span>
          <span>Click app to launch · Click sliders icon to customize or hide</span>
        </div>

        {displayed.length === 0 ? (
          <div className={`glass-surface rounded-3xl border p-12 text-center text-sm ${cardSurface}`}>
            {s.noAppsFound}
          </div>
        ) : (
          <div className="grid grid-cols-3 gap-5 sm:grid-cols-4 md:grid-cols-5 lg:grid-cols-6">
            {displayed.map((app) => {
              const override = preferences.appOverrides[app.packageName];
              const label = effectiveAppLabel(app.label, override);
              return (
                <div
                  key={app.packageName}
                  className="group relative flex flex-col items-center gap-2 rounded-2xl p-3 transition-colors hover:bg-white/10"
                >
                  <button
                    onClick={() => handleLaunch(app)}
                    className="flex flex-col items-center gap-2 focus:outline-none focus-visible:ring-2 focus-visible:ring-cyan-400 rounded-2xl"
                  >
                    <GlassAppIcon
                      iconKey={app.iconKey}
                      dominantHue={app.dominantHue}
                      packStyle={preferences.iconPackStyle}
                      override={override}
                      parallaxEnabled={preferences.parallaxTiltEnabled}
                      isDark={isDark}
                      size={64}
                    />
                    <span className="max-w-[96px] truncate text-center text-xs font-medium">
                      {label}
                    </span>
                  </button>
                  <button
                    onClick={() => setEditingApp(app)}
                    title={s.appOverrideTitle}
                    aria-label={`${s.appOverrideTitle} ${label}`}
                    className="absolute right-2 top-2 rounded-full bg-slate-900/75 p-1.5 text-slate-200 opacity-0 transition-opacity hover:text-white group-hover:opacity-100 focus:opacity-100"
                  >
                    <SlidersHorizontal size={12} />
                  </button>
                </div>
              );
            })}
          </div>
        )}

        {preferences.drawerLayoutMode === DrawerLayoutMode.HORIZONTAL && totalPages > 1 && (
          <div className="flex items-center justify-center gap-4 pt-2">
            <button
              onClick={() => setPageIdx((p) => Math.max(0, p - 1))}
              disabled={safePage === 0}
              className={`glass-surface rounded-xl border p-2 disabled:opacity-40 ${cardSurface}`}
              aria-label="Previous page"
            >
              <ChevronLeft size={18} />
            </button>
            <div className="flex items-center gap-2">
              {Array.from({ length: totalPages }).map((_, idx) => (
                <button
                  key={idx}
                  onClick={() => setPageIdx(idx)}
                  aria-label={`Page ${idx + 1}`}
                  className="h-2 rounded-full transition-all"
                  style={{
                    width: idx === safePage ? 22 : 8,
                    backgroundColor: idx === safePage ? accentColor : 'rgba(148,163,184,0.45)',
                  }}
                />
              ))}
            </div>
            <button
              onClick={() => setPageIdx((p) => Math.min(totalPages - 1, p + 1))}
              disabled={safePage === totalPages - 1}
              className={`glass-surface rounded-xl border p-2 disabled:opacity-40 ${cardSurface}`}
              aria-label="Next page"
            >
              <ChevronRight size={18} />
            </button>
          </div>
        )}

        {editingApp && (
          <AppOverrideModal
            app={editingApp}
            existing={preferences.appOverrides[editingApp.packageName]}
            accentColor={accentColor}
            isDark={isDark}
            s={s}
            onClose={() => setEditingApp(null)}
            onSave={(ov) => {
              onSaveOverride(ov);
              setEditingApp(null);
            }}
            onReset={() => {
              onClearOverride(editingApp.packageName);
              setEditingApp(null);
            }}
            onHide={() => {
              onHidePackage(editingApp.packageName);
              setEditingApp(null);
            }}
          />
        )}
      </div>
    );
  }

  // Home Screen Canvas + Pinned Apps + Customizable Dock
  const featuredApps = visibleApps.slice(0, 8);

  return (
    <div className="mx-auto flex w-full max-w-6xl flex-col gap-6 px-4 py-6 sm:px-6">
      {/* Main Canvas Grid: Widgets on Left, Pinned App Grid on Right */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12 items-start">
        {/* Widget Canvas */}
        <section className="lg:col-span-5 flex flex-col gap-4">
          <div className="flex items-center justify-between">
            <h2 className="font-display text-sm font-semibold tracking-tight opacity-85">
              Home Canvas
            </h2>
            <button
              onClick={() => setWidgetPickerOpen((v) => !v)}
              className="flex items-center gap-1.5 rounded-xl px-3 py-1.5 text-xs font-medium text-slate-950 transition-transform active:scale-[0.98]"
              style={{ backgroundColor: accentColor }}
            >
              <Plus size={14} />
              <span>{s.addWidget}</span>
            </button>
          </div>

          {widgetPickerOpen && (
            <div className={`glass-surface rounded-2xl border p-4 grid grid-cols-2 gap-2 ${cardSurface}`}>
              {(['clock', 'quick_actions', 'vault_summary', 'note'] as const).map((t) => (
                <button
                  key={t}
                  onClick={() => addWidget(t)}
                  className="rounded-xl border border-white/15 bg-white/5 px-3 py-2 text-left text-xs font-medium hover:bg-white/15 transition-colors"
                >
                  {t === 'clock'
                    ? 'Clock Widget'
                    : t === 'quick_actions'
                    ? 'Quick Actions'
                    : t === 'vault_summary'
                    ? s.openVault
                    : 'Local Note'}
                </button>
              ))}
            </div>
          )}

          {preferences.homeWidgets.length === 0 ? (
            <div className={`glass-surface rounded-3xl border p-6 text-sm opacity-80 ${cardSurface}`}>
              {s.settingsAccessHint}
            </div>
          ) : (
            <div className="flex flex-col gap-4">
              {preferences.homeWidgets.map((w) => (
                <div key={w.id} className="group relative">
                  <button
                    onClick={() => removeWidget(w.id)}
                    aria-label={s.removeWidget}
                    className="absolute right-3 top-3 z-10 rounded-full bg-slate-950/60 p-1.5 text-slate-300 opacity-0 transition-opacity hover:text-rose-400 group-hover:opacity-100"
                  >
                    <Trash2 size={14} />
                  </button>

                  {w.type === 'clock' && (
                    <ClockWidget
                      style={preferences.clockStyle}
                      language={preferences.language}
                      accentColor={accentColor}
                      isDark={isDark}
                    />
                  )}

                  {w.type === 'quick_actions' && (
                    <div
                      className={`glass-surface rounded-3xl border p-5 ${cardSurface}`}
                      style={{ borderColor: `${accentColor}44` }}
                    >
                      <div className="mb-3 text-xs font-medium opacity-75">Quick Actions</div>
                      <div className="grid grid-cols-3 gap-3">
                        <button
                          onClick={onOpenVault}
                          className="flex flex-col items-center gap-2 rounded-2xl border border-white/10 bg-white/5 p-3 text-xs font-medium hover:bg-white/15 transition-colors"
                        >
                          <Shield size={18} style={{ color: accentColor }} />
                          <span>{s.navVault}</span>
                        </button>
                        <button
                          onClick={onOpenControlCenter}
                          className="flex flex-col items-center gap-2 rounded-2xl border border-white/10 bg-white/5 p-3 text-xs font-medium hover:bg-white/15 transition-colors"
                        >
                          <SlidersHorizontal size={18} style={{ color: accentColor }} />
                          <span>{s.navControl}</span>
                        </button>
                        <button
                          onClick={onTriggerLock}
                          className="flex flex-col items-center gap-2 rounded-2xl border border-white/10 bg-white/5 p-3 text-xs font-medium hover:bg-white/15 transition-colors"
                        >
                          <Lock size={18} style={{ color: accentColor }} />
                          <span>{s.tapToLock}</span>
                        </button>
                      </div>
                    </div>
                  )}

                  {w.type === 'vault_summary' && (
                    <button
                      onClick={onOpenVault}
                      className={`glass-surface flex w-full items-center justify-between rounded-3xl border p-5 text-left transition-colors hover:bg-white/10 ${cardSurface}`}
                      style={{ borderColor: `${accentColor}55` }}
                    >
                      <div>
                        <div className="font-display text-base font-semibold">{s.openVault}</div>
                        <div className="mt-1 text-xs opacity-75 font-mono-nums">
                          {preferences.hiddenPackages.length} {s.hiddenAppsCount} · AES-256-GCM
                        </div>
                      </div>
                      <Shield size={24} style={{ color: accentColor }} />
                    </button>
                  )}

                  {w.type === 'note' && (
                    <div
                      className={`glass-surface rounded-3xl border p-5 ${cardSurface}`}
                      style={{ borderColor: `${accentColor}44` }}
                    >
                      <div className="mb-2 text-xs font-medium opacity-75">Local Note</div>
                      <textarea
                        value={w.content || ''}
                        onChange={(e) => updateWidgetNote(w.id, e.target.value)}
                        rows={3}
                        className="w-full resize-none bg-transparent text-sm outline-none placeholder:opacity-50"
                        placeholder="Write an offline note…"
                      />
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Pinned Workspace Apps */}
        <section className="lg:col-span-7 flex flex-col gap-4">
          <div className="flex items-center justify-between">
            <h2 className="font-display text-sm font-semibold tracking-tight opacity-85">
              Pinned Apps
            </h2>
            <button
              onClick={onOpenDrawer}
              className="text-xs font-medium hover:underline"
              style={{ color: accentColor }}
            >
              {s.navDrawer} ({visibleApps.length})
            </button>
          </div>

          <div
            className={`glass-surface rounded-3xl border p-6 ${cardSurface}`}
            style={{ borderColor: `${accentColor}35` }}
          >
            <div className="grid grid-cols-3 gap-6 sm:grid-cols-4">
              {featuredApps.map((app) => {
                const override = preferences.appOverrides[app.packageName];
                const label = effectiveAppLabel(app.label, override);
                return (
                  <div key={app.packageName} className="group relative flex flex-col items-center gap-2">
                    <button
                      onClick={() => handleLaunch(app)}
                      className="flex flex-col items-center gap-2 rounded-2xl focus:outline-none focus-visible:ring-2 focus-visible:ring-cyan-400"
                    >
                      <GlassAppIcon
                        iconKey={app.iconKey}
                        dominantHue={app.dominantHue}
                        packStyle={preferences.iconPackStyle}
                        override={override}
                        parallaxEnabled={preferences.parallaxTiltEnabled}
                        isDark={isDark}
                        size={64}
                      />
                      <span className="max-w-[88px] truncate text-center text-xs font-medium">
                        {label}
                      </span>
                    </button>
                    <button
                      onClick={() => setEditingApp(app)}
                      aria-label={`Customize ${label}`}
                      className="absolute -right-1 -top-1 rounded-full bg-slate-900/80 p-1 text-slate-200 opacity-0 transition-opacity hover:text-white group-hover:opacity-100"
                    >
                      <SlidersHorizontal size={11} />
                    </button>
                  </div>
                );
              })}
            </div>

            <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-t border-white/10 pt-4">
              <span className="text-xs opacity-70">{s.settingsAccessHint}</span>
              <div className="flex items-center gap-2">
                <button
                  onClick={onOpenStudio}
                  className="rounded-xl border border-white/15 bg-white/5 px-3 py-1.5 text-xs font-medium hover:bg-white/15 transition-colors"
                >
                  {s.navStudio}
                </button>
                <button
                  onClick={onOpenSettings}
                  className="flex items-center gap-1.5 rounded-xl border border-white/15 bg-white/5 px-3 py-1.5 text-xs font-medium hover:bg-white/15 transition-colors"
                >
                  <Settings size={13} />
                  <span>{s.navSettings}</span>
                </button>
              </div>
            </div>
          </div>

          {/* 4-Slot Customizable Glass Dock */}
          <div
            className={`glass-surface rounded-[28px] border px-5 py-4 ${cardSurface}`}
            style={{ borderColor: `${accentColor}45` }}
          >
            <div className="mb-3 flex items-center justify-between text-xs opacity-70">
              <span>Dock</span>
              <span>Click pencil to reassign slot</span>
            </div>
            <div className="grid grid-cols-5 gap-3">
              {preferences.dockSlots.slice(0, 4).map((slot) => {
                const app = apps.find((a) => a.packageName === slot.packageName);
                const override = app ? preferences.appOverrides[app.packageName] : undefined;
                const label = app
                  ? effectiveAppLabel(app.label, override)
                  : slot.role.charAt(0).toUpperCase() + slot.role.slice(1);
                return (
                  <div key={slot.role} className="group relative flex flex-col items-center gap-1.5">
                    <button
                      onClick={() =>
                        app
                          ? handleLaunch(app)
                          : onLaunchNotice(`${label} dock slot`)
                      }
                      className="flex flex-col items-center gap-1.5"
                    >
                      <GlassAppIcon
                        iconKey={app?.iconKey || slot.role}
                        dominantHue={app?.dominantHue ?? 200}
                        packStyle={preferences.iconPackStyle}
                        override={override}
                        parallaxEnabled={preferences.parallaxTiltEnabled}
                        isDark={isDark}
                        size={52}
                      />
                      <span className="max-w-[68px] truncate text-[11px] font-medium">{label}</span>
                    </button>
                    <button
                      onClick={() => setDockEditRole(slot.role)}
                      aria-label={`Change ${slot.role} dock app`}
                      className="absolute -right-0.5 -top-0.5 rounded-full bg-slate-900/80 p-1 text-slate-200 opacity-0 transition-opacity group-hover:opacity-100"
                    >
                      <SlidersHorizontal size={10} />
                    </button>
                  </div>
                );
              })}

              <button
                onClick={onOpenDrawer}
                className="flex flex-col items-center gap-1.5"
              >
                <div
                  className="flex h-[52px] w-[52px] items-center justify-center rounded-[15px] border border-white/25 bg-white/10 text-lg font-bold transition-transform hover:scale-105"
                  style={{ color: accentColor }}
                >
                  ▦
                </div>
                <span className="text-[11px] font-medium">{s.navDrawer}</span>
              </button>
            </div>
          </div>
        </section>
      </div>

      {editingApp && (
        <AppOverrideModal
          app={editingApp}
          existing={preferences.appOverrides[editingApp.packageName]}
          accentColor={accentColor}
          isDark={isDark}
          s={s}
          onClose={() => setEditingApp(null)}
          onSave={(ov) => {
            onSaveOverride(ov);
            setEditingApp(null);
          }}
          onReset={() => {
            onClearOverride(editingApp.packageName);
            setEditingApp(null);
          }}
          onHide={() => {
            onHidePackage(editingApp.packageName);
            setEditingApp(null);
          }}
        />
      )}

      {dockEditRole && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm">
          <div className={`glass-surface w-full max-w-lg rounded-3xl border p-6 ${cardSurface}`}>
            <div className="mb-4 flex items-center justify-between">
              <h3 className="font-display text-lg font-semibold">
                {s.chooseDockApp} {dockEditRole}
              </h3>
              <button onClick={() => setDockEditRole(null)} className="rounded-full p-1 hover:bg-white/10">
                <X size={18} />
              </button>
            </div>
            <div className="grid max-h-72 grid-cols-4 gap-3 overflow-y-auto pr-1">
              {apps.map((app) => (
                <button
                  key={app.packageName}
                  onClick={() => {
                    onUpdateDockSlot(dockEditRole, app.packageName);
                    setDockEditRole(null);
                  }}
                  className="flex flex-col items-center gap-1.5 rounded-2xl p-2 hover:bg-white/10 transition-colors"
                >
                  <GlassAppIcon
                    iconKey={app.iconKey}
                    dominantHue={app.dominantHue}
                    packStyle={IconPackStyle.VIVID_GLASS}
                    parallaxEnabled={false}
                    isDark={isDark}
                    size={44}
                  />
                  <span className="max-w-full truncate text-[11px] font-medium">{app.label}</span>
                </button>
              ))}
            </div>
            <div className="mt-4 flex justify-end gap-2">
              <button
                onClick={() => {
                  onUpdateDockSlot(dockEditRole, null);
                  setDockEditRole(null);
                }}
                className="rounded-xl px-4 py-2 text-xs font-medium hover:bg-white/10"
              >
                {s.resetOverride}
              </button>
              <button
                onClick={() => setDockEditRole(null)}
                className="rounded-xl px-4 py-2 text-xs font-medium text-slate-950"
                style={{ backgroundColor: accentColor }}
              >
                {s.cancel}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

interface AppOverrideModalProps {
  app: LauncherAppInfo;
  existing?: AppOverride;
  accentColor: string;
  isDark: boolean;
  s: ReturnType<typeof getStrings>;
  onClose: () => void;
  onSave: (override: AppOverride) => void;
  onReset: () => void;
  onHide: () => void;
}

const AppOverrideModal: React.FC<AppOverrideModalProps> = ({
  app,
  existing,
  accentColor,
  isDark,
  s,
  onClose,
  onSave,
  onReset,
  onHide,
}) => {
  const [customLabel, setCustomLabel] = useState(existing?.customLabel || '');
  const [customHue, setCustomHue] = useState<number>(existing?.customHue ?? app.dominantHue);
  const [disguise, setDisguise] = useState<DisguisePreset>(existing?.disguisePreset ?? DisguisePreset.NONE);

  const previewOverride: AppOverride = {
    packageName: app.packageName,
    customLabel,
    customHue,
    disguisePreset: disguise,
    overridePack: existing?.overridePack ?? null,
  };

  const modalSurface = isDark
    ? 'bg-slate-900/95 border-white/15 text-slate-50'
    : 'bg-white/95 border-slate-900/15 text-slate-900';

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm">
      <div className={`w-full max-w-md rounded-3xl border p-6 shadow-2xl ${modalSurface}`}>
        <div className="flex items-center justify-between">
          <h3 className="font-display text-lg font-bold">{s.appOverrideTitle}</h3>
          <button onClick={onClose} className="rounded-full p-1 hover:bg-white/10">
            <X size={18} />
          </button>
        </div>

        <div className="mt-4 flex items-center gap-4">
          <GlassAppIcon
            iconKey={app.iconKey}
            dominantHue={app.dominantHue}
            packStyle={IconPackStyle.VIVID_GLASS}
            override={previewOverride}
            parallaxEnabled={true}
            isDark={isDark}
            size={60}
          />
          <div>
            <div className="font-semibold">{effectiveAppLabel(app.label, previewOverride)}</div>
            <div className="text-xs opacity-60">{app.packageName}</div>
          </div>
        </div>

        <div className="mt-5 flex flex-col gap-4">
          <label className="flex flex-col gap-1.5 text-xs font-medium">
            <span>{s.customLabel}</span>
            <input
              type="text"
              value={customLabel}
              onChange={(e) => setCustomLabel(e.target.value)}
              placeholder={app.label}
              className="rounded-xl border border-white/15 bg-white/5 px-3 py-2 text-sm outline-none focus:border-cyan-400"
            />
          </label>

          <div className="flex flex-col gap-1.5">
            <span className="text-xs font-medium">{s.disguisePreset}</span>
            <div className="grid grid-cols-4 gap-1.5 rounded-xl bg-black/20 p-1">
              {[
                { id: DisguisePreset.NONE, label: s.disguiseNone },
                { id: DisguisePreset.NOTES, label: s.disguiseNotes },
                { id: DisguisePreset.CALCULATOR, label: s.disguiseCalc },
                { id: DisguisePreset.CLOCK, label: s.disguiseClock },
              ].map((opt) => (
                <button
                  key={opt.id}
                  onClick={() => setDisguise(opt.id)}
                  className={`rounded-lg px-2 py-1.5 text-xs font-medium transition-colors ${
                    disguise === opt.id ? 'text-slate-950' : 'opacity-75 hover:opacity-100'
                  }`}
                  style={disguise === opt.id ? { backgroundColor: accentColor } : undefined}
                >
                  {opt.label}
                </button>
              ))}
            </div>
          </div>

          <label className="flex flex-col gap-1.5 text-xs font-medium">
            <span className="font-mono-nums">Hue: {Math.round(customHue)}°</span>
            <input
              type="range"
              min={0}
              max={360}
              value={customHue}
              onChange={(e) => setCustomHue(Number(e.target.value))}
              className="w-full accent-cyan-400"
            />
          </label>

          <button
            onClick={onHide}
            className="flex items-center justify-center gap-2 rounded-xl border border-rose-400/40 bg-rose-500/10 py-2.5 text-xs font-semibold text-rose-300 hover:bg-rose-500/20 transition-colors"
          >
            <Shield size={14} />
            <span>{s.hideInVault}</span>
          </button>
        </div>

        <div className="mt-6 flex items-center justify-between gap-2">
          <button
            onClick={onReset}
            className="rounded-xl px-3 py-2 text-xs font-medium opacity-80 hover:bg-white/10"
          >
            {s.resetOverride}
          </button>
          <div className="flex gap-2">
            <button
              onClick={onClose}
              className="rounded-xl px-4 py-2 text-xs font-medium hover:bg-white/10"
            >
              {s.cancel}
            </button>
            <button
              onClick={() => onSave(previewOverride)}
              className="rounded-xl px-4 py-2 text-xs font-semibold text-slate-950"
              style={{ backgroundColor: accentColor }}
            >
              {s.saveOverride}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
