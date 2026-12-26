import { IconPackStyle } from '../types/launcher';

export interface GlassIconPalette {
  hue: number;
  baseTop: string;
  baseBottom: string;
  rimGlow: string;
  innerBevel: string;
  shadow: string;
  glyphTint: string;
}

function clamp(v: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, v));
}

function hslToRgba(hue: number, sat: number, lum: number, alpha = 1): string {
  const h = ((hue % 360) + 360) % 360;
  const s = clamp(sat, 0, 1);
  const l = clamp(lum, 0, 1);
  const c = (1 - Math.abs(2 * l - 1)) * s;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = l - c / 2;

  let rf = 0;
  let gf = 0;
  let bf = 0;
  if (h < 60) [rf, gf, bf] = [c, x, 0];
  else if (h < 120) [rf, gf, bf] = [x, c, 0];
  else if (h < 180) [rf, gf, bf] = [0, c, x];
  else if (h < 240) [rf, gf, bf] = [0, x, c];
  else if (h < 300) [rf, gf, bf] = [x, 0, c];
  else [rf, gf, bf] = [c, 0, x];

  const r = Math.round(clamp((rf + m) * 255, 0, 255));
  const g = Math.round(clamp((gf + m) * 255, 0, 255));
  const b = Math.round(clamp((bf + m) * 255, 0, 255));
  return `rgba(${r}, ${g}, ${b}, ${alpha.toFixed(3)})`;
}

export function fallbackHue(seedKey: string): number {
  let hash = 17;
  for (let i = 0; i < seedKey.length; i++) {
    hash = (hash * 31 + seedKey.charCodeAt(i)) | 0;
  }
  return Math.abs(hash % 360);
}

export function computeGlassPalette(
  hue: number,
  style: IconPackStyle,
  isDarkSurface = true
): GlassIconPalette {
  const h = ((hue % 360) + 360) % 360;
  switch (style) {
    case IconPackStyle.VIVID_GLASS:
      return {
        hue: h,
        baseTop: hslToRgba(h, 0.88, 0.62, 0.91),
        baseBottom: hslToRgba((h + 22) % 360, 0.92, 0.36, 0.94),
        rimGlow: hslToRgba(h, 0.95, 0.85, 0.88),
        innerBevel: 'rgba(255, 255, 255, 0.56)',
        shadow: hslToRgba(h, 0.8, 0.18, 0.55),
        glyphTint: '#FFFFFF',
      };
    case IconPackStyle.OBSIDIAN_MONO:
      return {
        hue: h,
        baseTop: isDarkSurface ? 'rgba(30, 41, 59, 0.9)' : 'rgba(51, 65, 85, 0.9)',
        baseBottom: 'rgba(9, 13, 22, 0.95)',
        rimGlow: hslToRgba(h, 0.25, 0.8, 0.55),
        innerBevel: 'rgba(226, 232, 240, 0.37)',
        shadow: 'rgba(0, 0, 0, 0.65)',
        glyphTint: '#F1F5F9',
      };
    case IconPackStyle.NEON_RIM: {
      const rim = hslToRgba(h, 1.0, 0.65, 1);
      return {
        hue: h,
        baseTop: hslToRgba(h, 0.55, 0.16, 0.93),
        baseBottom: hslToRgba((h + 28) % 360, 0.65, 0.1, 0.96),
        rimGlow: rim,
        innerBevel: hslToRgba((h + 18) % 360, 0.95, 0.72, 0.82),
        shadow: hslToRgba(h, 1.0, 0.45, 0.64),
        glyphTint: rim,
      };
    }
    case IconPackStyle.PASTEL_FROST:
      return {
        hue: h,
        baseTop: hslToRgba(h, 0.72, 0.82, 0.86),
        baseBottom: hslToRgba((h + 18) % 360, 0.65, 0.68, 0.88),
        rimGlow: 'rgba(255, 255, 255, 0.92)',
        innerBevel: 'rgba(255, 255, 255, 0.68)',
        shadow: hslToRgba(h, 0.45, 0.3, 0.37),
        glyphTint: '#0F172A',
      };
    case IconPackStyle.ADAPTIVE_ORIGINAL:
      return {
        hue: h,
        baseTop: hslToRgba(h, 0.75, 0.54, 0.96),
        baseBottom: hslToRgba(h, 0.8, 0.42, 0.98),
        rimGlow: 'rgba(255, 255, 255, 0.7)',
        innerBevel: 'rgba(255, 255, 255, 0.43)',
        shadow: 'rgba(0, 0, 0, 0.43)',
        glyphTint: '#FFFFFF',
      };
  }
}
