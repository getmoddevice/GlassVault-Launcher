import { AppFilterConfig } from '../types/launcher';

export const DEFAULT_APPFILTER_XML = `<?xml version="1.0" encoding="utf-8"?>
<resources>
    <version>1</version>
    <iconback img1="glass_squircle_back" />
    <iconupon img1="glass_specular_upon" />
    <scale factor="0.86" />
    <item component="ComponentInfo{com.android.dialer/com.android.dialer.MainActivity}" drawable="glass_phone" />
    <item component="ComponentInfo{com.google.android.dialer/com.google.android.dialer.extensions.GoogleDialtactsActivity}" drawable="glass_phone" />
    <item component="ComponentInfo{com.android.mms/com.android.mms.ui.ConversationList}" drawable="glass_messages" />
    <item component="ComponentInfo{com.google.android.apps.messaging/com.google.android.apps.messaging.ui.ConversationListActivity}" drawable="glass_messages" />
    <item component="ComponentInfo{com.android.camera2/com.android.camera.CameraLauncher}" drawable="glass_camera" />
    <item component="ComponentInfo{com.google.android.GoogleCamera/com.android.camera.CameraLauncher}" drawable="glass_camera" />
    <item component="ComponentInfo{com.android.chrome/com.android.apps.chrome.Main}" drawable="glass_browser" />
    <item component="ComponentInfo{com.android.settings/com.android.settings.Settings}" drawable="glass_settings" />
    <item component="ComponentInfo{com.android.calculator2/com.android.calculator2.Calculator}" drawable="glass_calculator" />
    <item component="ComponentInfo{com.google.android.calculator/com.android.calculator2.Calculator}" drawable="glass_calculator" />
    <item component="ComponentInfo{com.android.deskclock/com.android.deskclock.DeskClock}" drawable="glass_clock" />
    <item component="ComponentInfo{com.google.android.deskclock/com.android.deskclock.DeskClock}" drawable="glass_clock" />
    <item component="ComponentInfo{com.android.documentsui/com.android.documentsui.LauncherActivity}" drawable="glass_files" />
    <item component="ComponentInfo{com.getmoddevice.glassvaultlauncher/com.getmoddevice.glassvaultlauncher.MainActivity}" drawable="glass_vault" />
</resources>`;

export function extractPackageFromComponent(component: string): string | null {
  const inner = component.replace(/^ComponentInfo\{/, '').replace(/\}$/, '');
  const slash = inner.indexOf('/');
  return slash > 0 ? inner.slice(0, slash) : null;
}

export function parseAppFilterXml(xmlContent: string): AppFilterConfig {
  const empty: AppFilterConfig = {
    mappings: {},
    iconBacks: [],
    iconUpons: [],
    scaleFactor: 0.86,
  };
  if (!xmlContent.trim()) return empty;

  const parser = new DOMParser();
  const doc = parser.parseFromString(xmlContent, 'application/xml');
  if (doc.querySelector('parsererror')) return empty;

  const mappings: Record<string, string> = {};
  const iconBacks: string[] = [];
  const iconUpons: string[] = [];
  let scaleFactor = 0.86;

  const root = doc.documentElement;
  if (!root) return empty;

  for (const child of Array.from(root.children)) {
    const tag = child.tagName.toLowerCase();
    if (tag === 'item') {
      const component = (child.getAttribute('component') || '').trim();
      const drawable = (child.getAttribute('drawable') || '').trim();
      if (component && drawable) {
        mappings[component] = drawable;
        const pkg = extractPackageFromComponent(component);
        if (pkg && !mappings[pkg]) {
          mappings[pkg] = drawable;
        }
      }
    } else if (tag === 'iconback') {
      for (const attr of Array.from(child.attributes)) {
        if (attr.name.toLowerCase().startsWith('img') && attr.value.trim()) {
          iconBacks.push(attr.value.trim());
        }
      }
    } else if (tag === 'iconupon') {
      for (const attr of Array.from(child.attributes)) {
        if (attr.name.toLowerCase().startsWith('img') && attr.value.trim()) {
          iconUpons.push(attr.value.trim());
        }
      }
    } else if (tag === 'scale') {
      const raw = parseFloat(child.getAttribute('factor') || '');
      if (!Number.isNaN(raw) && raw >= 0.4 && raw <= 1.2) {
        scaleFactor = raw;
      }
    }
  }

  return { mappings, iconBacks, iconUpons, scaleFactor };
}
