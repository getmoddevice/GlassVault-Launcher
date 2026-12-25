(() => {
  "use strict";

  const I18N = {
    en: {
      nav_home: "Home",
      nav_drawer: "Apps",
      nav_control: "Control",
      nav_studio: "Studio",
      nav_vault: "Vault",
      nav_settings: "Settings",
      tap_unlock: "Tap to Unlock",
      quick_cc: "Control",
      quick_vault: "Vault",
      quick_lock: "Lock",
      search_hint: "Search apps...",
      hidden_count: (n) => `${n} hidden in Vault`,
      cc_title: "Glass Control Center",
      cc_theme: "Glass Color Theme",
      cc_layout: "Layout Preset",
      studio_title: "Wallpaper, Clocks & Lock Studio",
      icon_pack: "3D Glass Icon Pack",
      home_wall: "Home Wallpaper",
      lock_wall: "Lock Screen Wallpaper",
      clock_style: "Clock Style",
      lock_anim: "Lock Screen Animation",
      preview_lock: "Preview Lock Screen",
      reduced_motion: "Reduced Motion",
      vault_title: "Privacy Vault",
      vault_pin_hint: "Enter PIN (Demo: 2468) or Pattern (0-1-2-4-7)",
      unlock: "Unlock Vault",
      bio_unlock: "Unlock with Biometrics",
      lock_now: "Lock Vault",
      non_root_title: "Honest Non-Root Android Disclosure",
      non_root_body: "Without root or Device Owner privileges, hiding an app removes it only from GlassVault Launcher (Home, Drawer & Search). Android System Settings → Apps continues to show installed packages.",
      about_title: "About GlassVault Launcher",
      dev_en: "GETMODDEVICE — Md Jubair",
      dev_bn: "ডেভেলপড বাই মোহাম্মদ জুবায়ের",
      zero_billing: "100% Offline • AES-256-GCM • Zero Paid APIs"
    },
    bn: {
      nav_home: "হোম",
      nav_drawer: "অ্যাপস",
      nav_control: "কন্ট্রোল",
      nav_studio: "স্টুডিও",
      nav_vault: "ভল্ট",
      nav_settings: "সেটিংস",
      tap_unlock: "আনলক করতে ট্যাপ করুন",
      quick_cc: "কন্ট্রোল",
      quick_vault: "ভল্ট",
      quick_lock: "লক",
      search_hint: "অ্যাপ খুঁজুন...",
      hidden_count: (n) => `ভল্টে ${toBnDigits(String(n))}টি অ্যাপ লুকানো`,
      cc_title: "গ্লাস কন্ট্রোল সেন্টার",
      cc_theme: "গ্লাস কালার থিম",
      cc_layout: "লেআউট প্রিসেট",
      studio_title: "ওয়ালপেপার, ঘড়ি ও লক স্টুডিও",
      icon_pack: "৩ডি গ্লাস আইকন প্যাক",
      home_wall: "হোম ওয়ালপেপার",
      lock_wall: "লক স্ক্রিন ওয়ালপেপার",
      clock_style: "ঘড়ির ধরন",
      lock_anim: "লক স্ক্রিন অ্যানিমেশন",
      preview_lock: "লক স্ক্রিন প্রিভিউ",
      reduced_motion: "কম মোশন (Reduced Motion)",
      vault_title: "প্রাইভেসি ভল্ট",
      vault_pin_hint: "পিন দিন (ডেমো: 2468) বা প্যাটার্ন (0-1-2-4-7)",
      unlock: "ভল্ট আনলক করুন",
      bio_unlock: "বায়োমেট্রিক দিয়ে আনলক",
      lock_now: "ভল্ট লক করুন",
      non_root_title: "নন-রুট অ্যান্ড্রয়েড স্বচ্ছতা নোট",
      non_root_body: "রুট বা ডিভাইস ওনার ছাড়া অ্যাপ লুকালে সেটি কেবল গ্লাসভল্ট লঞ্চার (হোম, ড্রয়ার ও সার্চ) থেকে লুকানো থাকে। সিস্টেম সেটিংস → অ্যাপস-এ ইনস্টল করা অ্যাপ দেখা যাবে।",
      about_title: "গ্লাসভল্ট লঞ্চার সম্পর্কে",
      dev_en: "GETMODDEVICE — Md Jubair",
      dev_bn: "ডেভেলপড বাই মোহাম্মদ জুবায়ের",
      zero_billing: "১০০% অফলাইন • AES-256-GCM • শূন্য পেইড এপিআই"
    }
  };

  const ICON_PACKS = [
    { id: "vivid_glass", label: "Vivid Glass" },
    { id: "obsidian_mono", label: "Obsidian Mono" },
    { id: "neon_rim", label: "Neon Rim" },
    { id: "pastel_frost", label: "Pastel Frost" },
    { id: "adaptive_original", label: "Adaptive Original" }
  ];

  const CC_THEMES = [
    { id: "aurora", label: "Aurora Cyan", hex: "#22d3ee", rgb: "34, 211, 238" },
    { id: "emerald", label: "Emerald Glass", hex: "#10b981", rgb: "16, 185, 129" },
    { id: "sunset", label: "Sunset Coral", hex: "#fb7185", rgb: "251, 113, 133" },
    { id: "violet", label: "Royal Violet", hex: "#a855f7", rgb: "168, 85, 247" },
    { id: "obsidian", label: "Obsidian Clear", hex: "#e2e8f0", rgb: "226, 232, 240" },
    { id: "custom", label: "Custom Accent", hex: "#38bdf8", rgb: "56, 189, 248" }
  ];

  const CC_LAYOUTS = [
    { id: "compact", label: "Compact Grid" },
    { id: "sliders", label: "Sliders First" },
    { id: "capsule", label: "Capsule Dock" }
  ];

  const MESHES = [
    { id: "aurora_mesh", css: "radial-gradient(circle at 20% 25%, #0891b2, transparent 60%), radial-gradient(circle at 80% 75%, #6366f1, #0f172a 70%)" },
    { id: "emerald_nebula", css: "radial-gradient(circle at 25% 20%, #059669, transparent 60%), radial-gradient(circle at 80% 75%, #2dd4bf, #052e16 70%)" },
    { id: "sunset_silk", css: "radial-gradient(circle at 20% 25%, #e11d48, transparent 60%), radial-gradient(circle at 80% 75%, #f59e0b, #2e1065 70%)" },
    { id: "obsidian_prism", css: "radial-gradient(circle at 30% 20%, #475569, transparent 60%), radial-gradient(circle at 75% 80%, #94a3b8, #09090b 70%)" },
    { id: "pastel_dawn", css: "radial-gradient(circle at 22% 24%, #38bdf8, transparent 60%), radial-gradient(circle at 82% 72%, #f472b6, #1e293b 70%)" }
  ];

  const CLOCK_STYLES = [
    { id: "glass_stacked", label: "Glass Stacked" },
    { id: "minimal_pill", label: "Minimal Pill" },
    { id: "analog_chrono", label: "Analog Chrono" },
    { id: "editorial_split", label: "Editorial Split" },
    { id: "digital_matrix", label: "Digital Matrix" }
  ];

  const LOCK_ANIMS = [
    { id: "crt", label: "CRT Off", cls: "anim-crt" },
    { id: "blur", label: "Glass Blur Fade", cls: "anim-blur" },
    { id: "shutter", label: "Shutter Slide", cls: "anim-shutter" },
    { id: "ripple", label: "Ripple Collapse", cls: "anim-ripple" }
  ];

  const APPS = [
    { pkg: "com.android.dialer", name: "Phone", hue: 145, glyph: "M6.6 10.8c1.4 2.8 3.8 5.1 6.6 6.6l2.2-2.2c.3-.3.7-.4 1-.2 1.1.4 2.3.6 3.6.6.6 0 1 .4 1 1V20c0 .6-.4 1-1 1-9.4 0-17-7.6-17-17 0-.6.4-1 1-1h3.5c.6 0 1 .4 1 1 0 1.3.2 2.5.6 3.6.1.3 0 .7-.2 1l-2.3 2.2z" },
    { pkg: "com.android.mms", name: "Messages", hue: 205, glyph: "M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z" },
    { pkg: "com.android.camera2", name: "Camera", hue: 26, glyph: "M12 8.8a3.2 3.2 0 1 0 0 6.4 3.2 3.2 0 0 0 0-6.4zM9 3L7.2 5H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2h-3.2L15 3H9z" },
    { pkg: "com.android.gallery3d", name: "Gallery", hue: 328, glyph: "M21 19V5c0-1.1-.9-2-2-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2zM8.5 13.5l2.5 3.01L14.5 12l4.5 6H5l3.5-4.5z" },
    { pkg: "com.android.chrome", name: "Browser", hue: 218, glyph: "M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2zm0 14a4 4 0 1 1 4-4 4 4 0 0 1-4 4z" },
    { pkg: "com.android.music", name: "Music", hue: 280, glyph: "M12 3v10.55A4 4 0 1 0 14 17V7h4V3h-6z" },
    { pkg: "com.getmoddevice.notes", name: "Notes", hue: 46, glyph: "M14 2H6c-1.1 0-2 .9-2 2v16c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V8l-6-6zm2 14H8v-2h8v2zm0-4H8v-2h8v2z" },
    { pkg: "com.android.calculator2", name: "Calculator", hue: 175, glyph: "M19 3H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm-8 14H7v-2h4v2zm0-4H7v-2h4v2zm6 4h-4v-6h4v6z" },
    { pkg: "com.android.documentsui", name: "Files", hue: 192, glyph: "M10 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z" },
    { pkg: "com.android.maps", name: "Maps", hue: 120, glyph: "M12 2C8.1 2 5 5.1 5 9c0 5.2 7 13 7 13s7-7.8 7-13c0-3.9-3.1-7-7-7zm0 9.5a2.5 2.5 0 1 1 0-5 2.5 2.5 0 0 1 0 5z" },
    { pkg: "com.android.deskclock", name: "Clock", hue: 245, glyph: "M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2zm1 11h-5v-2h3V6h2v7z" },
    { pkg: "com.android.settings", name: "Settings", hue: 210, glyph: "M19.1 12.9c.1-.3.1-.6.1-.9s0-.6-.1-.9l2.1-1.6c.2-.1.2-.4.1-.6l-2-3.5c-.1-.2-.4-.3-.6-.2l-2.5 1c-.5-.4-1.1-.7-1.7-1l-.4-2.6c0-.2-.2-.4-.5-.4h-4c-.3 0-.5.2-.5.4l-.4 2.6c-.6.2-1.2.6-1.7 1l-2.5-1c-.2-.1-.5 0-.6.2l-2 3.5c-.1.2-.1.5.1.6l2.1 1.6c-.1.3-.1.6-.1.9s0 .6.1.9L2.7 14.5c-.2.1-.2.4-.1.6l2 3.5c.1.2.4.3.6.2l2.5-1c.5.4 1.1.7 1.7 1l.4 2.6c0 .2.2.4.5.4h4c.3 0 .5-.2.5-.4l.4-2.6c.6-.2 1.2-.6 1.7-1l2.5 1c.2.1.5 0 .6-.2l2-3.5c.1-.2.1-.5-.1-.6l-2.1-1.6zM12 15.5a3.5 3.5 0 1 1 0-7 3.5 3.5 0 0 1 0 7z" }
  ];

  const DISGUISE_GLYPHS = {
    notes: APPS[6].glyph,
    calculator: APPS[7].glyph,
    clock: APPS[10].glyph
  };

  const state = {
    tab: "home",
    vaultTab: "apps",
    lang: "en",
    themeMode: "dark_glass",
    iconPack: "vivid_glass",
    parallaxTilt: true,
    appFilterCount: 14,
    ccTheme: "aurora",
    customAccentHex: "#38bdf8",
    ccLayout: "compact",
    homeMesh: "aurora_mesh",
    lockMesh: "sunset_silk",
    homeCustomImg: null,
    lockCustomImg: null,
    homeBlur: 10,
    lockBlur: 16,
    clockStyle: "glass_stacked",
    lockAnim: "crt",
    reducedMotion: false,
    searchQuery: "",
    hiddenPackages: new Set(["com.android.music"]),
    overrides: {},
    tiles: {
      wifi: true, bluetooth: false, data: true, flashlight: false,
      dnd: false, rotation: true, battery: false, hotspot: false,
      brightness: 72, volume: 65
    },
    vault: {
      unlocked: false,
      pin: "2468",
      pattern: "0-1-2-4-7",
      authMode: "pin",
      biometricSupported: true,
      failedAttempts: 0,
      cooldownSec: 0,
      recoveryKey: "GVLT-8K4M-9P2Q-W7XN-3Z5R-H6YC",
      contactHint: "",
      flagSecure: true,
      recentsBlur: true,
      flipToLock: true,
      intruderSelfie: false,
      intruderLogs: [],
      mediaItems: [
        { id: "sample-1", name: "private_id_card.jpg", size: 42810, exifStripped: true, color: "#0891b2" }
      ],
      patternDraft: []
    }
  };

  let toastTimer = null;
  function showToast(msg) {
    const el = document.getElementById("toastBanner");
    el.textContent = msg;
    el.classList.remove("hidden");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add("hidden"), 2600);
  }

  function toBnDigits(str) {
    const bn = ["০","১","২","৩","৪","৫","৬","৭","৮","৯"];
    return String(str).replace(/\d/g, (d) => bn[Number(d)]);
  }

  function hexToRgb(hex) {
    const clean = hex.replace("#", "");
    const num = parseInt(clean, 16);
    return `${(num >> 16) & 255}, ${(num >> 8) & 255}, ${num & 255}`;
  }

  function t(key, arg) {
    const val = I18N[state.lang][key];
    return typeof val === "function" ? val(arg) : (val || key);
  }

  function formatClockStrings() {
    const now = new Date();
    const hh = String(now.getHours()).padStart(2, "0");
    const mm = String(now.getMinutes()).padStart(2, "0");
    const dateOpts = { weekday: "short", month: "short", day: "numeric", year: "numeric" };
    const locale = state.lang === "bn" ? "bn-BD" : "en-US";
    const rawTime = `${hh}:${mm}`;
    const rawDate = now.toLocaleDateString(locale, dateOpts);
    return {
      hh: state.lang === "bn" ? toBnDigits(hh) : hh,
      mm: state.lang === "bn" ? toBnDigits(mm) : mm,
      time: state.lang === "bn" ? toBnDigits(rawTime) : rawTime,
      date: state.lang === "bn" ? toBnDigits(rawDate) : rawDate
    };
  }

  function renderClockHtml() {
    const { hh, mm, time, date } = formatClockStrings();
    if (state.clockStyle === "minimal_pill") {
      return `<div class="glass-card accented clock-box clock-pill" id="clockWidget">
        <span class="time">${time}</span>
        <span class="badge-pill">${date}</span>
      </div>`;
    }
    if (state.clockStyle === "analog_chrono") {
      return `<div class="glass-card accented clock-box" id="clockWidget" style="display:flex;align-items:center;gap:14px;">
        <svg width="64" height="64" viewBox="0 0 64 64">
          <circle cx="32" cy="32" r="28" fill="rgba(var(--accent-rgb),0.15)" stroke="var(--accent)" stroke-width="2.5"/>
          <line x1="32" y1="32" x2="32" y2="16" stroke="#fff" stroke-width="3.5" stroke-linecap="round"/>
          <line x1="32" y1="32" x2="46" y2="32" stroke="var(--accent)" stroke-width="2.5" stroke-linecap="round"/>
          <line x1="32" y1="32" x2="22" y2="44" stroke="#fb7185" stroke-width="1.5" stroke-linecap="round"/>
        </svg>
        <div><div style="font-size:28px;font-weight:800">${time}</div><div class="muted">${date}</div></div>
      </div>`;
    }
    if (state.clockStyle === "editorial_split") {
      return `<div class="glass-card accented clock-box clock-editorial" id="clockWidget">
        <div class="time-row"><span class="hh">${hh}</span><span style="color:var(--accent)">:</span><span class="mm">${mm}</span></div>
        <div class="muted">${date}</div>
      </div>`;
    }
    if (state.clockStyle === "digital_matrix") {
      return `<div class="glass-card accented clock-box clock-matrix" id="clockWidget">
        <div class="time">${time}</div>
        <div class="muted" style="font-family:monospace">${date}</div>
      </div>`;
    }
    return `<div class="glass-card accented clock-box clock-stacked" id="clockWidget">
      <div class="hh">${hh}</div>
      <div class="mm">${mm}</div>
      <div class="muted" style="margin-top:4px">${date}</div>
    </div>`;
  }

  function computeIconStyleCss(hue, packId) {
    const h = ((hue % 360) + 360) % 360;
    if (packId === "obsidian_mono") {
      return {
        bg: "linear-gradient(145deg, rgba(30,41,59,0.92), rgba(9,13,22,0.96))",
        border: `1.5px solid hsla(${h}, 30%, 78%, 0.45)`,
        shadow: "0 8px 18px rgba(0,0,0,0.55)",
        glyph: "#f1f5f9"
      };
    }
    if (packId === "neon_rim") {
      return {
        bg: `linear-gradient(145deg, hsla(${h}, 55%, 16%, 0.94), hsla(${(h+28)%360}, 65%, 10%, 0.96))`,
        border: `2px solid hsl(${h}, 100%, 62%)`,
        shadow: `0 6px 20px hsla(${h}, 100%, 50%, 0.48)`,
        glyph: `hsl(${h}, 100%, 72%)`
      };
    }
    if (packId === "pastel_frost") {
      return {
        bg: `linear-gradient(145deg, hsla(${h}, 72%, 82%, 0.88), hsla(${(h+18)%360}, 65%, 68%, 0.9))`,
        border: "1.5px solid rgba(255,255,255,0.85)",
        shadow: `0 8px 18px hsla(${h}, 45%, 30%, 0.32)`,
        glyph: "#0f172a"
      };
    }
    if (packId === "adaptive_original") {
      return {
        bg: `linear-gradient(145deg, hsl(${h}, 76%, 54%), hsl(${h}, 80%, 42%))`,
        border: "1.5px solid rgba(255,255,255,0.55)",
        shadow: "0 6px 14px rgba(0,0,0,0.35)",
        glyph: "#ffffff"
      };
    }
    // vivid_glass
    return {
      bg: `linear-gradient(145deg, hsla(${h}, 88%, 62%, 0.92), hsla(${(h+22)%360}, 92%, 36%, 0.95))`,
      border: `1.5px solid hsla(${h}, 95%, 85%, 0.78)`,
      shadow: `0 10px 22px hsla(${h}, 80%, 24%, 0.55)`,
      glyph: "#ffffff"
    };
  }

  function renderAppGridHtml(appsList) {
    return `<div class="app-grid">
      ${appsList.map((app) => {
        const ov = state.overrides[app.pkg];
        const label = ov?.customLabel || (ov?.disguise && ov.disguise !== "none" ? ov.disguise[0].toUpperCase() + ov.disguise.slice(1) : app.name);
        const hue = ov?.hue ?? app.hue;
        const style = computeIconStyleCss(hue, state.iconPack);
        const glyphPath = ov?.disguise && ov.disguise !== "none" ? DISGUISE_GLYPHS[ov.disguise] : app.glyph;
        return `<div class="app-item" data-pkg="${app.pkg}" title="Click to configure Glass Override / Hide">
          <div class="glass-icon-wrap" style="background:${style.bg};border:${style.border};box-shadow:${style.shadow}">
            <div class="glass-icon-sheen"></div>
            <svg viewBox="0 0 24 24" fill="${style.glyph}"><path d="${glyphPath}"/></svg>
          </div>
          <span class="app-label">${label}</span>
        </div>`;
      }).join("")}
    </div>`;
  }

  function applyGlobalAppearance() {
    const themeObj = CC_THEMES.find((x) => x.id === state.ccTheme) || CC_THEMES[0];
    const hex = state.ccTheme === "custom" ? state.customAccentHex : themeObj.hex;
    const rgb = state.ccTheme === "custom" ? hexToRgb(state.customAccentHex) : themeObj.rgb;
    document.documentElement.style.setProperty("--accent", hex);
    document.documentElement.style.setProperty("--accent-rgb", rgb);
    document.documentElement.style.setProperty("--home-blur", `${state.homeBlur}px`);
    document.documentElement.style.setProperty("--lock-blur", `${state.lockBlur}px`);

    const isLight = state.themeMode === "light";
    document.body.classList.toggle("theme-light", isLight);

    const homeLayer = document.getElementById("homeWallpaperLayer");
    if (state.homeCustomImg) {
      homeLayer.style.backgroundImage = `url(${state.homeCustomImg})`;
    } else {
      const m = MESHES.find((x) => x.id === state.homeMesh) || MESHES[0];
      homeLayer.style.backgroundImage = m.css;
    }

    const lockLayer = document.getElementById("lockWallpaperLayer");
    if (state.lockCustomImg) {
      lockLayer.style.backgroundImage = `url(${state.lockCustomImg})`;
    } else {
      const m = MESHES.find((x) => x.id === state.lockMesh) || MESHES[2];
      lockLayer.style.backgroundImage = m.css;
    }

    const packObj = ICON_PACKS.find((p) => p.id === state.iconPack);
    document.getElementById("statusPackBadge").textContent = packObj ? packObj.label : "Vivid Glass";
    document.getElementById("statusClock").textContent = formatClockStrings().time;

    document.querySelectorAll("[data-i18n]").forEach((el) => {
      el.textContent = t(el.getAttribute("data-i18n"));
    });
    document.querySelectorAll(".nav-btn").forEach((btn) => {
      btn.classList.toggle("active", btn.getAttribute("data-tab") === state.tab);
    });
  }

  function renderHomeOrDrawer(isDrawer) {
    const visible = APPS.filter((a) => !state.hiddenPackages.has(a.pkg)).filter((a) => {
      if (!isDrawer || !state.searchQuery) return true;
      const ov = state.overrides[a.pkg];
      const lbl = (ov?.customLabel || a.name).toLowerCase();
      return lbl.includes(state.searchQuery.toLowerCase()) || a.pkg.includes(state.searchQuery.toLowerCase());
    });

    if (!isDrawer) {
      return `${renderClockHtml()}
        <div class="quick-row">
          <button class="quick-btn" id="quickCcBtn">🎛 ${t("quick_cc")}</button>
          <button class="quick-btn" id="quickVaultBtn">🛡 ${t("quick_vault")}</button>
          <button class="quick-btn" id="quickLockBtn">🔒 ${t("quick_lock")}</button>
        </div>
        <div class="glass-card">
          ${renderAppGridHtml(visible)}
        </div>`;
    }

    return `<input type="text" id="drawerSearchInput" placeholder="${t("search_hint")}" value="${state.searchQuery}" />
      <div class="row-between" style="margin-bottom:10px">
        <span class="sub-label" style="margin:0">${t("hidden_count", state.hiddenPackages.size)}</span>
        <span class="muted">appfilter.xml: ${state.appFilterCount}</span>
      </div>
      <div class="glass-card">${renderAppGridHtml(visible)}</div>`;
  }

  function renderControlCenter() {
    const tileDefs = [
      { id: "wifi", label: state.lang === "bn" ? "ওয়াই-ফাই" : "Wi-Fi", icon: "📶" },
      { id: "bluetooth", label: state.lang === "bn" ? "ব্লুটুথ" : "Bluetooth", icon: "ᛒ" },
      { id: "data", label: state.lang === "bn" ? "মোবাইল ডেটা" : "Mobile Data", icon: "⇅" },
      { id: "flashlight", label: state.lang === "bn" ? "ফ্ল্যাশলাইট" : "Flashlight", icon: "🔦" },
      { id: "dnd", label: state.lang === "bn" ? "বিরক্ত করবেন না" : "Do Not Disturb", icon: "🌙" },
      { id: "rotation", label: state.lang === "bn" ? "অটো-রোটেট" : "Auto-Rotate", icon: "↻" },
      { id: "battery", label: state.lang === "bn" ? "ব্যাটারি সেভার" : "Battery Saver", icon: "🔋" },
      { id: "hotspot", label: state.lang === "bn" ? "হটস্পট" : "Hotspot", icon: "📡" }
    ];
    const capsuleCls = state.ccLayout === "capsule" ? "capsule" : "";
    const tilesHtml = `<div class="cc-grid">
      ${tileDefs.map((tile) => `<button class="cc-tile ${capsuleCls} ${state.tiles[tile.id] ? "active" : ""}" data-tile="${tile.id}">
        <span>${tile.icon}</span><span>${tile.label}</span>
      </button>`).join("")}
    </div>`;

    const slidersHtml = `<div class="glass-card accented">
      <label class="sub-label">☀️ Brightness (${state.tiles.brightness}%)</label>
      <input type="range" id="ccBrightnessSlider" min="5" max="100" value="${state.tiles.brightness}" />
      <label class="sub-label" style="margin-top:8px">🔊 Media Volume (${state.tiles.volume}%)</label>
      <input type="range" id="ccVolumeSlider" min="0" max="100" value="${state.tiles.volume}" />
    </div>`;

    return `<div class="section-title">${t("cc_title")}</div>
      <div class="glass-card accented">
        <span class="sub-label">${t("cc_theme")}</span>
        <div class="chip-row">
          ${CC_THEMES.map((th) => `<button class="chip ${state.ccTheme === th.id ? "active" : ""}" data-cc-theme="${th.id}">${th.label}</button>`).join("")}
        </div>
        ${state.ccTheme === "custom" ? `<div class="row-between" style="margin-bottom:8px">
          <span class="muted">Custom Accent</span>
          <input type="color" id="customAccentInput" value="${state.customAccentHex}" />
        </div>` : ""}
        <span class="sub-label">${t("cc_layout")}</span>
        <div class="chip-row">
          ${CC_LAYOUTS.map((l) => `<button class="chip ${state.ccLayout === l.id ? "active" : ""}" data-cc-layout="${l.id}">${l.label}</button>`).join("")}
        </div>
      </div>
      ${state.ccLayout === "sliders" ? slidersHtml + tilesHtml : tilesHtml + slidersHtml}`;
  }

  function renderStudio() {
    return `<div class="section-title">${t("studio_title")}</div>
      <div class="glass-card accented">
        <span class="sub-label">${t("icon_pack")}</span>
        <div class="chip-row">
          ${ICON_PACKS.map((p) => `<button class="chip ${state.iconPack === p.id ? "active" : ""}" data-pack="${p.id}">${p.label}</button>`).join("")}
        </div>
        <div class="row-between" style="margin-bottom:8px">
          <span class="muted">3D Parallax Tilt</span>
          <button class="chip ${state.parallaxTilt ? "active" : ""}" id="toggleParallaxBtn">${state.parallaxTilt ? "ON" : "OFF"}</button>
        </div>
        <div class="row-between">
          <span class="muted">appfilter.xml mappings: ${state.appFilterCount}</span>
          <button class="btn" id="loadSampleAppFilterBtn">Parse appfilter.xml</button>
        </div>
      </div>

      <div class="glass-card">
        <div class="row-between">
          <span class="sub-label" style="margin:0">${t("home_wall")}</span>
          <label class="btn" style="padding:5px 10px;font-size:11px">Gallery<input type="file" accept="image/*" id="homeWallFile" hidden /></label>
        </div>
        <div class="swatch-row">
          ${MESHES.map((m) => `<div class="swatch ${state.homeMesh === m.id && !state.homeCustomImg ? "active" : ""}" data-home-mesh="${m.id}" style="background:${m.css}"></div>`).join("")}
        </div>
        <span class="muted">Blur: ${state.homeBlur}px</span>
        <input type="range" id="homeBlurSlider" min="0" max="32" value="${state.homeBlur}" />
      </div>

      <div class="glass-card">
        <div class="row-between">
          <span class="sub-label" style="margin:0">${t("lock_wall")}</span>
          <label class="btn" style="padding:5px 10px;font-size:11px">Gallery<input type="file" accept="image/*" id="lockWallFile" hidden /></label>
        </div>
        <div class="swatch-row">
          ${MESHES.map((m) => `<div class="swatch ${state.lockMesh === m.id && !state.lockCustomImg ? "active" : ""}" data-lock-mesh="${m.id}" style="background:${m.css}"></div>`).join("")}
        </div>
        <span class="muted">Blur: ${state.lockBlur}px</span>
        <input type="range" id="lockBlurSlider" min="0" max="32" value="${state.lockBlur}" />
      </div>

      <div class="glass-card accented">
        <span class="sub-label">${t("clock_style")}</span>
        ${renderClockHtml()}
        <div class="chip-row">
          ${CLOCK_STYLES.map((c) => `<button class="chip ${state.clockStyle === c.id ? "active" : ""}" data-clock-style="${c.id}">${c.label}</button>`).join("")}
        </div>
        <span class="sub-label">${t("lock_anim")}</span>
        <div class="chip-row">
          ${LOCK_ANIMS.map((a) => `<button class="chip ${state.lockAnim === a.id ? "active" : ""}" data-lock-anim="${a.id}">${a.label}</button>`).join("")}
        </div>
        <div class="row-between" style="margin-bottom:10px">
          <span class="muted">${t("reduced_motion")}</span>
          <button class="chip ${state.reducedMotion ? "active" : ""}" id="toggleReducedMotionBtn">${state.reducedMotion ? "ON" : "OFF"}</button>
        </div>
        <button class="btn primary full" id="previewLockBtn">🔒 ${t("preview_lock")}</button>
      </div>`;
  }

  function renderVault() {
    if (!state.vault.unlocked) {
      return `<div class="section-title">${t("vault_title")}</div>
        <div class="glass-card accented">
          <div class="muted" style="margin-bottom:10px">${t("vault_pin_hint")}</div>
          ${state.vault.cooldownSec > 0 ? `<div class="warn-box">Cooldown active: ${state.vault.cooldownSec}s remaining</div>` : ""}
          <div class="chip-row">
            <button class="chip ${state.vault.authMode === "pin" ? "active" : ""}" data-auth-mode="pin">PIN</button>
            <button class="chip ${state.vault.authMode === "pattern" ? "active" : ""}" data-auth-mode="pattern">3×3 Pattern</button>
            <button class="chip ${state.vault.authMode === "recovery" ? "active" : ""}" data-auth-mode="recovery">Recovery Key</button>
          </div>
          ${state.vault.authMode === "pin" ? `
            <input type="password" id="vaultPinInput" placeholder="PIN (2468)" maxlength="8" />
            <button class="btn primary full" id="vaultPinSubmitBtn" ${state.vault.cooldownSec > 0 ? "disabled" : ""}>${t("unlock")}</button>
          ` : state.vault.authMode === "pattern" ? `
            <div class="muted">Tap pattern nodes in order (demo: 0-1-2-4-7): <strong>${state.vault.patternDraft.join("-") || "—"}</strong></div>
            <div class="pattern-grid">
              ${[0,1,2,3,4,5,6,7,8].map((n) => `<button class="pattern-dot ${state.vault.patternDraft.includes(n) ? "active" : ""}" data-pnode="${n}">${n}</button>`).join("")}
            </div>
            <div class="row-between">
              <button class="btn" id="clearPatternBtn">Clear</button>
              <button class="btn primary" id="submitPatternBtn">${t("unlock")}</button>
            </div>
          ` : `
            <input type="text" id="vaultRecoveryInput" placeholder="${state.vault.recoveryKey}" />
            <button class="btn primary full" id="vaultRecoverySubmitBtn">Unlock via Recovery Key</button>
          `}
          <div style="margin-top:12px">
            <div class="row-between" style="margin-bottom:8px">
              <span class="muted">Simulate Biometric Hardware</span>
              <button class="chip ${state.vault.biometricSupported ? "active" : ""}" id="toggleBioSupportBtn">${state.vault.biometricSupported ? "Supported" : "Unsupported"}</button>
            </div>
            ${state.vault.biometricSupported ? `<button class="btn full" id="vaultBioBtn">🧬 ${t("bio_unlock")}</button>` : `<div class="muted" id="bioHiddenNote">Biometric button auto-hidden (hardware unsupported)</div>`}
          </div>
        </div>`;
    }

    const tabs = [
      { id: "apps", label: "Hidden Apps" },
      { id: "media", label: "Media Vault" },
      { id: "recovery", label: "Recovery" },
      { id: "hardening", label: "Hardening" }
    ];

    let body = "";
    if (state.vaultTab === "apps") {
      body = `<div class="warn-box"><strong>${t("non_root_title")}</strong><br/>${t("non_root_body")}</div>
        ${APPS.map((a) => {
          const hid = state.hiddenPackages.has(a.pkg);
          return `<div class="glass-card row-between" style="padding:10px 12px;margin-bottom:8px">
            <div><strong>${a.name}</strong><div class="muted">${a.pkg}</div></div>
            <button class="chip ${hid ? "active" : ""}" data-toggle-hide="${a.pkg}">${hid ? "Unhide" : "Hide"}</button>
          </div>`;
        }).join("")}`;
    } else if (state.vaultTab === "media") {
      body = `<div class="glass-card accented">
          <div class="row-between" style="margin-bottom:8px">
            <span class="badge-pill">EXIF Stripped • AES-256-GCM</span>
            <span class="muted">No temp files</span>
          </div>
          <div class="row-between" style="gap:8px">
            <button class="btn primary" id="addSampleMediaBtn" style="flex:1">+ Import & Strip EXIF</button>
            <button class="btn" id="exportVaultArchiveBtn" style="flex:1">Export .vault</button>
          </div>
        </div>
        ${state.vault.mediaItems.map((item) => `<div class="glass-card row-between" style="margin-bottom:8px">
          <div>
            <strong>${item.name}</strong>
            <div class="muted">${(item.size/1024).toFixed(1)} KB • EXIF Stripped</div>
          </div>
          <div style="display:flex;gap:6px">
            <button class="chip active" data-decrypt-media="${item.id}">Decrypt</button>
            <button class="chip" data-delete-media="${item.id}">✕</button>
          </div>
        </div>`).join("")}`;
    } else if (state.vaultTab === "recovery") {
      body = `<div class="glass-card accented">
          <span class="sub-label">Local 24-Char Recovery Key</span>
          <div style="font-family:monospace;font-weight:700;margin-bottom:10px" id="recoveryKeyDisplay">${state.vault.recoveryKey}</div>
          <button class="btn full" id="regenRecoveryBtn">Regenerate Recovery Key</button>
        </div>
        <div class="glass-card">
          <span class="sub-label">Optional Local Email / Phone Hint</span>
          <input type="text" id="contactHintInput" value="${state.vault.contactHint}" placeholder="Local hint only (zero SMS/SMTP)" />
          <div class="muted" style="margin-bottom:8px">${t("zero_billing")}</div>
          <button class="btn primary full" id="saveRecoveryHintBtn">Save Encrypted Local Backup</button>
        </div>`;
    } else {
      body = `<div class="glass-card">
          <div class="row-between" style="margin-bottom:10px"><span>FLAG_SECURE (No Screenshots)</span><button class="chip ${state.vault.flagSecure ? "active" : ""}" data-harden="flagSecure">${state.vault.flagSecure ? "ON" : "OFF"}</button></div>
          <div class="row-between" style="margin-bottom:10px"><span>Recent-Apps Privacy Blur</span><button class="chip ${state.vault.recentsBlur ? "active" : ""}" id="testRecentsBlurBtn">Test Veil</button></div>
          <div class="row-between" style="margin-bottom:10px"><span>Flip-to-Lock (Face Down)</span><button class="chip ${state.vault.flipToLock ? "active" : ""}" id="simFlipLockBtn">Simulate Flip</button></div>
          <div class="row-between"><span>Opt-in Intruder Selfie (3+ Fails)</span><button class="chip ${state.vault.intruderSelfie ? "active" : ""}" data-harden="intruderSelfie">${state.vault.intruderSelfie ? "ON" : "OFF"}</button></div>
        </div>
        <div class="glass-card">
          <span class="sub-label">Intruder Logs (${state.vault.intruderLogs.length})</span>
          ${state.vault.intruderLogs.length === 0 ? `<div class="muted">No failed break-in attempts logged.</div>` : state.vault.intruderLogs.map((l) => `<div class="muted">${l}</div>`).join("")}
        </div>`;
    }

    return `<div class="row-between" style="margin-bottom:10px">
        <div class="section-title" style="margin:0">${t("vault_title")}</div>
        <button class="btn danger" id="vaultLockNowBtn">${t("lock_now")}</button>
      </div>
      <div class="chip-row">
        ${tabs.map((tb) => `<button class="chip ${state.vaultTab === tb.id ? "active" : ""}" data-vault-tab="${tb.id}">${tb.label}</button>`).join("")}
      </div>
      ${body}`;
  }

  function renderSettings() {
    return `<div class="section-title">${t("nav_settings")}</div>
      <div class="glass-card accented">
        <span class="sub-label">Language / ভাষা</span>
        <div class="chip-row">
          <button class="chip ${state.lang === "en" ? "active" : ""}" data-lang="en" id="langEnBtn">English</button>
          <button class="chip ${state.lang === "bn" ? "active" : ""}" data-lang="bn" id="langBnBtn">বাংলা</button>
        </div>
        <span class="sub-label">Appearance Theme</span>
        <div class="chip-row">
          <button class="chip ${state.themeMode === "dark_glass" ? "active" : ""}" data-theme-mode="dark_glass" id="themeDarkBtn">Dark Glass</button>
          <button class="chip ${state.themeMode === "light" ? "active" : ""}" data-theme-mode="light" id="themeLightBtn">Light</button>
          <button class="chip ${state.themeMode === "system" ? "active" : ""}" data-theme-mode="system" id="themeSystemBtn">System</button>
        </div>
      </div>
      <div class="glass-card accented">
        <div class="section-title">${t("about_title")}</div>
        <div style="font-weight:700;color:var(--accent);margin-bottom:4px" id="aboutDevEn">${t("dev_en")}</div>
        <div style="font-weight:600;margin-bottom:8px" id="aboutDevBn">${t("dev_bn")}</div>
        <div class="muted">${t("zero_billing")}</div>
      </div>`;
  }

  function openAppOverrideModal(pkg) {
    const app = APPS.find((a) => a.pkg === pkg);
    if (!app) return;
    const ov = state.overrides[pkg] || { customLabel: "", hue: app.hue, disguise: "none" };
    const panel = document.getElementById("modalPanel");
    panel.innerHTML = `<div class="section-title">Glass Override — ${app.name}</div>
      <label class="sub-label">Custom Label</label>
      <input type="text" id="ovLabelInput" value="${ov.customLabel || ""}" placeholder="${app.name}" />
      <label class="sub-label">Disguise Preset</label>
      <div class="chip-row">
        ${["none","notes","calculator","clock"].map((d) => `<button class="chip ${ov.disguise === d ? "active" : ""}" data-ov-disguise="${d}">${d}</button>`).join("")}
      </div>
      <label class="sub-label">Glass Hue (${ov.hue}°)</label>
      <input type="range" id="ovHueSlider" min="0" max="359" value="${ov.hue}" />
      <div class="row-between" style="margin-top:12px">
        <button class="btn danger" id="ovHideBtn">Hide in Vault</button>
        <div style="display:flex;gap:8px">
          <button class="btn" id="ovCancelBtn">Close</button>
          <button class="btn primary" id="ovSaveBtn">Save</button>
        </div>
      </div>`;
    let selectedDisguise = ov.disguise || "none";
    panel.querySelectorAll("[data-ov-disguise]").forEach((btn) => {
      btn.onclick = () => {
        selectedDisguise = btn.getAttribute("data-ov-disguise");
        panel.querySelectorAll("[data-ov-disguise]").forEach((b) => b.classList.toggle("active", b === btn));
      };
    });
    document.getElementById("ovCancelBtn").onclick = closeModal;
    document.getElementById("ovHideBtn").onclick = () => {
      state.hiddenPackages.add(pkg);
      closeModal();
      render();
      showToast(`${app.name} hidden in Privacy Vault`);
    };
    document.getElementById("ovSaveBtn").onclick = () => {
      state.overrides[pkg] = {
        customLabel: document.getElementById("ovLabelInput").value.trim(),
        hue: Number(document.getElementById("ovHueSlider").value),
        disguise: selectedDisguise
      };
      closeModal();
      render();
      showToast(`Saved Glass override for ${app.name}`);
    };
    document.getElementById("modalBackdrop").classList.remove("hidden");
  }

  function closeModal() {
    document.getElementById("modalBackdrop").classList.add("hidden");
  }

  function openLockPreview() {
    const overlay = document.getElementById("lockOverlay");
    const animObj = LOCK_ANIMS.find((a) => a.id === state.lockAnim) || LOCK_ANIMS[0];
    overlay.className = `overlay-full ${state.reducedMotion ? "anim-reduced" : animObj.cls}`;
    document.getElementById("lockClockContainer").innerHTML = renderClockHtml();
  }

  function handleFailedAttempt() {
    state.vault.failedAttempts += 1;
    if (state.vault.intruderSelfie && state.vault.failedAttempts >= 3) {
      state.vault.intruderLogs.unshift(`Failed attempt #${state.vault.failedAttempts} at ${new Date().toLocaleTimeString()} (Encrypted snapshot)`);
    }
    if (state.vault.failedAttempts >= 5) {
      state.vault.cooldownSec = 30;
    }
    render();
    showToast(`Invalid Vault credentials (${state.vault.failedAttempts}/5)`);
  }

  function wireEvents() {
    document.querySelectorAll(".nav-btn").forEach((btn) => {
      btn.onclick = () => {
        state.tab = btn.getAttribute("data-tab");
        render();
      };
    });

    const quickCc = document.getElementById("quickCcBtn");
    if (quickCc) quickCc.onclick = () => { state.tab = "control"; render(); };
    const quickVault = document.getElementById("quickVaultBtn");
    if (quickVault) quickVault.onclick = () => { state.tab = "vault"; render(); };
    const quickLock = document.getElementById("quickLockBtn");
    if (quickLock) quickLock.onclick = openLockPreview;

    const searchInput = document.getElementById("drawerSearchInput");
    if (searchInput) {
      searchInput.oninput = (e) => {
        state.searchQuery = e.target.value;
        const pos = searchInput.selectionStart;
        render();
        const nextInput = document.getElementById("drawerSearchInput");
        if (nextInput) { nextInput.focus(); nextInput.setSelectionRange(pos, pos); }
      };
    }

    document.querySelectorAll(".app-item").forEach((el) => {
      const iconWrap = el.querySelector(".glass-icon-wrap");
      el.onmousemove = (e) => {
        if (!state.parallaxTilt || !iconWrap) return;
        const r = iconWrap.getBoundingClientRect();
        const rx = ((e.clientY - (r.top + r.height / 2)) / r.height) * -18;
        const ry = ((e.clientX - (r.left + r.width / 2)) / r.width) * 18;
        iconWrap.style.transform = `perspective(500px) rotateX(${rx}deg) rotateY(${ry}deg)`;
      };
      el.onmouseleave = () => { if (iconWrap) iconWrap.style.transform = ""; };
      el.onclick = () => openAppOverrideModal(el.getAttribute("data-pkg"));
    });

    document.querySelectorAll("[data-cc-theme]").forEach((btn) => {
      btn.onclick = () => { state.ccTheme = btn.getAttribute("data-cc-theme"); render(); };
    });
    const customAccent = document.getElementById("customAccentInput");
    if (customAccent) {
      customAccent.oninput = (e) => { state.customAccentHex = e.target.value; applyGlobalAppearance(); };
    }
    document.querySelectorAll("[data-cc-layout]").forEach((btn) => {
      btn.onclick = () => { state.ccLayout = btn.getAttribute("data-cc-layout"); render(); };
    });
    document.querySelectorAll("[data-tile]").forEach((btn) => {
      btn.onclick = () => {
        const id = btn.getAttribute("data-tile");
        state.tiles[id] = !state.tiles[id];
        render();
        showToast(`${id.toUpperCase()} ${state.tiles[id] ? "enabled" : "disabled"} (safe API fallback)`);
      };
    });
    const bright = document.getElementById("ccBrightnessSlider");
    if (bright) bright.oninput = (e) => { state.tiles.brightness = Number(e.target.value); render(); };
    const vol = document.getElementById("ccVolumeSlider");
    if (vol) vol.oninput = (e) => { state.tiles.volume = Number(e.target.value); render(); };

    document.querySelectorAll("[data-pack]").forEach((btn) => {
      btn.onclick = () => { state.iconPack = btn.getAttribute("data-pack"); render(); };
    });
    const toggleParallax = document.getElementById("toggleParallaxBtn");
    if (toggleParallax) toggleParallax.onclick = () => { state.parallaxTilt = !state.parallaxTilt; render(); };
    const parseXmlBtn = document.getElementById("loadSampleAppFilterBtn");
    if (parseXmlBtn) parseXmlBtn.onclick = () => { state.appFilterCount += 6; render(); showToast(`Parsed appfilter.xml (${state.appFilterCount} mappings)`); };

    document.querySelectorAll("[data-home-mesh]").forEach((s) => {
      s.onclick = () => { state.homeMesh = s.getAttribute("data-home-mesh"); state.homeCustomImg = null; render(); };
    });
    document.querySelectorAll("[data-lock-mesh]").forEach((s) => {
      s.onclick = () => { state.lockMesh = s.getAttribute("data-lock-mesh"); state.lockCustomImg = null; render(); };
    });
    const homeBlur = document.getElementById("homeBlurSlider");
    if (homeBlur) homeBlur.oninput = (e) => { state.homeBlur = Number(e.target.value); applyGlobalAppearance(); };
    const lockBlur = document.getElementById("lockBlurSlider");
    if (lockBlur) lockBlur.oninput = (e) => { state.lockBlur = Number(e.target.value); applyGlobalAppearance(); };

    const homeFile = document.getElementById("homeWallFile");
    if (homeFile) homeFile.onchange = (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      const rd = new FileReader();
      rd.onload = () => { state.homeCustomImg = rd.result; render(); };
      rd.readAsDataURL(f);
    };
    const lockFile = document.getElementById("lockWallFile");
    if (lockFile) lockFile.onchange = (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      const rd = new FileReader();
      rd.onload = () => { state.lockCustomImg = rd.result; render(); };
      rd.readAsDataURL(f);
    };

    document.querySelectorAll("[data-clock-style]").forEach((b) => {
      b.onclick = () => { state.clockStyle = b.getAttribute("data-clock-style"); render(); };
    });
    document.querySelectorAll("[data-lock-anim]").forEach((b) => {
      b.onclick = () => { state.lockAnim = b.getAttribute("data-lock-anim"); render(); };
    });
    const redMotion = document.getElementById("toggleReducedMotionBtn");
    if (redMotion) redMotion.onclick = () => { state.reducedMotion = !state.reducedMotion; render(); };
    const prevLock = document.getElementById("previewLockBtn");
    if (prevLock) prevLock.onclick = openLockPreview;

    // Vault events
    document.querySelectorAll("[data-auth-mode]").forEach((b) => {
      b.onclick = () => { state.vault.authMode = b.getAttribute("data-auth-mode"); render(); };
    });
    const pinSubmit = document.getElementById("vaultPinSubmitBtn");
    if (pinSubmit) pinSubmit.onclick = () => {
      const val = document.getElementById("vaultPinInput").value;
      if (val === state.vault.pin) { state.vault.unlocked = true; state.vault.failedAttempts = 0; render(); }
      else handleFailedAttempt();
    };
    document.querySelectorAll("[data-pnode]").forEach((dot) => {
      dot.onclick = () => {
        const n = Number(dot.getAttribute("data-pnode"));
        if (!state.vault.patternDraft.includes(n)) state.vault.patternDraft.push(n);
        render();
      };
    });
    const clrPat = document.getElementById("clearPatternBtn");
    if (clrPat) clrPat.onclick = () => { state.vault.patternDraft = []; render(); };
    const subPat = document.getElementById("submitPatternBtn");
    if (subPat) subPat.onclick = () => {
      const pat = state.vault.patternDraft.join("-");
      state.vault.patternDraft = [];
      if (pat === state.vault.pattern) { state.vault.unlocked = true; state.vault.failedAttempts = 0; render(); }
      else handleFailedAttempt();
    };
    const recSub = document.getElementById("vaultRecoverySubmitBtn");
    if (recSub) recSub.onclick = () => {
      const val = document.getElementById("vaultRecoveryInput").value.trim().toUpperCase();
      if (val === state.vault.recoveryKey) { state.vault.unlocked = true; state.vault.failedAttempts = 0; render(); }
      else handleFailedAttempt();
    };
    const toggleBio = document.getElementById("toggleBioSupportBtn");
    if (toggleBio) toggleBio.onclick = () => { state.vault.biometricSupported = !state.vault.biometricSupported; render(); };
    const bioBtn = document.getElementById("vaultBioBtn");
    if (bioBtn) bioBtn.onclick = () => { state.vault.unlocked = true; state.vault.failedAttempts = 0; render(); showToast("Biometric verified"); };

    const lockNow = document.getElementById("vaultLockNowBtn");
    if (lockNow) lockNow.onclick = () => { state.vault.unlocked = false; render(); };
    document.querySelectorAll("[data-vault-tab]").forEach((b) => {
      b.onclick = () => { state.vaultTab = b.getAttribute("data-vault-tab"); render(); };
    });
    document.querySelectorAll("[data-toggle-hide]").forEach((b) => {
      b.onclick = () => {
        const pkg = b.getAttribute("data-toggle-hide");
        if (state.hiddenPackages.has(pkg)) state.hiddenPackages.delete(pkg);
        else state.hiddenPackages.add(pkg);
        render();
      };
    });
    const addMedia = document.getElementById("addSampleMediaBtn");
    if (addMedia) addMedia.onclick = () => {
      const idx = state.vault.mediaItems.length + 1;
      state.vault.mediaItems.push({ id: `sample-${idx}`, name: `vault_photo_${idx}.jpg`, size: 36400 + idx * 1200, exifStripped: true, color: "#6366f1" });
      render();
      showToast("EXIF stripped & encrypted (AES-256-GCM)");
    };
    const expVault = document.getElementById("exportVaultArchiveBtn");
    if (expVault) expVault.onclick = () => showToast(`Exported ${state.vault.mediaItems.length} items to encrypted .vault archive`);
    document.querySelectorAll("[data-decrypt-media]").forEach((b) => {
      b.onclick = () => {
        const id = b.getAttribute("data-decrypt-media");
        const item = state.vault.mediaItems.find((x) => x.id === id);
        if (!item) return;
        const panel = document.getElementById("modalPanel");
        panel.innerHTML = `<div class="section-title">${item.name}</div>
          <div style="height:160px;border-radius:16px;background:linear-gradient(135deg,${item.color},#0f172a);display:flex;align-items:center;justify-content:center;margin-bottom:10px;border:1px solid var(--accent)">
            <span>Decrypted In-Memory Stream (0 temp files)</span>
          </div>
          <div class="muted" style="margin-bottom:12px">EXIF Stripped: Yes • Size: ${(item.size/1024).toFixed(1)} KB</div>
          <button class="btn primary full" id="closeDecryptModal">Close & Wipe Memory</button>`;
        document.getElementById("closeDecryptModal").onclick = closeModal;
        document.getElementById("modalBackdrop").classList.remove("hidden");
      };
    });
    document.querySelectorAll("[data-delete-media]").forEach((b) => {
      b.onclick = () => {
        const id = b.getAttribute("data-delete-media");
        state.vault.mediaItems = state.vault.mediaItems.filter((x) => x.id !== id);
        render();
      };
    });
    const regenRec = document.getElementById("regenRecoveryBtn");
    if (regenRec) regenRec.onclick = () => {
      const alpha = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
      const groups = Array.from({ length: 6 }, () => Array.from({ length: 4 }, () => alpha[Math.floor(Math.random() * alpha.length)]).join(""));
      state.vault.recoveryKey = groups.join("-");
      render();
      showToast("Generated new 24-char local Recovery Key");
    };
    const saveHint = document.getElementById("saveRecoveryHintBtn");
    if (saveHint) saveHint.onclick = () => {
      state.vault.contactHint = document.getElementById("contactHintInput").value.trim();
      showToast("Saved local encrypted recovery backup (zero billing)");
    };

    document.querySelectorAll("[data-harden]").forEach((b) => {
      b.onclick = () => {
        const k = b.getAttribute("data-harden");
        state.vault[k] = !state.vault[k];
        render();
      };
    });
    const testVeil = document.getElementById("testRecentsBlurBtn");
    if (testVeil) testVeil.onclick = () => document.getElementById("recentsVeil").classList.remove("hidden");
    const flipLock = document.getElementById("simFlipLockBtn");
    if (flipLock) flipLock.onclick = () => {
      state.vault.unlocked = false;
      state.tab = "home";
      render();
      showToast("Flip-to-Lock triggered: Vault locked");
    };

    document.querySelectorAll("[data-lang]").forEach((b) => {
      b.onclick = () => { state.lang = b.getAttribute("data-lang"); render(); };
    });
    document.querySelectorAll("[data-theme-mode]").forEach((b) => {
      b.onclick = () => { state.themeMode = b.getAttribute("data-theme-mode"); render(); };
    });
  }

  function render() {
    const vp = document.getElementById("mainViewport");
    if (state.tab === "home") vp.innerHTML = renderHomeOrDrawer(false);
    else if (state.tab === "drawer") vp.innerHTML = renderHomeOrDrawer(true);
    else if (state.tab === "control") vp.innerHTML = renderControlCenter();
    else if (state.tab === "studio") vp.innerHTML = renderStudio();
    else if (state.tab === "vault") vp.innerHTML = renderVault();
    else vp.innerHTML = renderSettings();

    applyGlobalAppearance();
    wireEvents();
  }

  document.getElementById("dismissLockBtn").onclick = () => {
    document.getElementById("lockOverlay").classList.add("hidden");
  };
  document.getElementById("recentsVeil").onclick = () => {
    document.getElementById("recentsVeil").classList.add("hidden");
  };
  document.getElementById("modalBackdrop").onclick = (e) => {
    if (e.target.id === "modalBackdrop") closeModal();
  };

  setInterval(() => {
    if (state.vault.cooldownSec > 0) {
      state.vault.cooldownSec -= 1;
      if (state.tab === "vault" && !state.vault.unlocked) render();
    }
    const sc = document.getElementById("statusClock");
    if (sc) sc.textContent = formatClockStrings().time;
  }, 1000);

  render();
})();
