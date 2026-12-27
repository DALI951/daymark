(() => {
  const API_BASE = '../api';
  const ACCESS_KEY = 'dm_pwa_access';
  const REFRESH_KEY = 'dm_pwa_refresh';
  const USER_KEY = 'dm_pwa_user';
  const HABITS_KEY = 'dm_pwa_habits';
  const ARCHIVED_KEY = 'dm_pwa_archived_habits';
  const CATS_KEY = 'dm_pwa_categories';
  const LOGS_KEY = 'dm_pwa_logs';
  const PREFS_KEY = 'dm_pwa_prefs';
  const SWATCHES = [
    0xFFFFD600, 0xFFFFC107, 0xFFFFB74D, 0xFFFF8F00, 0xFFFF6D00,
    0xFFFF5722, 0xFFEF6C57, 0xFFFF5252, 0xFFEF5350, 0xFFE53935,
    0xFFC62828, 0xFFFF4060, 0xFFE91E63, 0xFFEC407A, 0xFFF48FB1,
    0xFFAD1457, 0xFFBA68C8, 0xFFAB47BC, 0xFF8E24AA, 0xFF6A1B9A,
    0xFF5E35B1, 0xFF7986CB, 0xFF3949AB, 0xFF3D5AFE, 0xFF448AFF,
    0xFF42A5F5, 0xFF2196F3, 0xFF1E88E5, 0xFF2980B9, 0xFF26C6DA,
    0xFF00ACC1, 0xFF00838F, 0xFF26A69A, 0xFF009688, 0xFF81C784,
    0xFF66BB6A, 0xFF4CAF50, 0xFF388E3C, 0xFF8BC34A, 0xFFFDD835,
    0xFFA1887F, 0xFF795548, 0xFF607D8B, 0xFF9E9E9E, 0xFF616161,
    0xFFE0E0E0
  ];

  function hexStrToArgbInt(hexStr) {
    const clean = String(hexStr || '#ffd600').replace('#', '').slice(0, 6);
    if (clean.length !== 6) return 0xFFFFD600;
    return (0xFF000000 | parseInt(clean, 16)) >>> 0;
  }

  function renderColorPickerHtml(prefix, activeHexInt) {
    const activeCss = hexCss(activeHexInt);
    return `
      <div class="swatch-row" id="${prefix}Swatches">
        ${SWATCHES.map((hex) => `<button type="button" class="swatch ${hex === activeHexInt ? 'active' : ''}" data-hex="${hex}" style="background:${hexCss(hex)}" title="${hexCss(hex)}"></button>`).join('')}
      </div>
      <label class="custom-color-wrap" style="flex-direction:row;margin-top:8px;">
        <input type="color" class="custom-color-input" id="${prefix}CustomColor" value="${activeCss}" />
        <span>Custom color: <span id="${prefix}ColorHex">${activeCss.toUpperCase()}</span></span>
      </label>
    `;
  }

  function wireColorPicker(prefix, onChange) {
    const row = $(`${prefix}Swatches`);
    const inp = $(`${prefix}CustomColor`);
    const lbl = $(`${prefix}ColorHex`);
    if (row) {
      row.addEventListener('click', (e) => {
        const s = e.target.closest('.swatch');
        if (!s) return;
        const hexInt = Number(s.dataset.hex) >>> 0;
        const css = hexCss(hexInt);
        row.querySelectorAll('.swatch').forEach((b) => b.classList.toggle('active', b === s));
        if (inp) inp.value = css;
        if (lbl) lbl.textContent = css.toUpperCase();
        onChange(hexInt);
      });
    }
    if (inp) {
      inp.addEventListener('input', () => {
        const hexInt = hexStrToArgbInt(inp.value);
        if (row) row.querySelectorAll('.swatch').forEach((b) => b.classList.remove('active'));
        if (lbl) lbl.textContent = inp.value.toUpperCase();
        onChange(hexInt);
      });
    }
  }

  // Crisp Material Rounded SVG paths matching Android HabitIcons
  const ICON_PATHS = {
    sun: '<path d="M6.76 4.84l-1.8-1.79-1.41 1.41 1.79 1.79 1.42-1.41zM4 10.5H1v2h3v-2zm9-9.95h-2V3.5h2V.55zm7.45 3.91l-1.41-1.41-1.79 1.79 1.41 1.41 1.79-1.79zm-3.21 13.7l1.79 1.8 1.41-1.41-1.8-1.79-1.4 1.4zM20 10.5v2h3v-2h-3zm-8-5c-3.31 0-6 2.69-6 6s2.69 6 6 6 6-2.69 6-6-2.69-6-6-6zm-1 16.95h2V19.5h-2v2.95zm-7.45-3.91l1.41 1.41 1.79-1.8-1.41-1.41-1.79 1.8z"/>',
    home: '<path d="M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"/>',
    alarm: '<path d="M22 5.72l-4.6-3.86-1.29 1.53 4.6 3.86L22 5.72zM7.88 3.39L6.6 1.86 2 5.71l1.29 1.53 4.59-3.85zM12.5 8H11v6l4.75 2.85.75-1.23-4-2.37V8zM12 4c-4.97 0-9 4.03-9 9s4.02 9 9 9a9 9 0 0 0 0-18zm0 16c-3.87 0-7-3.13-7-7s3.13-7 7-7 7 3.13 7 7-3.13 7-7 7z"/>',
    star: '<path d="M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z"/>',
    dumbbell: '<path d="M20.57 14.86L22 13.43 20.57 12 17 15.57 8.43 7 12 3.43 10.57 2 9.14 3.43 7.71 2 5.57 4.14 4.14 2.71 2.71 4.14l1.43 1.43L2 7.71l1.43 1.43L2 10.57 3.43 12 7 8.43 15.57 17 12 20.57 13.43 22l1.43-1.43L16.29 22l2.14-2.14 1.43 1.43 1.43-1.43-1.43-1.43L22 16.29z"/>',
    run: '<path d="M13.49 5.48c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm-3.6 13.9l1-4.4 2.1 2v6h2v-7.5l-2.1-2 .6-3c1.3 1.5 3.3 2.5 5.5 2.5v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1l-5.2 2.2v4.7h2v-3.4l1.8-.7-1.6 8.1-4.9-1-.4 2 7 1.4z"/>',
    bike: '<path d="M15.5 5.5c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zM5 12c-2.8 0-5 2.2-5 5s2.2 5 5 5 5-2.2 5-5-2.2-5-5-5zm0 8.5c-1.9 0-3.5-1.6-3.5-3.5s1.6-3.5 3.5-3.5 3.5 1.6 3.5 3.5-1.6 3.5-3.5 3.5zm5.8-10l2.4-2.4.8.8c1.3 1.3 3 2.1 5.1 2.1V9c-1.5 0-2.7-.6-3.6-1.5l-1.9-1.9c-.5-.4-1-.6-1.6-.6s-1.1.2-1.4.6L7.8 8.4c-.4.4-.6.9-.6 1.4 0 .6.2 1.1.6 1.4L11 14v5h2v-6.2l-2.2-2.3zM19 12c-2.8 0-5 2.2-5 5s2.2 5 5 5 5-2.2 5-5-2.2-5-5-5zm0 8.5c-1.9 0-3.5-1.6-3.5-3.5s1.6-3.5 3.5-3.5 3.5 1.6 3.5 3.5-1.6 3.5-3.5 3.5z"/>',
    water: '<path d="M12 2c-5.33 4.55-8 8.48-8 11.8 0 4.98 3.8 8.2 8 8.2s8-3.22 8-8.2c0-3.32-2.67-7.25-8-11.8z"/>',
    book: '<path d="M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c0 .25.25.5.5.5.1 0 .15-.05.25-.05C3.1 20.45 5.05 20 6.5 20c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1zm0 13.5c-1.1-.35-2.3-.5-3.5-.5-1.7 0-4.15.65-5.5 1.5V8c1.35-.85 3.8-1.5 5.5-1.5 1.2 0 2.4.15 3.5.5v11.5z"/>',
    meditate: '<path d="M12 4a2 2 0 1 0 0 4 2 2 0 0 0 0-4zm9 12v-2c-2.24 0-4.16-.96-5.6-2.68l-1.34-1.6A1.98 1.98 0 0 0 12.53 9H11.5c-.61 0-1.17.26-1.55.72l-1.34 1.6C7.16 13.04 5.24 14 3 14v2c2.77 0 5.19-1.17 7-3.25V15l-3.88 1.55c-.67.27-1.12.95-1.12 1.66C5 19.2 5.8 20 6.79 20H9v-.5a2.5 2.5 0 0 1 2.5-2.5h3c.28 0 .5.22.5.5s-.22.5-.5.5h-3c-.83 0-1.5.67-1.5 1.5v.5h7.21c.99 0 1.79-.8 1.79-1.79 0-.71-.45-1.39-1.12-1.66L14 15v-2.25c1.81 2.08 4.23 3.25 7 3.25z"/>',
    code: '<path d="M9.4 16.6L4.8 12l4.6-4.6L8 6l-6 6 6 6 1.4-1.4zm5.2 0l4.6-4.6-4.6-4.6L16 6l6 6-6 6-1.4-1.4z"/>',
    sleep: '<path d="M12.34 2.02C6.59 1.82 2 6.42 2 12c0 5.52 4.48 10 10 10 3.71 0 6.93-2.02 8.66-5.02-7.51-.25-12.09-8.43-8.32-14.96z"/>',
    heart: '<path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"/>',
    food: '<path d="M11 9H9V2H7v7H5V2H3v7c0 2.12 1.66 3.84 3.75 3.97V22h2.5v-9.03C11.34 12.84 13 11.12 13 9V2h-2v7zm5-3v8h2.5v8H21V2c-2.76 0-5 2.24-5 4z"/>',
    coffee: '<path d="M20 3H4v10c0 2.21 1.79 4 4 4h6c2.21 0 4-1.79 4-4v-3h2a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2zm0 5h-2V5h2v3zM4 19h16v2H4z"/>',
    music: '<path d="M12 3v10.55c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4V7h4V3h-6z"/>',
    savings: '<path d="M19.83 7.5l-2.27-2.27c.07-.42.18-.81.32-1.15.11-.28-.02-.6-.3-.71-.61-.24-1.28-.37-1.98-.37-1.56 0-2.97.68-3.95 1.76-.88-.48-1.9-.76-2.98-.76C5.53 4 3 6.53 3 9.67c0 1.48.57 2.83 1.5 3.84V19a1 1 0 0 0 1 1h2a1 1 0 0 0 1-1v-1h5v1a1 1 0 0 0 1 1h2a1 1 0 0 0 1-1v-3.28l1.62-.81c.54-.27.88-.82.88-1.42V9c0-.59-.33-1.14-.87-1.41l-.3-.09z"/>',
    study: '<path d="M5 13.18v4L12 21l7-3.82v-4L12 17l-7-3.82zM12 3L1 9l11 6 9-4.91V17h2V9L12 3z"/>',
    timer: '<path d="M15 1H9v2h6V1zm-4 13h2V8h-2v6zm8.03-6.61l1.42-1.42c-.43-.51-.9-.99-1.41-1.41l-1.42 1.42A8.962 8.962 0 0 0 12 4c-4.97 0-9 4.03-9 9s4.02 9 9 9a8.994 8.994 0 0 0 7.03-14.61zM12 20c-3.87 0-7-3.13-7-7s3.13-7 7-7 7 3.13 7 7-3.13 7-7 7z"/>',
    smoke_free: '<path d="M2 6l14.5 14.5 1.41-1.41L3.41 4.59 2 6zm18.5 7H22v3h-1.5v-3zM18 13h1.5v3H18v-3zm.85-8.27c.62-.61 1-1.45 1-2.38h-1.5c0 1.02-.83 1.85-1.85 1.85v1.5c2.24 0 4 1.83 4 4.07V12H22V9.76c0-2.22-1.28-4.14-3.15-5.03zM2 16h11.17l-3-3H2v3z"/>',
    no_phone: '<path d="M16 1H8C6.34 1 5 2.34 5 4v1.17l14 14V4c0-1.66-1.34-3-3-3zM2.81 2.81L1.39 4.22 5 7.83V20c0 1.66 1.34 3 3 3h8c.88 0 1.67-.38 2.22-.98l1.56 1.56 1.41-1.41L2.81 2.81zM14 21h-4v-1h4v1z"/>',
    check: '<path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z"/>',
    trophy: '<path d="M19 5h-2V3H7v2H5c-1.1 0-2 .9-2 2v1c0 2.55 1.92 4.63 4.39 4.94A5.01 5.01 0 0 0 11 15.9V19H7v2h10v-2h-4v-3.1a5.01 5.01 0 0 0 3.61-2.96C19.08 12.63 21 10.55 21 8V7c0-1.1-.9-2-2-2zM5 8V7h2v3.82C5.84 10.4 5 9.3 5 8zm14 0c0 1.3-.84 2.4-2 2.82V7h2v1z"/>',
    work: '<path d="M20 6h-4V4c0-1.11-.89-2-2-2h-4c-1.11 0-2 .89-2 2v2H4c-1.11 0-1.99.89-1.99 2L2 19c0 1.11.89 2 2 2h16c1.11 0 2-.89 2-2V8c0-1.11-.89-2-2-2zm-6 0h-4V4h4v2z"/>',
  };

  const ICON_PICKER_KEYS = [
    'sun', 'home', 'alarm', 'sleep', 'dumbbell', 'run', 'bike', 'water',
    'heart', 'food', 'coffee', 'meditate', 'book', 'study', 'code', 'work',
    'timer', 'savings', 'music', 'trophy', 'smoke_free', 'no_phone', 'star', 'check'
  ];

  const SVG_NOTE_ADD = '<svg viewBox="0 0 24 24" width="21" height="21" fill="currentColor" aria-hidden="true"><path d="M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6zm2 14h-3v3h-2v-3H8v-2h3v-3h2v3h3v2zm-3-7V3.5L18.5 9H13z"/></svg>';
  const SVG_CHECK = '<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="20 6 9 17 4 12"/></svg>';
  const SVG_MEDAL = '<svg viewBox="0 0 26 26" width="24" height="24" aria-hidden="true"><path d="M7.8 16.1L5.7 25 9.9 22.4 12.5 25V16.1z" fill="#e65100"/><path d="M18.2 16.1L20.3 25 16.1 22.4 13.5 25V16.1z" fill="#ff6d00"/><circle cx="13" cy="11.4" r="9.3" fill="#ffb300"/><circle cx="13" cy="11.4" r="6.7" fill="#ffe082"/><circle cx="13" cy="11.4" r="3.6" fill="none" stroke="#f57f17" stroke-width="1.3"/></svg>';

  let authMode = 'login';
  let activeTab = 'habits';
  let habitFilter = 'SCHEDULED'; // 'SCHEDULED' | 'DUE' | 'ALL'
  let selectedEpoch = null;
  let currentUser = null;
  let categories = [];
  let selectedCategoryUuid = null;
  let habits = [];
  let archivedHabits = [];
  let logs = [];
  let friendsCache = [];
  let habitHeatmapYear = {};
  let pendingJoinCode = null;
  let toastTimer = null;
  let prefs = {
    theme: 'dark',
    accentHex: 0xFFFFD600,
    layout: 'GRID', // 'GRID' | 'AGENDA'
    weekStartDay: 1, // 1=Mon, 7=Sun, 6=Sat
    showNoteBtn: true,
  };

  function loadPrefs() {
    try {
      const saved = JSON.parse(localStorage.getItem(PREFS_KEY) || '{}');
      prefs = Object.assign(prefs, saved);
    } catch { /* ignore */ }
    applyPrefs();
  }
  function savePrefs() {
    localStorage.setItem(PREFS_KEY, JSON.stringify(prefs));
    applyPrefs();
  }
  const STUDIO_THEMES = [
    { id: 'obsidian', label: 'Obsidian Gold', sub: 'Luminous OLED dark', bg: '#050507', surf: '#111216' },
    { id: 'light', label: 'Swiss Paper', sub: 'Warm editorial light', bg: '#f6f4ef', surf: '#ffffff' },
    { id: 'midnight', label: 'Midnight Slate', sub: 'Deep sapphire night', bg: '#070b14', surf: '#101726' },
    { id: 'forest', label: 'Forest Sanctuary', sub: 'Calm emerald dark', bg: '#06100c', surf: '#0e1c16' },
    { id: 'amber', label: 'Warm Espresso', sub: 'Cozy amber dark', bg: '#0c0907', surf: '#17120e' },
    { id: 'monochrome', label: 'Monochrome Pro', sub: 'Pure pitch black', bg: '#000000', surf: '#0f0f0f' },
  ];

  function applyPrefs() {
    const validIds = STUDIO_THEMES.map((t) => t.id);
    const th = prefs.theme === 'dark' ? 'obsidian' : (validIds.includes(prefs.theme) ? prefs.theme : 'obsidian');
    document.documentElement.setAttribute('data-theme', th);
    const acc = hexCss(prefs.accentHex || 0xFFFFD600);
    document.documentElement.style.setProperty('--accent', acc);
    document.documentElement.style.setProperty('--on-accent', contrastOnHex(acc));
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    const preset = STUDIO_THEMES.find((t) => t.id === th);
    if (metaTheme && preset) metaTheme.setAttribute('content', preset.bg);
  }

  const $ = (id) => document.getElementById(id);

  function esc(str) {
    return String(str ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  function hexCss(colorHex) {
    const n = Number(colorHex || 0xFFFFD600) >>> 0;
    return '#' + (n & 0xFFFFFF).toString(16).padStart(6, '0');
  }

  function hexToRgba(hex, alpha) {
    const clean = hex.replace('#', '');
    const r = parseInt(clean.slice(0, 2), 16) || 255;
    const g = parseInt(clean.slice(2, 4), 16) || 214;
    const b = parseInt(clean.slice(4, 6), 16) || 0;
    return `rgba(${r},${g},${b},${alpha})`;
  }

  function contrastOnHex(hex) {
    const clean = hex.replace('#', '');
    const r = parseInt(clean.slice(0, 2), 16) / 255;
    const g = parseInt(clean.slice(2, 4), 16) / 255;
    const b = parseInt(clean.slice(4, 6), 16) / 255;
    const lum = 0.2126 * r + 0.7152 * g + 0.0722 * b;
    return lum > 0.45 ? '#111111' : '#ffffff';
  }

  function habitIconSvg(iconKey, size = 22) {
    const k = String(iconKey || 'sun').toLowerCase();
    const alias = k === 'phone' ? 'no_phone' : (k === 'drop' ? 'water' : (k === 'menu_book' || k === 'journal' ? 'book' : (k === 'dark_mode' ? 'sleep' : k)));
    const path = ICON_PATHS[alias] || ICON_PATHS.sun;
    return `<svg viewBox="0 0 24 24" width="${size}" height="${size}" fill="currentColor" aria-hidden="true">${path}</svg>`;
  }

  function todayEpoch() {
    const d = new Date();
    const utc = Date.UTC(d.getFullYear(), d.getMonth(), d.getDate());
    return Math.floor(utc / 86400000);
  }

  function epochToUtcDate(ep) {
    return new Date(ep * 86400000);
  }

  function formatOrdinalDayMonth(ep) {
    const d = epochToUtcDate(ep);
    const day = d.getUTCDate();
    const mod100 = day % 100;
    const suf = (mod100 >= 11 && mod100 <= 13) ? 'th'
      : (day % 10 === 1 ? 'st' : day % 10 === 2 ? 'nd' : day % 10 === 3 ? 'rd' : 'th');
    const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    return `${day}${suf} ${months[d.getUTCMonth()]}`;
  }

  function shortWeekday(ep) {
    const days = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
    return days[epochToUtcDate(ep).getUTCDay()];
  }

  function toast(msg) {
    const el = $('toast');
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add('hidden'), 2800);
  }

  function saveSession(access, refresh, user) {
    if (access) localStorage.setItem(ACCESS_KEY, access);
    if (refresh) localStorage.setItem(REFRESH_KEY, refresh);
    if (user) {
      currentUser = user;
      localStorage.setItem(USER_KEY, JSON.stringify(user));
    }
  }

  function clearSession() {
    localStorage.removeItem(ACCESS_KEY);
    localStorage.removeItem(REFRESH_KEY);
    localStorage.removeItem(USER_KEY);
    currentUser = null;
  }

  async function tryRefresh() {
    const ref = localStorage.getItem(REFRESH_KEY);
    if (!ref) return false;
    try {
      const res = await fetch(`${API_BASE}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken: ref }),
      });
      if (!res.ok) return false;
      const d = await res.json();
      saveSession(d.accessToken, d.refreshToken, null);
      return true;
    } catch {
      return false;
    }
  }

  async function api(path, options = {}, retried = false) {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    const token = localStorage.getItem(ACCESS_KEY);
    if (token) headers.Authorization = `Bearer ${token}`;
    const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
    const data = await res.json().catch(() => ({}));
    if (res.status === 401 && !retried && !path.startsWith('/auth/')) {
      if (await tryRefresh()) return api(path, options, true);
      clearSession();
      showAuth();
      throw new Error('Session expired. Please sign in again.');
    }
    if (!res.ok) {
      throw new Error(data?.error?.message || `Request failed (${res.status})`);
    }
    return data;
  }

  // Register Service Worker + Phone/PC detection + iOS Safari install tip
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js?v=1.7.8', { updateViaCache: 'none' }).then((reg) => reg.update()).catch(() => {});
  }
  const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent);
  const isStandalone = window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;

  function detectDeviceMode() {
    const ua = navigator.userAgent || '';
    const isMobileUa = /android|iphone|ipod|blackberry|iemobile|opera mini|mobile/i.test(ua);
    const isCoarse = window.matchMedia && window.matchMedia('(pointer: coarse)').matches;
    const w = window.innerWidth || 0;
    return (!isMobileUa && !isCoarse && w >= 860) || w >= 1024 ? 'desktop' : 'mobile';
  }

  function isDesktopMode() {
    return document.documentElement.getAttribute('data-device') === 'desktop';
  }

  function applyDeviceMode() {
    const mode = detectDeviceMode();
    document.documentElement.setAttribute('data-device', mode);
    if (mode === 'desktop') {
      $('iosInstallBanner').classList.add('hidden');
    } else if (isIos && !isStandalone && !localStorage.getItem('dm_ios_banner_dismissed')) {
      $('iosInstallBanner').classList.remove('hidden');
    }
  }

  applyDeviceMode();
  loadPrefs();
  window.addEventListener('resize', applyDeviceMode);
  if (window.matchMedia) {
    const coarseMq = window.matchMedia('(pointer: coarse)');
    if (coarseMq.addEventListener) coarseMq.addEventListener('change', applyDeviceMode);
  }
  $('iosBannerDismiss').addEventListener('click', () => {
    $('iosInstallBanner').classList.add('hidden');
    localStorage.setItem('dm_ios_banner_dismissed', '1');
  });

  // Check URL ?join=CODE (from /daymark/c/CODE) or ?friend=CODE
  const urlParams = new URLSearchParams(window.location.search);
  if (urlParams.get('join')) pendingJoinCode = urlParams.get('join').trim().toUpperCase();

  function openModal(htmlStr) {
    $('modalSheet').innerHTML = htmlStr;
    $('modalBackdrop').classList.remove('hidden');
  }
  function closeModal() {
    $('modalBackdrop').classList.add('hidden');
    $('modalSheet').innerHTML = '';
  }
  $('modalBackdrop').addEventListener('click', (e) => {
    if (e.target === $('modalBackdrop')) closeModal();
  });
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && !$('modalBackdrop').classList.contains('hidden')) closeModal();
  });

  function showAuth() {
    $('appShell').classList.add('hidden');
    $('setupView').classList.add('hidden');
    $('authView').classList.remove('hidden');
  }

  function showSetup() {
    $('appShell').classList.add('hidden');
    $('authView').classList.add('hidden');
    $('setupView').classList.remove('hidden');
    $('setupName').value = currentUser?.displayName || '';
    $('setupUsername').value = currentUser?.username || '';
  }

  function updateSidebarUser() {
    const name = currentUser?.displayName || currentUser?.username || 'Account';
    const handle = currentUser?.username ? `@${currentUser.username}` : (currentUser?.email || '');
    if ($('sidebarUserName')) $('sidebarUserName').textContent = name;
    if ($('sidebarUserHandle')) $('sidebarUserHandle').textContent = handle;
    if ($('sidebarAvatar')) $('sidebarAvatar').textContent = (name.trim()[0] || 'D').toUpperCase();
  }

  function updateTopbarHeader() {
    const t = todayEpoch();
    if (selectedEpoch === null) selectedEpoch = t;
    const titles = {
      timeline: 'Timeline',
      friends: 'Friends',
      challenges: 'Challenges',
      roadmap: 'Feedback & Roadmap',
      settings: 'Settings',
    };
    if (activeTab === 'habits') {
      const prefix = selectedEpoch === t ? 'Today' : shortWeekday(selectedEpoch);
      $('topbarTitle').textContent = `${prefix},`;
      $('topbarDateInline').textContent = formatOrdinalDayMonth(selectedEpoch);
    } else {
      $('topbarTitle').textContent = titles[activeTab] || 'DayMark';
      $('topbarDateInline').textContent = '';
    }
    if ($('sidebarDate')) $('sidebarDate').textContent = `Today, ${formatOrdinalDayMonth(t)}`;
    if ($('sidebarAddLabel')) $('sidebarAddLabel').textContent = activeTab === 'challenges' ? 'New Challenge' : 'New Habit';
    if ($('btnBottomAdd')) $('btnBottomAdd').setAttribute('aria-label', activeTab === 'challenges' ? 'Create Challenge' : 'Add Habit');
  }

  function showApp() {
    $('authView').classList.add('hidden');
    $('setupView').classList.add('hidden');
    $('appShell').classList.remove('hidden');
    selectedEpoch = todayEpoch();
    if (!localStorage.getItem('dm_roadmap_banner_dismissed')) {
      $('roadmapBanner').classList.remove('hidden');
    }
    updateTopbarHeader();
    updateSidebarUser();
    loadHabitsFromServer();
    if (pendingJoinCode) {
      const code = pendingJoinCode;
      pendingJoinCode = null;
      joinChallengeCode(code);
    }
  }

  // Roadmap banner actions
  if ($('roadmapBannerOpen')) {
    $('roadmapBannerOpen').addEventListener('click', () => {
      localStorage.setItem('dm_roadmap_banner_dismissed', '1');
      $('roadmapBanner').classList.add('hidden');
      switchTab('roadmap');
    });
  }
  if ($('roadmapBannerDismiss')) {
    $('roadmapBannerDismiss').addEventListener('click', () => {
      localStorage.setItem('dm_roadmap_banner_dismissed', '1');
      $('roadmapBanner').classList.add('hidden');
    });
  }

  // Clicking topbar title on Habits jumps back to Today
  $('topbarTitleBtn').addEventListener('click', () => {
    if (activeTab === 'habits' && selectedEpoch !== todayEpoch()) {
      selectedEpoch = todayEpoch();
      updateTopbarHeader();
      renderHabits();
    }
  });

  // Auth tabs
  document.querySelectorAll('[data-auth-mode]').forEach((btn) => {
    btn.addEventListener('click', () => {
      authMode = btn.dataset.authMode;
      document.querySelectorAll('[data-auth-mode]').forEach((b) => b.classList.toggle('active', b === btn));
      $('authHeading').textContent = authMode === 'login' ? 'Welcome back' : 'Create your account';
      $('authSubmitBtn').textContent = authMode === 'login' ? 'Sign In' : 'Create Account';
      $('authError').classList.add('hidden');
    });
  });

  $('authForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    $('authError').classList.add('hidden');
    const btn = $('authSubmitBtn');
    btn.disabled = true;
    try {
      const path = authMode === 'login' ? '/auth/login' : '/auth/register';
      const d = await api(path, {
        method: 'POST',
        body: JSON.stringify({ email: $('authEmail').value.trim(), password: $('authPassword').value }),
      });
      saveSession(d.accessToken, d.refreshToken, d.user);
      if (d.user?.profileCompleted) showApp();
      else showSetup();
    } catch (err) {
      $('authError').textContent = err.message;
      $('authError').classList.remove('hidden');
    } finally {
      btn.disabled = false;
    }
  });

  $('setupForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    $('setupError').classList.add('hidden');
    try {
      const d = await api('/profile/setup', {
        method: 'POST',
        body: JSON.stringify({
          displayName: $('setupName').value.trim(),
          username: $('setupUsername').value.trim(),
          notificationStyle: $('setupStyle').value,
        }),
      });
      saveSession(null, null, d.user);
      showApp();
    } catch (err) {
      $('setupError').textContent = err.message;
      $('setupError').classList.remove('hidden');
    }
  });

  // Navigation
  function switchTab(tab) {
    activeTab = tab;
    document.querySelectorAll('.bnav-item, .snav-item').forEach((b) => b.classList.toggle('active', b.dataset.tab === tab));
    document.querySelectorAll('.tab-view').forEach((v) => v.classList.toggle('hidden', v.id !== `tab-${tab}`));
    updateTopbarHeader();
    if (tab === 'habits') renderHabits();
    if (tab === 'timeline') renderTimeline();
    if (tab === 'challenges') loadChallenges();
    if (tab === 'friends') loadFriends();
    if (tab === 'roadmap') loadRoadmap();
    if (tab === 'settings') renderSettings();
  }
  document.querySelectorAll('.bnav-item, .snav-item').forEach((b) => b.addEventListener('click', () => switchTab(b.dataset.tab)));
  if ($('btnSidebarAccount')) $('btnSidebarAccount').addEventListener('click', () => $('btnSettings').click());
  $('btnRoadmapTop').addEventListener('click', () => switchTab('roadmap'));
  $('habitScorePill').addEventListener('click', () => switchTab('timeline'));
  $('btnSync').addEventListener('click', () => {
    loadHabitsFromServer(true);
    if (activeTab === 'challenges') loadChallenges();
    if (activeTab === 'friends') loadFriends();
  });

  function handlePrimaryAdd() {
    if (activeTab === 'challenges') openNewChallengeModal();
    else openNewHabitModal();
  }
  if ($('btnBottomAdd')) $('btnBottomAdd').addEventListener('click', handlePrimaryAdd);
  if ($('btnSidebarAdd')) $('btnSidebarAdd').addEventListener('click', handlePrimaryAdd);

  // Filter buttons [Today (N) | Due (M)]
  document.querySelectorAll('[data-hfilter]').forEach((btn) => {
    btn.addEventListener('click', () => {
      habitFilter = btn.dataset.hfilter;
      document.querySelectorAll('[data-hfilter]').forEach((b) => b.classList.toggle('active', b === btn));
      renderHabits();
    });
  });

  // --- HABITS ---
  function persistLocalHabits() {
    localStorage.setItem(CATS_KEY, JSON.stringify(categories));
    localStorage.setItem(HABITS_KEY, JSON.stringify(habits));
    localStorage.setItem(ARCHIVED_KEY, JSON.stringify(archivedHabits));
    localStorage.setItem(LOGS_KEY, JSON.stringify(logs));
  }

  function findCategory(catUuid) {
    if (!catUuid) return null;
    return categories.find((c) => c.clientUuid === catUuid) || null;
  }

  function renderCategoryChips() {
    const row = $('categoryChipsRow');
    if (!row) return;
    if (!categories.length) {
      row.classList.add('hidden');
      row.innerHTML = '';
      selectedCategoryUuid = null;
      return;
    }
    if (selectedCategoryUuid && !categories.some((c) => c.clientUuid === selectedCategoryUuid)) {
      selectedCategoryUuid = null;
    }
    row.classList.remove('hidden');
    row.innerHTML = [
      `<button type="button" class="cat-chip ${!selectedCategoryUuid ? 'active' : ''}" data-pick-cat="">
        <span class="cat-dot" style="background:var(--accent)"></span>All
      </button>`,
      ...categories.map((cat) => {
        const cc = hexCss(cat.colorHex);
        const active = selectedCategoryUuid === cat.clientUuid ? 'active' : '';
        return `<button type="button" class="cat-chip ${active}" data-pick-cat="${esc(cat.clientUuid)}">
          <span class="cat-dot" style="background:${cc}"></span>${esc(cat.name)}
        </button>`;
      }),
    ].join('');
  }

  if ($('categoryChipsRow')) {
    $('categoryChipsRow').addEventListener('click', (e) => {
      const chip = e.target.closest('[data-pick-cat]');
      if (!chip) return;
      selectedCategoryUuid = chip.dataset.pickCat || null;
      renderHabits();
    });
  }

  function describeHabitSchedule(h) {
    const ft = String(h.frequencyType || 'EVERYDAY').toUpperCase();
    if (ft === 'EVERYDAY') return 'Every Day';
    if (ft === 'SPECIFIC_DAYS_OF_WEEK') {
      const names = { 1: 'Mon', 2: 'Tue', 3: 'Wed', 4: 'Thu', 5: 'Fri', 6: 'Sat', 7: 'Sun' };
      const ds = [...parseSelectedDays(h)].sort((a, b) => a - b);
      if (!ds.length) return 'Every Day';
      return ds.map((d) => names[d] || d).join(', ');
    }
    if (ft === 'SPECIFIC_DAYS_OF_MONTH') {
      const ds = [...parseSelectedDays(h)].sort((a, b) => a - b);
      return ds.length ? `Days ${ds.join(', ')} of month` : 'Monthly';
    }
    if (ft === 'SOME_DAYS_PER_PERIOD') {
      const p = String(h.periodUnit || 'WEEK').toUpperCase() === 'MONTH' ? 'month' : 'week';
      return `${Math.max(1, Number(h.targetDaysPerPeriod || 3))}× per ${p}`;
    }
    return 'Every Day';
  }

  async function loadHabitsFromServer(showMsg = false) {
    try {
      categories = JSON.parse(localStorage.getItem(CATS_KEY) || '[]');
      habits = JSON.parse(localStorage.getItem(HABITS_KEY) || '[]');
      archivedHabits = JSON.parse(localStorage.getItem(ARCHIVED_KEY) || '[]');
      logs = JSON.parse(localStorage.getItem(LOGS_KEY) || '[]');
      renderHabits();
    } catch { /* ignore */ }
    try {
      const d = await api('/sync/pull?since=0');
      categories = d.categories || [];
      const allH = d.habits || [];
      habits = allH.filter((h) => !h.isArchived);
      archivedHabits = allH.filter((h) => h.isArchived);
      logs = d.logs || [];
      persistLocalHabits();
      renderHabits();
      if (activeTab === 'timeline') renderTimeline();
      if (activeTab === 'settings') renderSettings();
      if (showMsg) toast('Synced!');
    } catch (err) {
      if (showMsg) toast(err.message);
    }
  }

  // Exact Android HabitStreakEngine scheduling helpers
  function isoDayOfWeek(epochDay) {
    const jsDay = epochToUtcDate(epochDay).getUTCDay(); // 0=Sun..6=Sat
    return jsDay === 0 ? 7 : jsDay; // 1=Mon..7=Sun (matches Java DayOfWeek.value)
  }

  function parseSelectedDays(habit) {
    const raw = String(habit.frequencyDaysCsv || '').trim();
    if (!raw) return new Set();
    return new Set(raw.split(',').map((s) => parseInt(s.trim(), 10)).filter((n) => !Number.isNaN(n)));
  }

  function isScheduledOn(habit, epochDay) {
    const ft = String(habit.frequencyType || 'EVERYDAY').toUpperCase();
    if (ft === 'EVERYDAY' || ft === 'SOME_DAYS_PER_PERIOD') return true;
    const days = parseSelectedDays(habit);
    if (!days.size) return true;
    if (ft === 'SPECIFIC_DAYS_OF_WEEK') return days.has(isoDayOfWeek(epochDay));
    if (ft === 'SPECIFIC_DAYS_OF_MONTH') return days.has(epochToUtcDate(epochDay).getUTCDate());
    return true;
  }

  function periodProgress(habit, epochDay) {
    const target = Math.max(1, Number(habit.targetDaysPerPeriod || 3));
    const unit = String(habit.periodUnit || 'WEEK').toUpperCase();
    let startEp, endEp;
    if (unit === 'MONTH') {
      const d = epochToUtcDate(epochDay);
      const y = d.getUTCFullYear();
      const m = d.getUTCMonth();
      startEp = Math.floor(Date.UTC(y, m, 1) / 86400000);
      endEp = Math.floor(Date.UTC(y, m + 1, 0) / 86400000);
    } else {
      const wStart = Number(prefs.weekStartDay || 1);
      const offset = (isoDayOfWeek(epochDay) - wStart + 7) % 7;
      startEp = epochDay - offset;
      endEp = startEp + 6;
    }
    const done = new Set(
      logs.filter((l) => l.habitClientUuid === habit.clientUuid && l.isCompleted && Number(l.epochDay) >= startEp && Number(l.epochDay) <= endEp)
        .map((l) => Number(l.epochDay))
    ).size;
    return [done, target];
  }

  function isPeriodGoalMet(habit, epochDay) {
    if (String(habit.frequencyType || '').toUpperCase() !== 'SOME_DAYS_PER_PERIOD') return false;
    const [done, target] = periodProgress(habit, epochDay);
    return done >= target;
  }

  function dayLogFor(habitUuid, epochDay) {
    return logs.find((l) => l.habitClientUuid === habitUuid && Number(l.epochDay) === epochDay) || null;
  }

  function isVisibleForDay(habit, epochDay) {
    const log = dayLogFor(habit.clientUuid, epochDay);
    if (log && (log.isCompleted || log.isFrozen)) return true;
    if (!isScheduledOn(habit, epochDay)) return false;
    if (isPeriodGoalMet(habit, epochDay)) return false;
    return true;
  }

  function isDueOn(habit, epochDay) {
    if (!isScheduledOn(habit, epochDay)) return false;
    const log = dayLogFor(habit.clientUuid, epochDay);
    if (log && (log.isCompleted || log.isFrozen)) return false;
    if (isPeriodGoalMet(habit, epochDay)) return false;
    return true;
  }

  function nextScheduledLabel(habit, fromEpoch) {
    for (let off = 1; off <= 45; off++) {
      const cand = fromEpoch + off;
      if (isScheduledOn(habit, cand)) {
        if (off === 1) return 'Next: Tomorrow';
        if (off <= 6) return `Next: ${shortWeekday(cand)}`;
        return `Next: ${formatOrdinalDayMonth(cand)}`;
      }
    }
    return 'Rest day';
  }

  function calcStreak(habitUuid) {
    const done = new Set(logs.filter((l) => l.habitClientUuid === habitUuid && l.isCompleted).map((l) => Number(l.epochDay)));
    const t = todayEpoch();
    let cur = done.has(t) ? t : t - 1;
    let s = 0;
    while (done.has(cur)) { s++; cur--; }
    return s;
  }

  function calcBestStreak(habitUuid) {
    const days = [...new Set(logs.filter((l) => l.habitClientUuid === habitUuid && l.isCompleted).map((l) => Number(l.epochDay)))].sort((a, b) => a - b);
    let best = 0;
    let run = 0;
    let prev = null;
    for (const d of days) {
      run = (prev !== null && d === prev + 1) ? run + 1 : 1;
      if (run > best) best = run;
      prev = d;
    }
    return best;
  }

  function habitCompletionRatio(habit, log) {
    if (!log) return 0;
    if (log.isCompleted || log.isFrozen) return 1;
    const tt = String(habit.trackingType || 'TICK').toUpperCase();
    if (tt === 'CHECKLIST') {
      let items = [];
      let checked = [];
      try { items = JSON.parse(habit.checklistItemsJson || '[]'); } catch { items = []; }
      try { checked = JSON.parse(log.completedChecklistJson || '[]'); } catch { checked = []; }
      if (!items.length) return 0;
      return Math.max(0, Math.min(1, checked.length / items.length));
    }
    if (tt === 'COUNT') {
      const target = Math.max(1, Number(habit.targetCount || 1));
      return Math.max(0, Math.min(1, Number(log.completedCount || 0) / target));
    }
    return 0;
  }

  function calcOverallScore() {
    if (!habits.length) return 0;
    const t = todayEpoch();
    let sum = 0;
    for (const h of habits) {
      const created = Number(h.createdDateEpochDay || (t - 29));
      const windowStart = Math.max(created, t - 29);
      const span = Math.max(1, t - windowStart + 1);
      const ratioByDay = new Map();
      for (const l of logs) {
        if (l.habitClientUuid !== h.clientUuid) continue;
        const ep = Number(l.epochDay);
        if (ep < windowStart || ep > t) continue;
        const r = habitCompletionRatio(h, l);
        if (r > (ratioByDay.get(ep) || 0)) ratioByDay.set(ep, r);
      }
      let hSum = 0;
      for (const r of ratioByDay.values()) hSum += r;
      sum += Math.min(100, (hSum / span) * 100);
    }
    return sum / habits.length;
  }

  function renderDayRibbon() {
    const ribbon = $('dayRibbon');
    if (!ribbon) return;
    const t = todayEpoch();
    if (selectedEpoch === null) selectedEpoch = t;
    const logsByDay = new Map();
    for (const l of logs) {
      const ep = Number(l.epochDay);
      if (!logsByDay.has(ep)) logsByDay.set(ep, new Map());
      logsByDay.get(ep).set(l.habitClientUuid, l);
    }

    const r = 19.5;
    const circ = 2 * Math.PI * r;
    let html = '';
    for (let i = 29; i >= 0; i--) {
      const ep = t - i;
      const d = epochToUtcDate(ep);
      const sched = habits.filter((h) => isVisibleForDay(h, ep));
      const dayMap = logsByDay.get(ep);
      let doneSum = 0;
      if (dayMap) {
        for (const h of sched) {
          doneSum += habitCompletionRatio(h, dayMap.get(h.clientUuid));
        }
      }
      const ratio = sched.length ? Math.min(1, doneSum / sched.length) : 0;
      const dashOffset = circ * (1 - ratio);
      const sel = ep === selectedEpoch ? 'selected' : '';
      html += `
        <button type="button" class="day-ring-item ${sel}" data-pick-day="${ep}">
          <span class="day-ring-wk">${shortWeekday(ep)}</span>
          <span class="day-ring-circle">
            <svg viewBox="0 0 44 44" width="44" height="44" aria-hidden="true">
              <circle cx="22" cy="22" r="${r}" fill="none" stroke="#282828" stroke-width="3.6"/>
              ${ratio > 0 ? `<circle cx="22" cy="22" r="${r}" fill="none" stroke="var(--accent)" stroke-width="3.6" stroke-linecap="round" stroke-dasharray="${circ.toFixed(2)}" stroke-dashoffset="${dashOffset.toFixed(2)}"/>` : ''}
            </svg>
            <span class="day-ring-num">${d.getUTCDate()}</span>
          </span>
        </button>`;
    }
    ribbon.innerHTML = html;
    if (!ribbon.dataset.scrolledOnce) {
      ribbon.scrollLeft = ribbon.scrollWidth;
      ribbon.dataset.scrolledOnce = '1';
    }
  }

  $('dayRibbon').addEventListener('click', (e) => {
    const btn = e.target.closest('[data-pick-day]');
    if (!btn) return;
    selectedEpoch = Number(btn.dataset.pickDay);
    updateTopbarHeader();
    renderHabits();
  });

  function buildHeatmapHtml(habitUuid, colorCss) {
    const habitObj = habits.find((h) => h.clientUuid === habitUuid) || archivedHabits.find((h) => h.clientUuid === habitUuid);
    const habitLogsAll = logs.filter((l) => l.habitClientUuid === habitUuid);
    const logByEp = new Map(habitLogsAll.map((l) => [Number(l.epochDay), l]));
    const habitLogs = habitLogsAll.filter((l) => l.isCompleted || l.isFrozen || (habitObj && habitCompletionRatio(habitObj, l) > 0));
    const t = todayEpoch();
    const currentYear = new Date().getFullYear();
    const year = habitHeatmapYear[habitUuid] || currentYear;
    const minLogYear = habitLogs.reduce((mn, l) => Math.min(mn, epochToUtcDate(Number(l.epochDay)).getUTCFullYear()), currentYear);
    const earliestYear = Math.min(currentYear - 1, minLogYear) - 3;
    const canPrev = year > earliestYear;
    const canNext = year < currentYear;

    const jan1 = new Date(Date.UTC(year, 0, 1));
    const dec31 = new Date(Date.UTC(year, 11, 31));
    const startUtc = new Date(jan1.getTime() - jan1.getUTCDay() * 86400000);
    const endUtc = new Date(dec31.getTime() + (6 - dec31.getUTCDay()) * 86400000);
    const weeks = Math.round((endUtc - startUtc) / (7 * 86400000)) + 1;
    const startEpoch = Math.floor(startUtc.getTime() / 86400000);

    // Follow the latest submission in this year (or today if current year has no logs yet)
    let lastSubEp = null;
    for (const l of habitLogs) {
      const ep = Number(l.epochDay);
      if (epochToUtcDate(ep).getUTCFullYear() === year) {
        if (lastSubEp === null || ep > lastSubEp) lastSubEp = ep;
      }
    }
    let focusCol = 0;
    if (lastSubEp !== null) {
      focusCol = Math.max(0, Math.floor((lastSubEp - startEpoch) / 7));
    } else if (year === currentYear) {
      focusCol = Math.max(0, Math.floor((t - startEpoch) / 7));
    }

    const monthNames = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];
    let monthsHtml = '';
    for (let m = 0; m < 12; m++) {
      const first = Date.UTC(year, m, 1);
      const col = Math.floor((Math.floor(first / 86400000) - startEpoch) / 7);
      monthsHtml += `<span style="left:${col * 12.5}px">${monthNames[m]}</span>`;
    }

    let cellsHtml = '';
    for (let col = 0; col < weeks; col++) {
      for (let row = 0; row < 7; row++) {
        const ep = startEpoch + col * 7 + row;
        const d = new Date(ep * 86400000);
        if (d.getUTCFullYear() !== year) {
          cellsHtml += `<span class="hm-cell" style="background:transparent"></span>`;
          continue;
        }
        const dayL = logByEp.get(ep);
        const ratio = habitObj && dayL ? habitCompletionRatio(habitObj, dayL) : 0;
        const isDone = ratio >= 1;
        const isFuture = ep > t;
        const bg = isDone
          ? colorCss
          : (ratio > 0 ? hexToRgba(colorCss, 0.22 + 0.62 * ratio) : (isFuture ? 'rgba(255,255,255,0.04)' : 'rgba(255,255,255,0.11)'));
        const ring = ep === t && !isDone ? `outline:1px solid ${colorCss};` : '';
        cellsHtml += `<span class="hm-cell" style="background:${bg};${ring}"></span>`;
      }
    }
    return `<div class="hm-wrap">
      <div class="hm-year-bar">
        <div class="hm-year-pill">
          <button type="button" class="hm-year-btn" data-hm-prev="${esc(habitUuid)}" ${canPrev ? '' : 'disabled'} aria-label="Previous year">‹</button>
          <span class="hm-year-label ${year !== currentYear ? 'past' : ''}">${year}</span>
          <button type="button" class="hm-year-btn" data-hm-next="${esc(habitUuid)}" ${canNext ? '' : 'disabled'} aria-label="Next year">›</button>
        </div>
      </div>
      <div class="hm-scroll" data-focus-col="${focusCol}">
        <div class="hm-months" style="width:${weeks * 12.5}px">${monthsHtml}</div>
        <div class="hm-grid" style="width:${weeks * 12.5}px">${cellsHtml}</div>
      </div>
    </div>`;
  }

  function scrollHeatmapsToFocus() {
    document.querySelectorAll('.hm-scroll[data-focus-col]').forEach((el) => {
      const col = Number(el.dataset.focusCol || 0);
      const step = 12.5;
      const maxScroll = Math.max(0, el.scrollWidth - el.clientWidth);
      const desired = Math.max(0, (col - 2) * step);
      el.scrollLeft = Math.min(maxScroll, desired);
    });
  }

  function renderHabits() {
    const t = todayEpoch();
    if (selectedEpoch === null) selectedEpoch = t;
    const dayEp = selectedEpoch;

    renderDayRibbon();
    renderCategoryChips();

    const catFiltered = selectedCategoryUuid
      ? habits.filter((h) => h.categoryClientUuid === selectedCategoryUuid)
      : habits;

    const scheduledForDay = catFiltered.filter((h) => isVisibleForDay(h, dayEp));
    const dueList = catFiltered.filter((h) => isDueOn(h, dayEp));
    const hasOffDayHabits = scheduledForDay.length < catFiltered.length;
    if (!hasOffDayHabits && habitFilter === 'ALL') {
      habitFilter = 'SCHEDULED';
      document.querySelectorAll('[data-hfilter]').forEach((b) => b.classList.toggle('active', b.dataset.hfilter === 'SCHEDULED'));
    }

    const score = calcOverallScore();
    const dayLabel = dayEp === t ? 'Today' : shortWeekday(dayEp);
    $('fsegToday').textContent = `${dayLabel} (${scheduledForDay.length})`;
    $('fsegDue').textContent = `Due (${dueList.length})`;
    if ($('fsegAll')) {
      $('fsegAll').textContent = `All (${catFiltered.length})`;
      $('fsegAll').classList.toggle('hidden', !hasOffDayHabits);
    }
    $('habitScoreVal').textContent = score <= 0 ? '0%' : `${score.toFixed(1)}%`;

    // Sidebar progress summary (for PC — uses today's scheduled habits & fractional checklist progress)
    const todaySched = habits.filter((h) => isVisibleForDay(h, t));
    let todayDoneSum = 0;
    for (const h of todaySched) {
      todayDoneSum += habitCompletionRatio(h, dayLogFor(h.clientUuid, t));
    }
    const todayPct = todaySched.length ? Math.round((todayDoneSum / todaySched.length) * 100) : 0;
    const todayDoneDisplay = Number.isInteger(todayDoneSum) ? todayDoneSum : todayDoneSum.toFixed(1);
    if ($('sidebarProgressText')) $('sidebarProgressText').textContent = `${todayDoneDisplay} / ${todaySched.length} (${todayPct}%)`;
    if ($('sidebarProgressFill')) $('sidebarProgressFill').style.width = `${todayPct}%`;

    // Perfect day pill
    if (scheduledForDay.length > 0 && dueList.length === 0) {
      $('perfectDayText').textContent = dayEp === t
        ? `✨ Perfect Day · All ${scheduledForDay.length} habits done!`
        : `✨ Perfect Day · ${scheduledForDay.length}/${scheduledForDay.length} completed`;
      $('perfectDayPill').classList.remove('hidden');
    } else {
      $('perfectDayPill').classList.add('hidden');
    }

    if (!habits.length) {
      $('habitsList').innerHTML = `<div class="card empty-span" style="text-align:center;padding:32px 20px;">
        <div style="font-size:32px;margin-bottom:8px;">✨</div>
        <strong>No habits yet</strong>
        <p class="muted small" style="margin:6px 0 14px;">Tap the <strong>+</strong> button to start tracking your year.</p>
        <button type="button" class="btn btn-primary btn-sm" id="btnEmptyAddHabit">+ Add Habit</button>
      </div>`;
      if ($('btnEmptyAddHabit')) $('btnEmptyAddHabit').onclick = openNewHabitModal;
      return;
    }

    const visible = habitFilter === 'DUE'
      ? dueList
      : (habitFilter === 'ALL' ? catFiltered : scheduledForDay);

    if (!visible.length) {
      const isDueEmpty = habitFilter === 'DUE';
      const emptyTitle = selectedCategoryUuid && !catFiltered.length
        ? 'No habits in this category'
        : (isDueEmpty ? 'All caught up!' : `Nothing scheduled for ${dayLabel}`);
      const emptySub = selectedCategoryUuid && !catFiltered.length
        ? 'Assign a habit to this category or pick All.'
        : (isDueEmpty
          ? `You've completed every scheduled habit for ${dayLabel}.`
          : `You have ${catFiltered.length} habit${catFiltered.length === 1 ? '' : 's'} scheduled on other days.`);
      const actionLabel = selectedCategoryUuid && !catFiltered.length
        ? 'Show All Categories'
        : (isDueEmpty ? 'Show Completed' : `View All Habits (${catFiltered.length})`);
      $('habitsList').innerHTML = `<div class="card empty-span" style="text-align:center;padding:30px 20px;">
        <strong>${esc(emptyTitle)}</strong>
        <p class="muted small" style="margin:6px 0 12px;">${esc(emptySub)}</p>
        <button type="button" class="btn btn-ghost btn-sm" id="btnShowAlt">${esc(actionLabel)}</button>
      </div>`;
      if ($('btnShowAlt')) {
        $('btnShowAlt').onclick = () => {
          if (selectedCategoryUuid && !catFiltered.length) {
            selectedCategoryUuid = null;
          } else {
            habitFilter = isDueEmpty ? 'SCHEDULED' : 'ALL';
            document.querySelectorAll('[data-hfilter]').forEach((b) => b.classList.toggle('active', b.dataset.hfilter === habitFilter));
          }
          renderHabits();
        };
      }
      return;
    }

    $('habitsList').innerHTML = visible.map((h) => {
      const c = hexCss(h.colorHex);
      const dayLog = dayLogFor(h.clientUuid, dayEp);
      const done = !!(dayLog && dayLog.isCompleted);
      const frozen = !!(dayLog && dayLog.isFrozen && !done);
      const scheduled = isScheduledOn(h, dayEp);
      const streak = calcStreak(h.clientUuid);
      const word = streak === 1 ? 'day' : 'days';
      const isQuit = String(h.type || 'BUILD').toUpperCase() === 'QUIT';
      const note = localStorage.getItem(`dm_note_${h.clientUuid}_${dayEp}`) || '';
      let subText = '';
      if (frozen) {
        subText = `Frozen · Streak: ${streak}d protected`;
      } else if (!scheduled && !done) {
        subText = `Rest · ${nextScheduledLabel(h, dayEp)}`;
      } else if (String(h.trackingType || '').toUpperCase() === 'CHECKLIST') {
        let items = [];
        let checked = [];
        try { items = JSON.parse(h.checklistItemsJson || '[]'); } catch { items = []; }
        try { checked = JSON.parse(dayLog?.completedChecklistJson || '[]'); } catch { checked = []; }
        const pctCl = items.length ? Math.round((checked.length / items.length) * 100) : 0;
        subText = `${checked.length}/${items.length} (${pctCl}%) · Streak: ${streak}d`;
      } else if (String(h.trackingType || '').toUpperCase() === 'COUNT') {
        const curC = Number(dayLog?.completedCount || 0);
        const tgtC = Math.max(1, Number(h.targetCount || 1));
        const unit = h.countUnit ? ` ${h.countUnit}` : '';
        subText = `${curC}/${tgtC}${unit} · Streak: ${streak}d`;
      } else if (String(h.frequencyType || '').toUpperCase() === 'SOME_DAYS_PER_PERIOD') {
        const [pDone, pTarget] = periodProgress(h, dayEp);
        const pName = String(h.periodUnit || 'WEEK').toUpperCase() === 'MONTH' ? 'this month' : 'this week';
        subText = pDone >= pTarget ? `${pDone}/${pTarget} ${pName} ✓` : `${pDone}/${pTarget} ${pName} · Streak: ${streak}d`;
      } else {
        subText = `${isQuit ? 'Clean' : 'Streak'}: ${streak} ${word}`;
      }
      if (note) subText += ' · Note saved';

      const ratio = habitCompletionRatio(h, dayLog);
      const isPartial = !done && !frozen && ratio > 0 && ratio < 1;
      const checkBg = done ? c : hexToRgba(c, 0.16);
      const checkColor = done ? contrastOnHex(c) : '#ffffff';
      const noteBg = hexToRgba(c, 0.14);
      const ringR = 19;
      const ringCirc = 2 * Math.PI * ringR;
      const ringOffset = ringCirc * (1 - ratio);
      const progressRingSvg = isPartial
        ? `<svg class="check-ring-svg" viewBox="0 0 42 42" aria-hidden="true">
            <circle cx="21" cy="21" r="${ringR}" fill="none" stroke="${hexToRgba(c, 0.25)}" stroke-width="3.2"/>
            <circle cx="21" cy="21" r="${ringR}" fill="none" stroke="${c}" stroke-width="3.2" stroke-linecap="round" stroke-dasharray="${ringCirc.toFixed(2)}" stroke-dashoffset="${ringOffset.toFixed(2)}"/>
          </svg>`
        : '';

      const cat = findCategory(h.categoryClientUuid);
      const catTag = cat
        ? `<span class="habit-cat-tag"><span class="cat-dot" style="background:${hexCss(cat.colorHex)};width:6px;height:6px;"></span>${esc(cat.name)}</span>`
        : '';

      return `<div class="card habit-card-click" data-open-habit="${esc(h.clientUuid)}">
        <div class="habit-head">
          <div class="habit-dot" style="color:${c};">${habitIconSvg(h.iconKey, 22)}</div>
          <div class="habit-info">
            <div class="habit-title">${esc(h.title)}</div>
            <div class="habit-meta">${esc(subText)}${catTag}</div>
          </div>
          ${prefs.showNoteBtn ? `<button class="habit-note-btn" style="background:${noteBg};" data-note-uuid="${esc(h.clientUuid)}" data-note-title="${esc(h.title)}" title="Private local note" aria-label="Add Note">${SVG_NOTE_ADD}</button>` : ''}
          <button class="check-btn ${done ? 'done' : ''}" style="background:${checkBg};color:${checkColor};" data-toggle-habit="${esc(h.clientUuid)}" aria-label="${done ? 'Completed' : (isPartial ? `${Math.round(ratio * 100)}% completed` : 'Mark Done')}">${progressRingSvg}${SVG_CHECK}</button>
        </div>
        ${prefs.layout === 'AGENDA' ? '' : buildHeatmapHtml(h.clientUuid, c)}
      </div>`;
    }).join('');
    requestAnimationFrame(scrollHeatmapsToFocus);
  }

  $('habitsList').addEventListener('click', async (e) => {
    const prevYr = e.target.closest('[data-hm-prev]');
    if (prevYr && !prevYr.disabled) {
      const uuid = prevYr.dataset.hmPrev;
      const cur = habitHeatmapYear[uuid] || new Date().getFullYear();
      habitHeatmapYear[uuid] = cur - 1;
      renderHabits();
      return;
    }
    const nextYr = e.target.closest('[data-hm-next]');
    if (nextYr && !nextYr.disabled) {
      const uuid = nextYr.dataset.hmNext;
      const cur = habitHeatmapYear[uuid] || new Date().getFullYear();
      habitHeatmapYear[uuid] = Math.min(new Date().getFullYear(), cur + 1);
      renderHabits();
      return;
    }
    const tBtn = e.target.closest('[data-toggle-habit]');
    if (tBtn) {
      const uuid = tBtn.dataset.toggleHabit;
      const habit = habits.find((x) => x.clientUuid === uuid);
      const dayEp = selectedEpoch ?? todayEpoch();
      const trackType = String(habit?.trackingType || 'TICK').toUpperCase();

      if (habit && (trackType === 'CHECKLIST' || trackType === 'COUNT')) {
        openHabitDetailModal(habit, dayEp);
        return;
      }

      const idx = logs.findIndex((l) => l.habitClientUuid === uuid && Number(l.epochDay) === dayEp);
      const nowDone = !(idx >= 0 && logs[idx].isCompleted);
      const updated = {
        habitClientUuid: uuid,
        epochDay: dayEp,
        completedCount: nowDone ? 1 : 0,
        isCompleted: nowDone,
        completedChecklistJson: '[]',
        isFrozen: false,
        timerSecondsSpent: 0,
        updatedAtMillis: Date.now(),
      };
      if (idx >= 0) logs[idx] = updated; else logs.push(updated);
      persistLocalHabits();
      renderHabits();
      try {
        await api('/sync/push', { method: 'POST', body: JSON.stringify({ habits: [], logs: [updated], deletedHabitUuids: [] }) });
      } catch (err) {
        toast(err.message);
      }
      return;
    }

    const nBtn = e.target.closest('[data-note-uuid]');
    if (nBtn) {
      openLocalNoteModal(nBtn.dataset.noteUuid, nBtn.dataset.noteTitle, selectedEpoch ?? todayEpoch());
      return;
    }

    const card = e.target.closest('[data-open-habit]');
    if (card) {
      const h = habits.find((x) => x.clientUuid === card.dataset.openHabit);
      if (h) openHabitDetailModal(h, selectedEpoch ?? todayEpoch());
    }
  });

  function openLocalNoteModal(uuid, title, dayEp, onAfterSave) {
    const key = `dm_note_${uuid}_${dayEp}`;
    const existing = localStorage.getItem(key) || '';
    openModal(`
      <h3 style="margin:0 0 4px;">Private Note · ${esc(title)}</h3>
      <p class="muted small" style="margin:0 0 10px;">Stored 100% locally on your device — never uploaded to any server.</p>
      <textarea id="localNoteInput" rows="4" style="width:100%;" placeholder="Write your daily note...">${esc(existing)}</textarea>
      <div class="row-gap" style="margin-top:12px;">
        <button class="btn btn-ghost" style="flex:1" id="mCancel">Cancel</button>
        <button class="btn btn-primary" style="flex:1;margin:0;" id="mSaveNote">Save Locally</button>
      </div>
    `);
    $('mCancel').onclick = () => (onAfterSave ? onAfterSave() : closeModal());
    $('mSaveNote').onclick = () => {
      localStorage.setItem(key, $('localNoteInput').value.trim());
      toast('Note saved on this device');
      renderHabits();
      if (onAfterSave) onAfterSave();
      else closeModal();
    };
  }

  // --- HABIT DETAIL VIEW (Inline Checklist, Count, Tick, Stats, Edit & Archive) ---
  function openHabitDetailModal(habit, dayEp) {
    const fresh = habits.find((x) => x.clientUuid === habit.clientUuid) || habit;
    const c = hexCss(fresh.colorHex);
    const onC = contrastOnHex(c);
    const trackType = String(fresh.trackingType || 'TICK').toUpperCase();
    const cat = findCategory(fresh.categoryClientUuid);
    const curStreak = calcStreak(fresh.clientUuid);
    const bestStreak = calcBestStreak(fresh.clientUuid);
    const totalDone = logs.filter((l) => l.habitClientUuid === fresh.clientUuid && l.isCompleted).length;
    const dayLog = dayLogFor(fresh.clientUuid, dayEp);
    const isToday = dayEp === todayEpoch();
    const dayText = isToday ? 'Today' : `${shortWeekday(dayEp)}, ${formatOrdinalDayMonth(dayEp)}`;

    let checklistItems = [];
    try { checklistItems = JSON.parse(fresh.checklistItemsJson || '[]'); } catch { checklistItems = []; }
    if (!Array.isArray(checklistItems)) checklistItems = [];

    let checkedArr = [];
    try { checkedArr = JSON.parse(dayLog?.completedChecklistJson || '[]'); } catch { checkedArr = []; }
    const checked = new Set(checkedArr.map(Number));

    let countVal = Number(dayLog?.completedCount || 0);
    const targetCount = Math.max(1, Number(fresh.targetCount || 1));
    const unit = fresh.countUnit ? ` ${fresh.countUnit}` : '';

    async function pushLog(updated) {
      const idx = logs.findIndex((l) => l.habitClientUuid === fresh.clientUuid && Number(l.epochDay) === dayEp);
      if (idx >= 0) logs[idx] = updated; else logs.push(updated);
      persistLocalHabits();
      renderHabits();
      try {
        await api('/sync/push', { method: 'POST', body: JSON.stringify({ habits: [], logs: [updated], deletedHabitUuids: [] }) });
      } catch (err) { toast(err.message); }
    }

    function renderDetail() {
      const latestLog = dayLogFor(fresh.clientUuid, dayEp);
      const isDone = !!(latestLog && latestLog.isCompleted);
      const doneItems = checked.size;
      const pct = checklistItems.length ? Math.round((doneItems / checklistItems.length) * 100) : 0;

      let trackingSection = '';
      if (trackType === 'CHECKLIST' && checklistItems.length) {
        trackingSection = `
          <div style="margin:6px 0 14px;">
            <div class="hd-progress-head">
              <span>${esc(dayText)} Checklist</span>
              <span style="color:${c};">${doneItems} / ${checklistItems.length} (${pct}%)</span>
            </div>
            <div class="hd-progress-bar">
              <div class="hd-progress-fill" style="width:${pct}%;background:${c};"></div>
            </div>
            <div class="hd-checklist">
              ${checklistItems.map((txt, idx) => {
                const isChecked = checked.has(idx);
                return `<div class="hd-check-row ${isChecked ? 'done' : ''}" data-hd-chk="${idx}">
                  <span class="hd-check-box" style="${isChecked ? `background:${c};border-color:${c};color:${onC};` : ''}">${isChecked ? '✓' : ''}</span>
                  <span class="hd-check-label">${esc(txt)}</span>
                </div>`;
              }).join('')}
            </div>
            <button type="button" class="btn btn-ghost btn-sm full" id="hdToggleAllChk" style="margin-top:10px;">
              ${doneItems === checklistItems.length ? 'Uncheck All Steps' : 'Check All Steps'}
            </button>
          </div>
        `;
      } else if (trackType === 'COUNT') {
        trackingSection = `
          <div style="margin:6px 0 14px;text-align:center;background:var(--surface-2);border-radius:14px;padding:14px;">
            <div class="muted small" style="margin-bottom:4px;">${esc(dayText)} Progress</div>
            <div style="font-size:32px;font-weight:800;color:${c};">${countVal} / ${targetCount}${esc(unit)}</div>
            <div class="row-gap" style="margin-top:12px;">
              <button type="button" class="btn btn-ghost" style="flex:1;font-size:20px;" id="hdCountMinus">−</button>
              <button type="button" class="btn" style="flex:1;font-size:20px;background:${c};color:${onC};" id="hdCountPlus">+</button>
            </div>
          </div>
        `;
      } else if (trackType === 'TIMER') {
        const mins = Math.max(1, Number(fresh.timerTargetMinutes || 15));
        trackingSection = `
          <div style="margin:6px 0 14px;">
            <button type="button" class="btn full" id="hdQuickToggle" style="background:${isDone ? 'var(--surface-2)' : c};color:${isDone ? 'var(--text)' : onC};border:1px solid ${isDone ? 'var(--border)' : 'transparent'};">
              ${isDone ? `✓ Completed (${mins}m) · Tap to Undo` : `Complete ${mins}m Focus Session`}
            </button>
          </div>
        `;
      } else {
        trackingSection = `
          <div style="margin:6px 0 14px;">
            <button type="button" class="btn full" id="hdQuickToggle" style="background:${isDone ? 'var(--surface-2)' : c};color:${isDone ? 'var(--text)' : onC};border:1px solid ${isDone ? 'var(--border)' : 'transparent'};">
              ${isDone ? `✓ Completed ${esc(dayText)} · Tap to Undo` : `Mark as Done for ${esc(dayText)}`}
            </button>
          </div>
        `;
      }

      openModal(`
        <div class="hd-hero">
          <div class="hd-icon-circle" style="background:${hexToRgba(c, 0.16)};color:${c};">${habitIconSvg(fresh.iconKey, 26)}</div>
          <div style="flex:1;min-width:0;">
            <h3 class="hd-title">${esc(fresh.title)}</h3>
            <div class="hd-meta-row">
              <span class="pill">${esc(describeHabitSchedule(fresh))}</span>
              ${cat ? `<span class="pill" style="color:${hexCss(cat.colorHex)};background:${hexToRgba(hexCss(cat.colorHex), 0.14)};"><span class="cat-dot" style="display:inline-block;width:6px;height:6px;background:${hexCss(cat.colorHex)};margin-right:4px;vertical-align:middle;"></span>${esc(cat.name)}</span>` : ''}
            </div>
          </div>
          <button type="button" class="icon-btn-sm" id="hdClose">✕</button>
        </div>

        ${fresh.description ? `<p class="muted small" style="margin:10px 0 2px;">${esc(fresh.description)}</p>` : ''}
        ${fresh.cueTrigger ? `<div class="muted small" style="margin:4px 0 0;"><strong>Cue:</strong> ${esc(fresh.cueTrigger)}</div>` : ''}

        <div class="hd-stats-row">
          <div class="hd-stat"><strong style="color:${c};">${curStreak}d</strong><small>Current Streak</small></div>
          <div class="hd-stat"><strong>${bestStreak}d</strong><small>Best Streak</small></div>
          <div class="hd-stat"><strong>${totalDone}</strong><small>Total Done</small></div>
        </div>

        ${trackingSection}

        <div class="row-gap" style="margin-top:8px;">
          <button type="button" class="btn btn-ghost btn-sm" style="flex:1;" id="hdNote">📝 Note</button>
          <button type="button" class="btn btn-ghost btn-sm" style="flex:1;" id="hdEdit">✎ Edit Habit</button>
          <button type="button" class="btn btn-danger btn-sm" id="hdArchive">Archive</button>
        </div>
      `);

      $('hdClose').onclick = closeModal;
      $('hdNote').onclick = () => openLocalNoteModal(fresh.clientUuid, fresh.title, dayEp, () => renderDetail());
      $('hdEdit').onclick = () => openNewHabitModal(fresh);
      $('hdArchive').onclick = async () => {
        if (!confirm(`Archive "${fresh.title}"? You can restore it anytime from Settings → Archived Habits.`)) return;
        const archived = Object.assign({}, fresh, { isArchived: true, updatedAtMillis: Date.now() });
        habits = habits.filter((h) => h.clientUuid !== fresh.clientUuid);
        archivedHabits.unshift(archived);
        persistLocalHabits();
        closeModal();
        renderHabits();
        try {
          await api('/sync/push', { method: 'POST', body: JSON.stringify({ habits: [archived], logs: [], deletedHabitUuids: [] }) });
          toast('Habit archived');
        } catch (err) { toast(err.message); }
      };

      if ($('hdQuickToggle')) {
        $('hdQuickToggle').onclick = async () => {
          const nowDone = !isDone;
          await pushLog({
            habitClientUuid: fresh.clientUuid,
            epochDay: dayEp,
            completedCount: nowDone ? 1 : 0,
            isCompleted: nowDone,
            completedChecklistJson: '[]',
            isFrozen: false,
            timerSecondsSpent: nowDone && trackType === 'TIMER' ? Math.max(1, Number(fresh.timerTargetMinutes || 15)) * 60 : 0,
            updatedAtMillis: Date.now(),
          });
          renderDetail();
        };
      }

      if ($('hdCountMinus')) {
        $('hdCountMinus').onclick = async () => {
          countVal = Math.max(0, countVal - 1);
          await pushLog({
            habitClientUuid: fresh.clientUuid,
            epochDay: dayEp,
            completedCount: countVal,
            isCompleted: countVal >= targetCount,
            completedChecklistJson: '[]',
            isFrozen: false,
            timerSecondsSpent: 0,
            updatedAtMillis: Date.now(),
          });
          renderDetail();
        };
      }
      if ($('hdCountPlus')) {
        $('hdCountPlus').onclick = async () => {
          countVal = countVal + 1;
          await pushLog({
            habitClientUuid: fresh.clientUuid,
            epochDay: dayEp,
            completedCount: countVal,
            isCompleted: countVal >= targetCount,
            completedChecklistJson: '[]',
            isFrozen: false,
            timerSecondsSpent: 0,
            updatedAtMillis: Date.now(),
          });
          renderDetail();
        };
      }

      $('modalSheet').querySelectorAll('[data-hd-chk]').forEach((row) => {
        row.onclick = async () => {
          const idx = Number(row.dataset.hdChk);
          if (checked.has(idx)) checked.delete(idx); else checked.add(idx);
          const sorted = [...checked].sort((a, b) => a - b);
          await pushLog({
            habitClientUuid: fresh.clientUuid,
            epochDay: dayEp,
            completedCount: sorted.length,
            isCompleted: sorted.length >= checklistItems.length && checklistItems.length > 0,
            completedChecklistJson: JSON.stringify(sorted),
            isFrozen: false,
            timerSecondsSpent: 0,
            updatedAtMillis: Date.now(),
          });
          renderDetail();
        };
      });

      if ($('hdToggleAllChk')) {
        $('hdToggleAllChk').onclick = async () => {
          if (checked.size === checklistItems.length) checked.clear();
          else checklistItems.forEach((_, i) => checked.add(i));
          const sorted = [...checked].sort((a, b) => a - b);
          await pushLog({
            habitClientUuid: fresh.clientUuid,
            epochDay: dayEp,
            completedCount: sorted.length,
            isCompleted: sorted.length >= checklistItems.length && checklistItems.length > 0,
            completedChecklistJson: JSON.stringify(sorted),
            isFrozen: false,
            timerSecondsSpent: 0,
            updatedAtMillis: Date.now(),
          });
          renderDetail();
        };
      }
    }

    renderDetail();
  }

  // --- TIMELINE & ANALYTICS ---
  function renderTimeline() {
    const score = calcOverallScore();
    let bestOverall = 0;
    const totalDoneLogs = logs.filter((l) => l.isCompleted).length;
    for (const h of habits) {
      const b = calcBestStreak(h.clientUuid);
      if (b > bestOverall) bestOverall = b;
    }
    $('tlScoreVal').textContent = score <= 0 ? '0%' : `${score.toFixed(1)}%`;
    $('tlBestStreak').textContent = `${bestOverall}d`;
    $('tlTotalLogs').textContent = String(totalDoneLogs);

    if (!habits.length) {
      $('timelineList').innerHTML = '<div class="card empty-span muted small" style="text-align:center;padding:24px;">Create a habit to start building your milestone timeline.</div>';
      return;
    }

    $('timelineList').innerHTML = habits.map((h) => {
      const c = hexCss(h.colorHex);
      const cur = calcStreak(h.clientUuid);
      const best = calcBestStreak(h.clientUuid);
      const total = logs.filter((l) => l.habitClientUuid === h.clientUuid && l.isCompleted).length;
      const started = h.createdDateEpochDay ? formatOrdinalDayMonth(Number(h.createdDateEpochDay)) : 'Recently';
      return `<div class="card">
        <div class="habit-head">
          <div class="habit-dot" style="color:${c};">${habitIconSvg(h.iconKey, 22)}</div>
          <div class="habit-info">
            <div class="habit-title">${esc(h.title)}</div>
            <div class="habit-meta">Current: ${cur}d · Best: ${best}d · ${total} total</div>
          </div>
          ${best >= 3 ? `<div title="Unlocked ${best} day streak">${SVG_MEDAL}</div>` : `<span class="pill">Started ${esc(started)}</span>`}
        </div>
      </div>`;
    }).join('');
  }

  function openNewHabitModal(existing = null) {
    const isEdit = !!existing;
    let pickedColor = existing ? Number(existing.colorHex || SWATCHES[0]) : SWATCHES[0];
    let pickedIcon = existing?.iconKey || 'sun';
    const curFreq = String(existing?.frequencyType || 'EVERYDAY').toUpperCase();
    const curTrack = String(existing?.trackingType || 'TICK').toUpperCase();
    const curTime = String(existing?.timeOfDay || 'ANYTIME').toUpperCase();
    const curPeriod = String(existing?.periodUnit || 'WEEK').toUpperCase();
    const existingDays = existing ? parseSelectedDays(existing) : new Set();
    const pickedWeekDays = new Set(curFreq === 'SPECIFIC_DAYS_OF_WEEK' && existingDays.size ? [...existingDays] : [1, 2, 3, 4, 5]);
    const pickedMonthDays = new Set(curFreq === 'SPECIFIC_DAYS_OF_MONTH' && existingDays.size ? [...existingDays] : [1, 15]);
    let checklist = [];
    try { checklist = JSON.parse(existing?.checklistItemsJson || '[]'); } catch { checklist = []; }
    if (!Array.isArray(checklist) || !checklist.length) checklist = ['Step 1', 'Step 2'];

    const dowLabels = [[1, 'M'], [2, 'T'], [3, 'W'], [4, 'T'], [5, 'F'], [6, 'S'], [7, 'S']];
    const domNums = Array.from({ length: 31 }, (_, i) => i + 1);

    openModal(`
      <div class="row-between" style="margin-bottom:8px;">
        <h3 style="margin:0;">${isEdit ? 'Edit Habit' : 'New Habit'}</h3>
        <button type="button" class="icon-btn-sm" id="nhCloseX">✕</button>
      </div>
      <form id="newHabitForm">
        <label>Habit Title
          <input type="text" id="nhTitle" required maxlength="120" value="${esc(existing?.title || '')}" placeholder="e.g. Morning Workout, Read 20 Pages" />
        </label>
        <label>Description (optional)
          <input type="text" id="nhDesc" maxlength="240" value="${esc(existing?.description || '')}" placeholder="Why this habit matters..." />
        </label>
        <div class="row-gap">
          <label style="flex:1;">Habit Type
            <select id="nhType">
              <option value="BUILD" ${(existing?.type || 'BUILD') === 'BUILD' ? 'selected' : ''}>Build a Habit</option>
              <option value="QUIT" ${existing?.type === 'QUIT' ? 'selected' : ''}>Quit a Bad Habit</option>
            </select>
          </label>
          <label style="flex:1;">Time of Day
            <select id="nhTimeOfDay">
              <option value="ANYTIME" ${curTime === 'ANYTIME' ? 'selected' : ''}>Anytime</option>
              <option value="MORNING" ${curTime === 'MORNING' ? 'selected' : ''}>Morning</option>
              <option value="AFTERNOON" ${curTime === 'AFTERNOON' ? 'selected' : ''}>Afternoon</option>
              <option value="EVENING" ${curTime === 'EVENING' ? 'selected' : ''}>Evening</option>
            </select>
          </label>
        </div>

        <label>Schedule / Frequency
          <select id="nhFreq">
            <option value="EVERYDAY" ${curFreq === 'EVERYDAY' ? 'selected' : ''}>Every Day</option>
            <option value="SPECIFIC_DAYS_OF_WEEK" ${curFreq === 'SPECIFIC_DAYS_OF_WEEK' ? 'selected' : ''}>Specific Days of Week</option>
            <option value="SPECIFIC_DAYS_OF_MONTH" ${curFreq === 'SPECIFIC_DAYS_OF_MONTH' ? 'selected' : ''}>Specific Days of Month</option>
            <option value="SOME_DAYS_PER_PERIOD" ${curFreq === 'SOME_DAYS_PER_PERIOD' ? 'selected' : ''}>X Days per Week / Month</option>
          </select>
        </label>

        <div id="nhDowWrap" class="${curFreq === 'SPECIFIC_DAYS_OF_WEEK' ? '' : 'hidden'}" style="margin-top:10px;">
          <div class="small muted" style="font-weight:600;">Select Days of Week</div>
          <div class="dow-row" id="nhDowRow">
            ${dowLabels.map(([v, lbl]) => `<button type="button" class="dow-chip ${pickedWeekDays.has(v) ? 'active' : ''}" data-dow="${v}">${lbl}</button>`).join('')}
          </div>
        </div>

        <div id="nhDomWrap" class="${curFreq === 'SPECIFIC_DAYS_OF_MONTH' ? '' : 'hidden'}" style="margin-top:10px;">
          <div class="small muted" style="font-weight:600;">Select Days of Month</div>
          <div class="dom-grid" id="nhDomGrid">
            ${domNums.map((n) => `<button type="button" class="dom-chip ${pickedMonthDays.has(n) ? 'active' : ''}" data-dom="${n}">${n}</button>`).join('')}
          </div>
        </div>

        <div id="nhPeriodWrap" class="${curFreq === 'SOME_DAYS_PER_PERIOD' ? '' : 'hidden'}">
          <div class="row-gap">
            <label style="flex:1;">Target Days
              <input type="number" id="nhTargetDays" value="${existing?.targetDaysPerPeriod || 3}" min="1" max="31" />
            </label>
            <label style="flex:1;">Period
              <select id="nhPeriodUnit">
                <option value="WEEK" ${curPeriod === 'WEEK' ? 'selected' : ''}>Per Week</option>
                <option value="MONTH" ${curPeriod === 'MONTH' ? 'selected' : ''}>Per Month</option>
              </select>
            </label>
          </div>
        </div>

        <label>Tracking Mode
          <select id="nhTracking">
            <option value="TICK" ${curTrack === 'TICK' ? 'selected' : ''}>Simple Tick (Done / Not Done)</option>
            <option value="COUNT" ${curTrack === 'COUNT' ? 'selected' : ''}>Daily Count (e.g. 8 glasses)</option>
            <option value="CHECKLIST" ${curTrack === 'CHECKLIST' ? 'selected' : ''}>Checklist (Sub-tasks)</option>
            <option value="TIMER" ${curTrack === 'TIMER' ? 'selected' : ''}>Focus Timer (Minutes)</option>
          </select>
        </label>

        <div id="nhCountWrap" class="${curTrack === 'COUNT' ? '' : 'hidden'}">
          <div class="row-gap">
            <label style="flex:1;">Daily Target
              <input type="number" id="nhTargetCount" value="${existing?.targetCount || 5}" min="1" max="9999" />
            </label>
            <label style="flex:1;">Unit (optional)
              <input type="text" id="nhCountUnit" value="${esc(existing?.countUnit || '')}" placeholder="e.g. pages, glasses" />
            </label>
          </div>
        </div>

        <div id="nhTimerWrap" class="${curTrack === 'TIMER' ? '' : 'hidden'}">
          <label>Focus Duration (minutes)
            <input type="number" id="nhTimerMins" value="${existing?.timerTargetMinutes || 15}" min="1" max="360" />
          </label>
        </div>

        <div id="nhChecklistWrap" class="${curTrack === 'CHECKLIST' ? '' : 'hidden'}" style="margin-top:10px;">
          <div class="row-between">
            <span class="small muted" style="font-weight:600;">Checklist Steps</span>
            <button type="button" class="btn btn-ghost btn-sm" id="nhAddStep">+ Add Step</button>
          </div>
          <div class="chk-list" id="nhChkList"></div>
        </div>

        <label>Cue / Trigger (optional)
          <input type="text" id="nhCue" maxlength="160" value="${esc(existing?.cueTrigger || '')}" placeholder="e.g. Right after morning coffee" />
        </label>

        <label>Category
          <select id="nhCategory">
            <option value="">No Category</option>
            ${categories.map((cat) => `<option value="${esc(cat.clientUuid)}" ${existing?.categoryClientUuid === cat.clientUuid ? 'selected' : ''}>${esc(cat.name)}</option>`).join('')}
          </select>
        </label>

        <label>Icon
          <div class="icon-picker-row" id="nhIcons">
            ${ICON_PICKER_KEYS.map((k) => `<button type="button" class="icon-opt ${k === pickedIcon ? 'active' : ''}" data-icon="${k}">${habitIconSvg(k, 20)}</button>`).join('')}
          </div>
        </label>

        <label>Accent Color
          ${renderColorPickerHtml('nh', pickedColor)}
        </label>

        <div class="row-gap" style="margin-top:16px;">
          ${isEdit ? '<button type="button" class="btn btn-danger" id="nhArchive">Archive</button>' : ''}
          <button type="button" class="btn btn-ghost" style="flex:1" id="mCancel">Cancel</button>
          <button type="submit" class="btn btn-primary" style="flex:1;margin:0;">${isEdit ? 'Save Changes' : 'Create Habit'}</button>
        </div>
      </form>
    `);

    function renderChecklistInputs() {
      $('nhChkList').innerHTML = checklist.map((txt, idx) => `
        <div class="chk-row">
          <input type="text" value="${esc(txt)}" data-chk-idx="${idx}" placeholder="Step ${idx + 1}" />
          ${checklist.length > 1 ? `<button type="button" class="icon-btn-sm" data-chk-del="${idx}">✕</button>` : ''}
        </div>
      `).join('');
    }
    renderChecklistInputs();

    $('nhChkList').addEventListener('input', (e) => {
      const inp = e.target.closest('[data-chk-idx]');
      if (inp) checklist[Number(inp.dataset.chkIdx)] = inp.value;
    });
    $('nhChkList').addEventListener('click', (e) => {
      const del = e.target.closest('[data-chk-del]');
      if (del && checklist.length > 1) {
        checklist.splice(Number(del.dataset.chkDel), 1);
        renderChecklistInputs();
      }
    });
    $('nhAddStep').onclick = () => {
      checklist.push(`Step ${checklist.length + 1}`);
      renderChecklistInputs();
    };

    $('mCancel').onclick = closeModal;
    $('nhCloseX').onclick = closeModal;

    $('nhFreq').addEventListener('change', () => {
      const v = $('nhFreq').value;
      $('nhDowWrap').classList.toggle('hidden', v !== 'SPECIFIC_DAYS_OF_WEEK');
      $('nhDomWrap').classList.toggle('hidden', v !== 'SPECIFIC_DAYS_OF_MONTH');
      $('nhPeriodWrap').classList.toggle('hidden', v !== 'SOME_DAYS_PER_PERIOD');
    });
    $('nhTracking').addEventListener('change', () => {
      const v = $('nhTracking').value;
      $('nhCountWrap').classList.toggle('hidden', v !== 'COUNT');
      $('nhTimerWrap').classList.toggle('hidden', v !== 'TIMER');
      $('nhChecklistWrap').classList.toggle('hidden', v !== 'CHECKLIST');
    });
    $('nhDowRow').addEventListener('click', (e) => {
      const chip = e.target.closest('.dow-chip');
      if (!chip) return;
      const d = Number(chip.dataset.dow);
      if (pickedWeekDays.has(d)) { if (pickedWeekDays.size > 1) pickedWeekDays.delete(d); }
      else pickedWeekDays.add(d);
      chip.classList.toggle('active', pickedWeekDays.has(d));
    });
    $('nhDomGrid').addEventListener('click', (e) => {
      const chip = e.target.closest('.dom-chip');
      if (!chip) return;
      const d = Number(chip.dataset.dom);
      if (pickedMonthDays.has(d)) { if (pickedMonthDays.size > 1) pickedMonthDays.delete(d); }
      else pickedMonthDays.add(d);
      chip.classList.toggle('active', pickedMonthDays.has(d));
    });
    $('nhIcons').addEventListener('click', (e) => {
      const btn = e.target.closest('.icon-opt');
      if (!btn) return;
      pickedIcon = btn.dataset.icon;
      $('nhIcons').querySelectorAll('.icon-opt').forEach((b) => b.classList.toggle('active', b === btn));
    });
    wireColorPicker('nh', (hexInt) => { pickedColor = hexInt; });

    if ($('nhArchive') && isEdit) {
      $('nhArchive').onclick = async () => {
        if (!confirm(`Archive "${existing.title}"? You can restore it anytime from Settings → Archived Habits.`)) return;
        const archived = Object.assign({}, existing, { isArchived: true, updatedAtMillis: Date.now() });
        habits = habits.filter((h) => h.clientUuid !== existing.clientUuid);
        archivedHabits.unshift(archived);
        persistLocalHabits();
        closeModal();
        renderHabits();
        try {
          await api('/sync/push', { method: 'POST', body: JSON.stringify({ habits: [archived], logs: [], deletedHabitUuids: [] }) });
          toast('Habit archived');
        } catch (err) { toast(err.message); }
      };
    }

    $('newHabitForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      const title = $('nhTitle').value.trim();
      if (!title) return;
      const freq = $('nhFreq').value;
      const freqCsv = freq === 'SPECIFIC_DAYS_OF_WEEK'
        ? [...pickedWeekDays].sort((a, b) => a - b).join(',')
        : (freq === 'SPECIFIC_DAYS_OF_MONTH' ? [...pickedMonthDays].sort((a, b) => a - b).join(',') : '');
      const cleanChecklist = checklist.map((s) => s.trim()).filter(Boolean);
      const savedH = Object.assign({}, existing || {}, {
        clientUuid: existing?.clientUuid || (crypto.randomUUID ? crypto.randomUUID() : `web-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`),
        title,
        description: $('nhDesc').value.trim(),
        colorHex: pickedColor,
        iconKey: pickedIcon,
        type: $('nhType').value,
        frequencyType: freq,
        frequencyDaysCsv: freqCsv,
        targetDaysPerPeriod: Math.max(1, Number($('nhTargetDays')?.value || 3)),
        periodUnit: $('nhPeriodUnit')?.value || 'WEEK',
        trackingType: $('nhTracking').value,
        targetCount: Math.max(1, Number($('nhTargetCount')?.value || 1)),
        countUnit: $('nhCountUnit')?.value.trim() || '',
        checklistItemsJson: JSON.stringify(cleanChecklist),
        timerTargetMinutes: Math.max(1, Number($('nhTimerMins')?.value || 15)),
        timeOfDay: $('nhTimeOfDay').value,
        cueTrigger: $('nhCue').value.trim(),
        categoryClientUuid: $('nhCategory')?.value || null,
        isArchived: false,
        createdDateEpochDay: existing?.createdDateEpochDay || todayEpoch(),
        updatedAtMillis: Date.now(),
      });
      if (isEdit) {
        const idx = habits.findIndex((h) => h.clientUuid === savedH.clientUuid);
        if (idx >= 0) habits[idx] = savedH;
      } else {
        habits.unshift(savedH);
      }
      persistLocalHabits();
      closeModal();
      renderHabits();
      try {
        await api('/sync/push', { method: 'POST', body: JSON.stringify({ habits: [savedH], logs: [], deletedHabitUuids: [] }) });
        toast(isEdit ? 'Habit updated & synced!' : 'Habit created & synced!');
      } catch (err) {
        toast(err.message);
      }
    });
  }

  // --- CHALLENGES ---
  async function loadChallenges() {
    $('challengesList').innerHTML = '<div class="muted small">Loading challenges...</div>';
    try {
      const d = await api('/challenges');
      $('challengeInvitesWrap').innerHTML = (d.invites || []).map((inv) => `
        <div class="card" style="border-color:rgba(255,214,0,0.45);">
          <div class="row-between">
            <div>
              <div class="pill pill-gold">Invite</div>
              <div style="font-weight:800;margin-top:4px;">${esc(inv.title)}</div>
              <div class="muted small">By ${esc(inv.creatorName)} · ${esc(inv.checkinWindowLabel || 'All day')}</div>
            </div>
            <div class="row-gap">
              <button class="btn btn-primary btn-sm" data-resp-id="${inv.id}" data-resp="ACCEPT">Accept</button>
              <button class="btn btn-ghost btn-sm" data-resp-id="${inv.id}" data-resp="DECLINE">✕</button>
            </div>
          </div>
        </div>
      `).join('');

      const all = [...(d.active || []), ...(d.completed || [])];
      if (!all.length) {
        $('challengesList').innerHTML = '<div class="card empty-span muted small" style="text-align:center;padding:24px;">No challenges yet. Tap <strong>+ New</strong> or <strong>Join Code</strong> to race your friends!</div>';
        return;
      }
      $('challengesList').innerHTML = all.map((c) => `
        <div class="card" data-open-cid="${c.id}" style="cursor:pointer;">
          <div class="row-between">
            <div>
              <div style="font-weight:800;font-size:15px;">${esc(c.title)}</div>
              <div class="muted small">${c.memberCount} players · ${esc(c.checkinWindowLabel || 'All day')} · ${esc(c.status)}</div>
            </div>
            <span class="pill ${c.todayCompleted ? 'pill-ok' : 'pill-gold'}">${c.todayCompleted ? '✓ Done' : `#${c.myRank || '-'} · ${c.myPoints} pts`}</span>
          </div>
        </div>
      `).join('');
    } catch (err) {
      $('challengesList').innerHTML = `<div class="banner-danger">${esc(err.message)}</div>`;
    }
  }

  $('challengeInvitesWrap').addEventListener('click', async (e) => {
    const btn = e.target.closest('[data-resp-id]');
    if (!btn) return;
    try {
      await api(`/challenges/${btn.dataset.respId}/respond`, { method: 'POST', body: JSON.stringify({ action: btn.dataset.resp }) });
      toast(btn.dataset.resp === 'ACCEPT' ? 'Joined challenge! 🔥' : 'Invite declined');
      loadChallenges();
    } catch (err) { toast(err.message); }
  });

  $('challengesList').addEventListener('click', (e) => {
    const card = e.target.closest('[data-open-cid]');
    if (card) openChallengeDetail(Number(card.dataset.openCid));
  });

  function scoringModeLabel(mode) {
    const m = String(mode || 'SPEED').toUpperCase();
    if (m === 'MOST_WINS') return 'Most Wins';
    if (m === 'LEAST_WINS') return 'Least Wins';
    return 'Speed Race';
  }

  async function openChallengeDetail(cid) {
    openModal('<div class="muted small">Loading challenge...</div>');
    try {
      const det = await api(`/challenges/${cid}`);
      const c = det.challenge;
      const me = det.myProgress;
      const isCreator = Number(c.creatorId) === Number(currentUser?.id);
      const isSuspended = !!(me && me.suspendedUntil);
      const isClosed = !c.isCheckinOpenNow;
      const trackType = String(c.trackingType || 'TICK').toUpperCase();
      const scoreMode = String(c.scoringMode || 'SPEED').toUpperCase();
      const isAppUsage = trackType === 'APP_USAGE';
      const isMostWins = scoreMode === 'MOST_WINS';
      const isLeastWins = scoreMode === 'LEAST_WINS';
      const canAct = c.status === 'ACTIVE' && !isSuspended && !isClosed && !isAppUsage;

      let statusBanner = '';
      if (isSuspended) {
        statusBanner = `<div class="banner-danger">You're suspended from this challenge until ${esc(new Date(me.suspendedUntil).toLocaleString())}${me.suspensionReason ? ' · ' + esc(me.suspensionReason) : ''}</div>`;
      } else if (isAppUsage && c.status === 'ACTIVE') {
        statusBanner = `<div class="banner-warn">📱 Phone Usage mode is tracked automatically from your Android device — manual check-ins are disabled.</div>`;
      } else if (isClosed && c.status === 'ACTIVE') {
        statusBanner = `<div class="banner-warn">Check-ins are closed right now. Open ${esc(c.checkinWindowLabel)} (${esc(c.timezone)}).</div>`;
      }

      const todayRace = det.todayRace || [];
      const rankCounts = {};
      todayRace.forEach((m) => {
        if (m.todayRank != null) rankCounts[m.todayRank] = (rankCounts[m.todayRank] || 0) + 1;
      });
      const isMyRankTied = !!(me?.todayTied || (me?.todayRank != null && rankCounts[me.todayRank] > 1));

      const unitLabel = (c.countUnit || (trackType === 'TIMER' ? 'min' : '')).trim();
      const unitSuffix = unitLabel ? ` ${unitLabel}` : '';

      let actionHtml = '<div class="pill pill-gold" style="margin-top:8px;">Challenge Finished</div>';
      if (c.status === 'ACTIVE') {
        if (isAppUsage) {
          actionHtml = '';
        } else if ((isMostWins || isLeastWins) && (trackType === 'COUNT' || trackType === 'TIMER')) {
          const curVal = trackType === 'TIMER'
            ? Math.floor(Number(me?.todayTimerSeconds || 0) / 60)
            : Number(me?.todayCount || 0);
          const prefill = me?.todayCompleted ? String(curVal) : (isLeastWins ? String(curVal) : '');
          const maxAttr = isLeastWins && c.maxAllowedValue != null ? ` max="${Number(c.maxAllowedValue)}"` : '';
          const minVal = isMostWins ? 1 : 0;
          const fieldTitle = trackType === 'TIMER'
            ? (isLeastWins && c.maxAllowedValue != null ? `Minutes Today (max ${c.maxAllowedValue}m)` : 'Minutes Logged Today (highest wins)')
            : (isLeastWins && c.maxAllowedValue != null
              ? `Today's ${unitLabel || 'count'} (max ${c.maxAllowedValue})`
              : `Today's ${unitLabel || 'count'} (${isMostWins ? 'highest wins' : 'lowest wins'})`);
          const helperCopy = isMostWins
            ? 'No daily target — highest total wins +10 pts (tied scores step down a tier).'
            : (c.maxAllowedValue != null
              ? `Stay at or under ${c.maxAllowedValue}${unitSuffix} — lowest wins +10 pts (tied scores step down a tier).`
              : 'Lowest total wins +10 pts (tied scores step down a tier).');
          actionHtml = `
            <form id="cdMetricForm" aria-label="Log today's challenge score">
              <label for="cdMetricVal">${esc(fieldTitle)}
                <input type="number" id="cdMetricVal" name="metricValue" inputmode="numeric" enterkeyhint="done" min="${minVal}"${maxAttr} step="1" required value="${esc(prefill)}" placeholder="${isMostWins ? 'e.g. 100' : '0'}" aria-describedby="cdMetricHelp" ${canAct ? '' : 'disabled'} />
              </label>
              <div id="cdMetricHelp" class="muted small" style="margin-top:4px;">${esc(helperCopy)}</div>
              <div class="row-gap" style="margin-top:10px;">
                <button type="submit" id="cdMetricSubmit" class="btn btn-primary" style="flex:1;margin:0;" ${canAct ? '' : 'disabled'}>
                  ${me?.todayCompleted ? 'Update Score &amp; Re-Rank' : 'Log Score &amp; Rank'}
                </button>
                ${me?.todayCompleted ? `<button type="button" id="cdMetricUndo" class="btn btn-ghost btn-sm" ${canAct ? '' : 'disabled'}>Undo</button>` : ''}
              </div>
            </form>`;
        } else {
          actionHtml = `
            <button type="button" id="cdToggleCheck" class="btn ${me?.todayCompleted ? 'btn-ghost' : 'btn-primary'} full" ${canAct ? '' : 'disabled'}>
              ${me?.todayCompleted ? '✓ Done Today · Tap to Undo' : 'Check In &amp; Claim Points'}
            </button>`;
        }
      }

      const todayRaceHtml = todayRace.length
        ? todayRace.map((m) => {
          const tied = !!(m.todayTied || (m.todayRank != null && rankCounts[m.todayRank] > 1));
          const rkBadge = tied && m.todayRank != null
            ? `T#${m.todayRank}`
            : (m.todayRank === 1 ? '🥇' : m.todayRank === 2 ? '🥈' : m.todayRank === 3 ? '🥉' : (m.todayRank != null ? `#${m.todayRank}` : '·'));
          const valText = (isMostWins || isLeastWins || isAppUsage)
            ? `${m.todayMetricValue}${unitSuffix}${tied ? ' · Tied' : ''}`
            : (tied ? 'Tied' : `@${m.username || ''}`);
          return `
            <div class="lb-row">
              <span><strong>${esc(rkBadge)}</strong> ${esc(m.displayName || m.username)} <span class="muted small">(${esc(valText)})</span></span>
              <span><strong>+${m.todayPoints} pts</strong></span>
            </div>`;
        }).join('')
        : `<div class="muted small" style="padding:6px 0;">${isMostWins ? 'Nobody has logged yet today — highest total takes +10 pts (ties step down a tier)!' : 'No check-ins yet today.'}</div>`;

      const lbHtml = (det.leaderboard || []).map((m) => `
        <div class="lb-row">
          <span>#${m.position} ${m.isWinner ? '👑 ' : ''}${esc(m.displayName || m.username)}${m.suspendedUntil ? ' <span class="pill pill-danger">Suspended</span>' : ''}</span>
          <span><strong>${m.totalPoints} pts</strong> · ${m.currentStreak}d ${m.todayCompleted ? '✅' : '⏳'}</span>
        </div>
      `).join('');

      openModal(`
        <div class="row-between">
          <div>
            <h3 style="margin:0;">${esc(c.title)}</h3>
            <div class="muted small">${esc(scoringModeLabel(scoreMode))} · ${esc(trackType)} · ${esc(c.checkinWindowLabel)} (${esc(c.timezone)})</div>
          </div>
          <button type="button" class="icon-btn-sm" id="cdClose" aria-label="Close">✕</button>
        </div>
        ${me?.todayCompleted && me?.todayRank != null ? `<div class="pill pill-gold" style="margin-top:8px;">${isMyRankTied ? `Tied #${me.todayRank}` : `#${me.todayRank}`} (+${me.todayPoints} pts today)</div>` : ''}
        ${c.description ? `<p class="muted small" style="margin:8px 0 0;">${esc(c.description)}</p>` : ''}
        ${statusBanner}
        <div style="margin-top:14px;">
          ${actionHtml}
        </div>
        <div class="row-gap" style="margin-top:10px;">
          <button type="button" id="cdShare" class="btn btn-ghost btn-sm" style="flex:1;">Share Invite Link</button>
          ${isCreator && c.status === 'ACTIVE' ? '<button type="button" id="cdEdit" class="btn btn-ghost btn-sm">Edit</button>' : ''}
          <button type="button" id="cdDelete" class="btn btn-danger btn-sm">${isCreator ? 'Delete' : 'Leave'}</button>
        </div>
        <div class="section-label" style="margin-top:16px;">Today's Standings</div>
        ${todayRaceHtml}
        <div class="section-label" style="margin-top:16px;">Leaderboard</div>
        ${lbHtml}
      `);

      $('cdClose').onclick = closeModal;
      if ($('cdMetricForm')) {
        $('cdMetricForm').onsubmit = async (e) => {
          e.preventDefault();
          const submitBtn = $('cdMetricSubmit');
          const rawVal = Number($('cdMetricVal').value);
          if (!Number.isFinite(rawVal) || rawVal < (isMostWins ? 1 : 0)) {
            toast(isMostWins ? 'Enter a value of at least 1' : 'Enter a valid number');
            $('cdMetricVal').focus();
            return;
          }
          const val = Math.floor(rawVal);
          if (submitBtn) submitBtn.disabled = true;
          try {
            const payload = trackType === 'TIMER'
              ? { epochDay: c.serverTodayEpochDay, timerSecondsSpent: val * 60, metricValue: val, isCompleted: true }
              : { epochDay: c.serverTodayEpochDay, completedCount: val, metricValue: val, isCompleted: true };
            await api(`/challenges/${cid}/progress`, { method: 'POST', body: JSON.stringify(payload) });
            toast('Score logged! 🏆');
            openChallengeDetail(cid);
            loadChallenges();
          } catch (err) {
            if (submitBtn) submitBtn.disabled = false;
            toast(err.message);
          }
        };
      }
      if ($('cdMetricUndo')) {
        $('cdMetricUndo').onclick = async () => {
          $('cdMetricUndo').disabled = true;
          try {
            await api(`/challenges/${cid}/progress/today`, { method: 'DELETE' });
            toast('Check-in removed');
            openChallengeDetail(cid);
            loadChallenges();
          } catch (err) {
            $('cdMetricUndo').disabled = false;
            toast(err.message);
          }
        };
      }
      if ($('cdToggleCheck')) {
        $('cdToggleCheck').onclick = async () => {
          $('cdToggleCheck').disabled = true;
          try {
            if (me?.todayCompleted) {
              await api(`/challenges/${cid}/progress/today`, { method: 'DELETE' });
              toast('Check-in removed');
            } else {
              await api(`/challenges/${cid}/progress`, {
                method: 'POST',
                body: JSON.stringify({
                  epochDay: c.serverTodayEpochDay,
                  completedCount: Math.max(1, c.targetCount || 1),
                  timerSecondsSpent: Math.max(1, c.timerTargetMinutes || 15) * 60,
                  isCompleted: true,
                }),
              });
              toast('Checked in! 🏆');
            }
            openChallengeDetail(cid);
            loadChallenges();
          } catch (err) {
            $('cdToggleCheck').disabled = false;
            toast(err.message);
          }
        };
      }
      $('cdShare').onclick = () => {
        const shareText = `Join my DayMark challenge "${c.title}" 🏆\nBeat me on the daily podium: ${c.inviteUrl}`;
        if (navigator.share) {
          navigator.share({ title: c.title, text: shareText, url: c.inviteUrl }).catch(() => {});
        } else {
          navigator.clipboard?.writeText(c.inviteUrl);
          toast('Invite link copied!');
        }
      };
      if ($('cdEdit')) {
        $('cdEdit').onclick = () => openEditChallengeModal(c);
      }
      $('cdDelete').onclick = async () => {
        if (!confirm(isCreator ? 'Delete this challenge for all members?' : 'Leave this challenge?')) return;
        try {
          await api(`/challenges/${cid}`, { method: 'DELETE' });
          closeModal();
          toast(isCreator ? 'Challenge deleted' : 'Left challenge');
          loadChallenges();
        } catch (err) { toast(err.message); }
      };
    } catch (err) {
      openModal(`<div class="banner-danger">${esc(err.message)}</div><button type="button" class="btn btn-ghost full" style="margin-top:12px;" id="mCloseErr">Close</button>`);
      $('mCloseErr').onclick = closeModal;
    }
  }

  function minsToTimeInput(m) {
    if (m === null || m === undefined) return '';
    return `${String(Math.floor(m / 60)).padStart(2, '0')}:${String(m % 60).padStart(2, '0')}`;
  }
  function timeInputToMins(v) {
    if (!v || !v.includes(':')) return null;
    const [h, m] = v.split(':').map(Number);
    return h * 60 + m;
  }

  function syncChallengeModeFields(prefix) {
    const scoreSel = $(`${prefix}Score`);
    const trackSel = $(`${prefix}Track`);
    const targetWrap = $(`${prefix}TargetWrap`);
    const targetLabel = $(`${prefix}TargetLabel`);
    const unitWrap = $(`${prefix}UnitWrap`);
    const modeNote = $(`${prefix}ModeNote`);
    if (!scoreSel || !trackSel) return;

    const score = scoreSel.value;
    const track = trackSel.value;
    const isMost = score === 'MOST_WINS';
    const isLeast = score === 'LEAST_WINS';

    if (unitWrap) unitWrap.classList.toggle('hidden', track !== 'COUNT');
    if (targetWrap) {
      const hideTarget = track === 'TICK' || isMost;
      targetWrap.classList.toggle('hidden', hideTarget);
      if (targetLabel) {
        if (track === 'TIMER') {
          targetLabel.textContent = isLeast ? 'Max Minutes / Day' : 'Daily Target Minutes';
        } else {
          targetLabel.textContent = isLeast ? 'Max Daily Cap' : 'Target Count';
        }
      }
    }
    if (modeNote) {
      if (isMost) {
        modeNote.textContent = 'No target count needed — everyone logs their total and highest wins (+10 pts; tied scores step down a tier, e.g. 2 tied for 1st = +7 pts each).';
      } else if (isLeast) {
        modeNote.textContent = 'Lowest logged value (under cap) wins +10 pts; tied scores step down a tier.';
      } else {
        modeNote.textContent = 'Fastest to finish each day earns +10, +7, +5, +2 pts.';
      }
    }
  }

  function openEditChallengeModal(c) {
    const curScore = String(c.scoringMode || 'SPEED').toUpperCase();
    const curTrack = String(c.trackingType || 'TICK').toUpperCase();
    const isAppUsage = curTrack === 'APP_USAGE';
    const curTarget = curScore === 'LEAST_WINS'
      ? (c.maxAllowedValue ?? '')
      : (curTrack === 'TIMER' ? (c.timerTargetMinutes || 15) : (c.targetCount || 1));

    openModal(`
      <h3 id="editChHeading" style="margin:0 0 8px;">Edit Challenge</h3>
      <form id="editChForm" aria-labelledby="editChHeading">
        <label for="ecTitle">Challenge Name (Locked)
          <input type="text" id="ecTitle" name="title" value="${esc(c.title)}" disabled readonly />
        </label>
        <label for="ecDesc">Description
          <input type="text" id="ecDesc" name="description" maxlength="500" value="${esc(c.description || '')}" />
        </label>
        ${isAppUsage ? '' : `
        <div class="row-gap">
          <label for="ecScore" style="flex:1;">How Points Work
            <select id="ecScore" name="scoringMode">
              <option value="SPEED" ${curScore === 'SPEED' ? 'selected' : ''}>Fastest Wins</option>
              <option value="MOST_WINS" ${curScore === 'MOST_WINS' ? 'selected' : ''}>Most Wins</option>
              <option value="LEAST_WINS" ${curScore === 'LEAST_WINS' ? 'selected' : ''}>Least Wins</option>
            </select>
          </label>
          <label for="ecTrack" style="flex:1;">Tracking Mode
            <select id="ecTrack" name="trackingType">
              <option value="TICK" ${curTrack === 'TICK' ? 'selected' : ''}>Tick</option>
              <option value="COUNT" ${curTrack === 'COUNT' ? 'selected' : ''}>Count</option>
              <option value="TIMER" ${curTrack === 'TIMER' ? 'selected' : ''}>Timer</option>
            </select>
          </label>
        </div>
        <div class="row-gap">
          <label for="ecTarget" id="ecTargetWrap" style="flex:1;">
            <span id="ecTargetLabel">Target Count</span>
            <input type="number" id="ecTarget" name="target" inputmode="numeric" min="0" max="100000" value="${esc(curTarget)}" />
          </label>
          <label for="ecUnit" id="ecUnitWrap" style="flex:1;">Unit (optional)
            <input type="text" id="ecUnit" name="countUnit" maxlength="24" value="${esc(c.countUnit || '')}" placeholder="e.g. reps, pages" />
          </label>
        </div>
        <div id="ecModeNote" class="muted small" style="margin-top:4px;"></div>
        <div class="row-gap">
          <label for="ecOpen" style="flex:1;">Opens At (blank = all day) <input type="time" id="ecOpen" name="openMinute" value="${minsToTimeInput(c.checkinOpenMinute)}" /></label>
          <label for="ecClose" style="flex:1;">Closes At (optional) <input type="time" id="ecClose" name="closeMinute" value="${minsToTimeInput(c.checkinCloseMinute)}" /></label>
        </div>`}
        <div class="row-gap" style="margin-top:16px;">
          <button type="button" class="btn btn-ghost" style="flex:1;" id="ecCancel">Cancel</button>
          <button type="submit" id="ecSaveBtn" class="btn btn-primary" style="flex:1;margin:0;">Save Changes</button>
        </div>
      </form>
    `);
    $('ecCancel').onclick = () => openChallengeDetail(c.id);
    if (!isAppUsage) {
      $('ecScore').onchange = () => {
        if ($('ecScore').value === 'MOST_WINS' && $('ecTrack').value === 'TICK') {
          $('ecTrack').value = 'COUNT';
        }
        syncChallengeModeFields('ec');
      };
      $('ecTrack').onchange = () => syncChallengeModeFields('ec');
      syncChallengeModeFields('ec');
    }
    $('editChForm').onsubmit = async (e) => {
      e.preventDefault();
      const saveBtn = $('ecSaveBtn');
      if (saveBtn) saveBtn.disabled = true;
      try {
        const body = { description: $('ecDesc').value.trim() };
        if (!isAppUsage) {
          const score = $('ecScore').value;
          const track = $('ecTrack').value;
          const numVal = $('ecTarget').value !== '' ? Number($('ecTarget').value) : null;
          body.scoringMode = score;
          body.trackingType = track;
          body.countUnit = ($('ecUnit')?.value || '').trim();
          body.targetCount = score === 'MOST_WINS' ? 1 : Math.max(1, Number(numVal || 1));
          body.timerTargetMinutes = score === 'MOST_WINS' ? 1 : Math.max(1, Number(numVal || 15));
          body.maxAllowedValue = score === 'LEAST_WINS' && numVal !== null && Number.isFinite(numVal) ? Math.max(0, Math.floor(numVal)) : null;
          body.checkinOpenMinute = timeInputToMins($('ecOpen').value);
          body.checkinCloseMinute = timeInputToMins($('ecClose').value);
        }
        await api(`/challenges/${c.id}`, { method: 'PATCH', body: JSON.stringify(body) });
        toast('Challenge updated!');
        openChallengeDetail(c.id);
        loadChallenges();
      } catch (err) {
        if (saveBtn) saveBtn.disabled = false;
        toast(err.message);
      }
    };
  }

  function openNewChallengeModal() {
    openModal(`
      <h3 id="newChHeading" style="margin:0 0 8px;">New Challenge</h3>
      <form id="newChForm" aria-labelledby="newChHeading">
        <label for="ncTitle">Challenge Title <input type="text" id="ncTitle" name="title" required maxlength="160" placeholder="e.g. Most Push-Ups, Wake Up Before 7" /></label>
        <label for="ncDesc">Description (optional) <input type="text" id="ncDesc" name="description" maxlength="500" /></label>
        <div class="row-gap">
          <label for="ncScore" style="flex:1;">How Points Work
            <select id="ncScore" name="scoringMode">
              <option value="SPEED">Fastest Wins</option>
              <option value="MOST_WINS">Most Wins</option>
              <option value="LEAST_WINS">Least Wins</option>
            </select>
          </label>
          <label for="ncTrack" style="flex:1;">Tracking Mode
            <select id="ncTrack" name="trackingType">
              <option value="TICK">Tick</option>
              <option value="COUNT">Count</option>
              <option value="TIMER">Timer</option>
            </select>
          </label>
        </div>
        <div class="row-gap">
          <label for="ncTarget" id="ncTargetWrap" style="flex:1;">
            <span id="ncTargetLabel">Target Count</span>
            <input type="number" id="ncTarget" name="target" inputmode="numeric" min="0" max="100000" value="20" />
          </label>
          <label for="ncUnit" id="ncUnitWrap" style="flex:1;">Unit (optional)
            <input type="text" id="ncUnit" name="countUnit" maxlength="24" placeholder="e.g. reps, pages" />
          </label>
        </div>
        <div id="ncModeNote" class="muted small" style="margin-top:4px;"></div>
        <div class="row-gap">
          <label for="ncDur" style="flex:1;">Duration
            <select id="ncDur" name="durationType"><option value="ONGOING">Ongoing</option><option value="FIXED">Fixed Days</option></select>
          </label>
          <label for="ncDays" style="flex:1;">Days (if Fixed) <input type="number" id="ncDays" name="durationDays" inputmode="numeric" value="14" min="1" max="365" /></label>
        </div>
        <div class="row-gap">
          <label for="ncOpen" style="flex:1;">Check-ins Open At (opt.) <input type="time" id="ncOpen" name="openMinute" /></label>
          <label for="ncClose" style="flex:1;">Close At (opt.) <input type="time" id="ncClose" name="closeMinute" /></label>
        </div>
        <div class="row-gap" style="margin-top:16px;">
          <button type="button" class="btn btn-ghost" style="flex:1;" id="ncCancel">Cancel</button>
          <button type="submit" id="ncLaunchBtn" class="btn btn-primary" style="flex:1;margin:0;">Launch Challenge</button>
        </div>
      </form>
    `);
    $('ncCancel').onclick = closeModal;
    $('ncScore').onchange = () => {
      if ($('ncScore').value === 'MOST_WINS' && $('ncTrack').value === 'TICK') {
        $('ncTrack').value = 'COUNT';
      }
      syncChallengeModeFields('nc');
    };
    $('ncTrack').onchange = () => syncChallengeModeFields('nc');
    syncChallengeModeFields('nc');

    $('newChForm').onsubmit = async (e) => {
      e.preventDefault();
      const launchBtn = $('ncLaunchBtn');
      if (launchBtn) launchBtn.disabled = true;
      try {
        const tz = Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
        const score = $('ncScore').value;
        const track = $('ncTrack').value;
        const numVal = $('ncTarget').value !== '' ? Number($('ncTarget').value) : null;
        const d = await api('/challenges', {
          method: 'POST',
          body: JSON.stringify({
            title: $('ncTitle').value.trim(),
            description: $('ncDesc').value.trim(),
            habitType: score === 'LEAST_WINS' ? 'QUIT' : 'BUILD',
            scoringMode: score,
            trackingType: track,
            targetCount: score === 'MOST_WINS' ? 1 : Math.max(1, Number(numVal || 1)),
            timerTargetMinutes: score === 'MOST_WINS' ? 1 : Math.max(1, Number(numVal || 15)),
            maxAllowedValue: score === 'LEAST_WINS' && numVal !== null && Number.isFinite(numVal) ? Math.max(0, Math.floor(numVal)) : null,
            countUnit: ($('ncUnit')?.value || '').trim(),
            durationType: $('ncDur').value,
            durationDays: Number($('ncDays').value || 14),
            timezone: tz,
            checkinOpenMinute: timeInputToMins($('ncOpen').value),
            checkinCloseMinute: timeInputToMins($('ncClose').value),
          }),
        });
        toast('Challenge launched! Share the invite link 🔥');
        openChallengeDetail(d.challenge.id);
        loadChallenges();
      } catch (err) {
        if (launchBtn) launchBtn.disabled = false;
        toast(err.message);
      }
    };
  }

  $('btnNewChallenge').addEventListener('click', openNewChallengeModal);

  async function joinChallengeCode(raw) {
    const clean = String(raw || '').trim().split('/c/').pop().split('/').pop().split('?')[0].replace(/[^A-Za-z0-9_-]/g, '').toUpperCase();
    if (!clean) return toast('Enter a valid challenge code');
    try {
      const det = await api(`/challenges/invite/${encodeURIComponent(clean)}/join`, { method: 'POST' });
      toast(`Joined "${det.challenge.title}"! 🔥`);
      switchTab('challenges');
      openChallengeDetail(det.challenge.id);
    } catch (err) { toast(err.message); }
  }

  $('btnJoinCode').addEventListener('click', () => {
    openModal(`
      <h3 style="margin:0 0 8px;">Join Challenge by Code</h3>
      <input type="text" id="jcInput" placeholder="e.g. A7K9P2QX or /daymark/c/CODE" style="width:100%;" />
      <div class="row-gap" style="margin-top:14px;">
        <button class="btn btn-ghost" style="flex:1;" id="jcCancel">Cancel</button>
        <button class="btn btn-primary" style="flex:1;margin:0;" id="jcGo">Join</button>
      </div>
    `);
    $('jcCancel').onclick = closeModal;
    $('jcGo').onclick = () => { const v = $('jcInput').value; closeModal(); joinChallengeCode(v); };
  });

  // --- FRIENDS ---
  async function loadFriends() {
    $('myFriendCode').textContent = currentUser?.friendCode || '------';
    try {
      const d = await api('/friends');
      friendsCache = d.friends || [];
      $('friendRequestsWrap').innerHTML = (d.incomingRequests || []).map((r) => `
        <div class="card" style="border-color:rgba(255,214,0,0.45);">
          <div class="row-between">
            <div><strong>${esc(r.displayName)}</strong> <span class="muted small">@${esc(r.username || '')}</span></div>
            <div class="row-gap">
              <button class="btn btn-primary btn-sm" data-fr-acc="${r.requestId}">Accept</button>
              <button class="btn btn-ghost btn-sm" data-fr-dec="${r.requestId}">✕</button>
            </div>
          </div>
        </div>
      `).join('');

      $('friendsList').innerHTML = friendsCache.length
        ? friendsCache.map((f) => `<div class="card row-between">
            <div><strong>${esc(f.displayName)}</strong><div class="muted small">@${esc(f.username || '')}</div></div>
            <span class="pill pill-ok">Friends</span>
          </div>`).join('')
        : '<div class="card empty-span muted small" style="text-align:center;">No friends yet — share your friend code above!</div>';
    } catch (err) { toast(err.message); }
  }

  $('btnShareFriendCode').addEventListener('click', () => {
    const url = currentUser?.inviteUrl || `https://modali.powerpme.com/daymark/invite/${currentUser?.friendCode || ''}`;
    if (navigator.share) navigator.share({ title: 'Join me on DayMark', url }).catch(() => {});
    else { navigator.clipboard?.writeText(url); toast('Friend invite link copied!'); }
  });

  $('addFriendForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const val = $('addFriendInput').value.trim().replace(/^@/, '');
    if (!val) return;
    try {
      const body = /^[A-Z0-9]{6,12}$/.test(val.toUpperCase()) && !val.includes('_')
        ? { friendCode: val.toUpperCase() }
        : { username: val.toLowerCase() };
      await api('/friends/request', { method: 'POST', body: JSON.stringify(body) });
      $('addFriendInput').value = '';
      toast('Friend request sent!');
      loadFriends();
    } catch (err) { toast(err.message); }
  });

  $('friendRequestsWrap').addEventListener('click', async (e) => {
    const acc = e.target.closest('[data-fr-acc]');
    const dec = e.target.closest('[data-fr-dec]');
    try {
      if (acc) { await api(`/friends/requests/${acc.dataset.frAcc}/accept`, { method: 'POST' }); toast('Friend added!'); loadFriends(); }
      if (dec) { await api(`/friends/requests/${dec.dataset.frDec}/decline`, { method: 'POST' }); loadFriends(); }
    } catch (err) { toast(err.message); }
  });

  // --- ROADMAP & FEEDBACK ---
  document.querySelectorAll('[data-rm-tab]').forEach((b) => {
    b.addEventListener('click', () => {
      const mode = b.dataset.rmTab;
      document.querySelectorAll('[data-rm-tab]').forEach((x) => x.classList.toggle('active', x === b));
      $('rmVotePane').classList.toggle('hidden', mode !== 'vote');
      $('rmSendPane').classList.toggle('hidden', mode !== 'send');
    });
  });

  async function loadRoadmap() {
    $('rmVotePane').innerHTML = '<div class="muted small">Loading roadmap...</div>';
    try {
      const d = await api('/roadmap');
      if (!d.items?.length) {
        $('rmVotePane').innerHTML = '<div class="card muted small" style="text-align:center;">No roadmap items yet — submit your first idea in Send Feedback!</div>';
        return;
      }
      $('rmVotePane').innerHTML = d.items.map((it) => `
        <div class="card row-between">
          <div style="flex:1;min-width:0;">
            <span class="pill pill-gold">${esc(it.status.replace('_', ' '))}</span>
            ${it.authorHandle ? `<span class="muted small" style="margin-left:6px;">${esc(it.authorHandle)}</span>` : ''}
            <div style="font-weight:800;margin-top:6px;">${esc(it.title)}</div>
            ${it.description && it.description !== it.title ? `<div class="muted small" style="margin-top:3px;">${esc(it.description)}</div>` : ''}
          </div>
          <button class="vote-btn ${it.hasVoted ? 'voted' : ''}" data-vote-id="${it.id}">
            <span>▲</span><span>${it.voteCount}</span>
          </button>
        </div>
      `).join('');
    } catch (err) {
      $('rmVotePane').innerHTML = `<div class="banner-danger">${esc(err.message)}</div>`;
    }
  }

  $('rmVotePane').addEventListener('click', async (e) => {
    const btn = e.target.closest('[data-vote-id]');
    if (!btn) return;
    try {
      await api(`/roadmap/${btn.dataset.voteId}/vote`, { method: 'POST' });
      loadRoadmap();
    } catch (err) { toast(err.message); }
  });

  $('feedbackForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await api('/feedback', {
        method: 'POST',
        body: JSON.stringify({
          category: $('fbCategory').value,
          message: $('fbMessage').value.trim(),
          showUsernamePublicly: $('fbCredit').checked,
          metadata: { platform: isIos ? 'iOS PWA' : (isDesktopMode() ? 'Desktop Web' : 'Mobile Web') },
        }),
      });
      $('fbMessage').value = '';
      toast('Thank you! Feedback sent.');
      loadRoadmap();
    } catch (err) { toast(err.message); }
  });

  // --- FULL SETTINGS SCREEN ---
  function renderSettings() {
    if ($('stUserTitle')) {
      $('stUserTitle').textContent = `${currentUser?.displayName || 'Account'}${currentUser?.username ? ` (@${currentUser.username})` : ''}`;
    }
    if ($('stUserSub')) {
      $('stUserSub').textContent = `${currentUser?.email || ''} · Friend Code: ${currentUser?.friendCode || '------'}`;
    }
    const style = String(currentUser?.notificationStyle || 'MALE').toUpperCase();
    document.querySelectorAll('[data-noti-style]').forEach((b) => {
      b.classList.toggle('active', b.dataset.notiStyle === style);
    });
    const weekNames = { 1: 'Monday', 7: 'Sunday', 6: 'Saturday' };
    if ($('stThemeSub')) $('stThemeSub').textContent = `${prefs.theme === 'light' ? 'Light' : 'Dark'} · ${hexCss(prefs.accentHex).toUpperCase()}`;
    if ($('stLayoutSub')) $('stLayoutSub').textContent = prefs.layout === 'AGENDA' ? 'Compact Agenda' : 'Grid (Heatmaps)';
    if ($('stWeekStartSub')) $('stWeekStartSub').textContent = weekNames[prefs.weekStartDay] || 'Monday';
    if ($('stToggleNotes')) $('stToggleNotes').checked = !!prefs.showNoteBtn;
    if ($('stArchiveSub')) {
      $('stArchiveSub').textContent = archivedHabits.length
        ? `${archivedHabits.length} archived habit${archivedHabits.length === 1 ? '' : 's'}`
        : 'No archived habits';
    }
    if ($('stCategoriesSub')) {
      $('stCategoriesSub').textContent = categories.length
        ? `${categories.length} categor${categories.length === 1 ? 'y' : 'ies'} · Synced with phone`
        : 'No categories yet · Tap to add';
    }
  }

  if ($('stRowCategories')) {
    $('stRowCategories').addEventListener('click', () => openCategoriesModal());
  }

  function openCategoriesModal() {
    let pickedCatColor = SWATCHES[0];

    function renderCatModal() {
      const listHtml = categories.length
        ? categories.map((cat) => `
          <div class="hd-cat-row">
            <span class="cat-dot" style="background:${hexCss(cat.colorHex)};width:12px;height:12px;"></span>
            <span style="flex:1;font-weight:700;font-size:14px;">${esc(cat.name)}</span>
            <button type="button" class="icon-btn-sm" data-edit-cat="${esc(cat.clientUuid)}" title="Edit">✎</button>
            <button type="button" class="icon-btn-sm" data-del-cat="${esc(cat.clientUuid)}" title="Delete" style="color:var(--danger);">✕</button>
          </div>
        `).join('')
        : '<div class="muted small" style="padding:8px 0;">No categories yet. Add one below (or sync from your Android app).</div>';

      openModal(`
        <div class="row-between" style="margin-bottom:8px;">
          <h3 style="margin:0;">Categories</h3>
          <button type="button" class="icon-btn-sm" id="catClose">✕</button>
        </div>
        <div id="catListWrap">${listHtml}</div>
        <form id="addCatForm" style="margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">
          <label style="margin-top:0;">New Category Name
            <input type="text" id="newCatName" required maxlength="60" placeholder="e.g. Sports, Study, Health" />
          </label>
          <label>Color
            ${renderColorPickerHtml('newCat', pickedCatColor)}
          </label>
          <button type="submit" class="btn btn-primary full">Add Category</button>
        </form>
      `);

      $('catClose').onclick = closeModal;
      wireColorPicker('newCat', (hexInt) => { pickedCatColor = hexInt; });

      $('addCatForm').onsubmit = async (e) => {
        e.preventDefault();
        const name = $('newCatName').value.trim();
        if (!name) return;
        const newCat = {
          clientUuid: (crypto.randomUUID ? crypto.randomUUID() : `cat-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`),
          name,
          colorHex: pickedCatColor,
          iconKey: 'category',
          sortOrder: categories.length,
          updatedAtMillis: Date.now(),
        };
        categories.push(newCat);
        persistLocalHabits();
        renderSettings();
        renderHabits();
        renderCatModal();
        try {
          await api('/sync/push', { method: 'POST', body: JSON.stringify({ categories: [newCat], habits: [], logs: [] }) });
          toast('Category added & synced!');
        } catch (err) { toast(err.message); }
      };

      $('modalSheet').querySelectorAll('[data-edit-cat]').forEach((btn) => {
        btn.onclick = () => {
          const cat = findCategory(btn.dataset.editCat);
          if (!cat) return;
          let ecColor = Number(cat.colorHex || SWATCHES[0]);
          openModal(`
            <h3 style="margin:0 0 8px;">Edit Category</h3>
            <form id="editCatForm">
              <label>Name
                <input type="text" id="ecName" required maxlength="60" value="${esc(cat.name)}" />
              </label>
              <label>Color
                ${renderColorPickerHtml('ec', ecColor)}
              </label>
              <div class="row-gap" style="margin-top:16px;">
                <button type="button" class="btn btn-ghost" style="flex:1;" id="ecBack">Back</button>
                <button type="submit" class="btn btn-primary" style="flex:1;margin:0;">Save</button>
              </div>
            </form>
          `);
          $('ecBack').onclick = renderCatModal;
          wireColorPicker('ec', (hexInt) => { ecColor = hexInt; });
          $('editCatForm').onsubmit = async (e) => {
            e.preventDefault();
            const updated = Object.assign({}, cat, {
              name: $('ecName').value.trim(),
              colorHex: ecColor,
              updatedAtMillis: Date.now(),
            });
            const i = categories.findIndex((c) => c.clientUuid === cat.clientUuid);
            if (i >= 0) categories[i] = updated;
            persistLocalHabits();
            renderSettings();
            renderHabits();
            renderCatModal();
            try {
              await api('/sync/push', { method: 'POST', body: JSON.stringify({ categories: [updated], habits: [], logs: [] }) });
              toast('Category updated!');
            } catch (err) { toast(err.message); }
          };
        };
      });

      $('modalSheet').querySelectorAll('[data-del-cat]').forEach((btn) => {
        btn.onclick = async () => {
          const cat = findCategory(btn.dataset.delCat);
          if (!cat || !confirm(`Delete category "${cat.name}"? Habits in it will become uncategorized.`)) return;
          categories = categories.filter((c) => c.clientUuid !== cat.clientUuid);
          habits.forEach((h) => { if (h.categoryClientUuid === cat.clientUuid) h.categoryClientUuid = null; });
          if (selectedCategoryUuid === cat.clientUuid) selectedCategoryUuid = null;
          persistLocalHabits();
          renderSettings();
          renderHabits();
          renderCatModal();
          try {
            await api('/sync/push', { method: 'POST', body: JSON.stringify({ deletedCategoryUuids: [cat.clientUuid], habits: [], logs: [] }) });
            toast('Category removed');
          } catch (err) { toast(err.message); }
        };
      });
    }

    renderCatModal();
  }

  $('btnSettings').addEventListener('click', () => switchTab('settings'));

  document.querySelectorAll('[data-noti-style]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const nextStyle = btn.dataset.notiStyle;
      try {
        const d = await api('/profile/me', {
          method: 'PATCH',
          body: JSON.stringify({ notificationStyle: nextStyle }),
        });
        if (d.user) saveSession(null, null, d.user);
        else if (currentUser) { currentUser.notificationStyle = nextStyle; saveSession(null, null, currentUser); }
        renderSettings();
        toast(`Notification style updated to ${nextStyle === 'FEMALE' ? 'Woman' : 'Man'}`);
      } catch (err) { toast(err.message); }
    });
  });

  if ($('stSyncBtn')) $('stSyncBtn').addEventListener('click', () => loadHabitsFromServer(true));
  if ($('stLogoutBtn')) $('stLogoutBtn').addEventListener('click', () => { clearSession(); showAuth(); });
  if ($('stRowRoadmap')) $('stRowRoadmap').addEventListener('click', () => switchTab('roadmap'));

  if ($('stToggleNotes')) {
    $('stToggleNotes').addEventListener('change', (e) => {
      prefs.showNoteBtn = e.target.checked;
      savePrefs();
      renderHabits();
    });
  }

  if ($('stRowTheme')) {
    $('stRowTheme').addEventListener('click', () => {
      let chosenTheme = prefs.theme === 'dark' ? 'obsidian' : (prefs.theme || 'obsidian');
      let chosenAccent = prefs.accentHex;
      openModal(`
        <h3 style="margin:0 0 6px;">Studio Theme &amp; Accent</h3>
        <div class="muted small">6 curated atmospheres synced with DayMark Android</div>
        <div class="theme-preset-grid" id="thPresetGrid">
          ${STUDIO_THEMES.map((t) => `
            <button type="button" class="theme-preset-card ${chosenTheme === t.id ? 'active' : ''}" data-th="${t.id}">
              <span class="theme-preset-swatch" style="background:${t.bg};--swatch-surface:${t.surf};"></span>
              <span class="theme-preset-meta"><strong>${t.label}</strong><small>${t.sub}</small></span>
            </button>
          `).join('')}
        </div>
        <label style="margin-top:16px;">Accent Color
          <div class="swatch-row" id="thSwatches">
            ${SWATCHES.map((hex) => `<button type="button" class="swatch ${hex === chosenAccent ? 'active' : ''}" data-hex="${hex}" style="background:${hexCss(hex)}"></button>`).join('')}
          </div>
        </label>
        <div class="row-gap" style="margin-top:18px;">
          <button type="button" class="btn btn-ghost" style="flex:1;" id="thCancel">Cancel</button>
          <button type="button" class="btn btn-primary" style="flex:1;margin:0;" id="thSave">Apply</button>
        </div>
      `);
      $('thPresetGrid').addEventListener('click', (e) => {
        const b = e.target.closest('[data-th]');
        if (!b) return;
        chosenTheme = b.dataset.th;
        $('thPresetGrid').querySelectorAll('[data-th]').forEach((x) => x.classList.toggle('active', x === b));
      });
      $('thSwatches').addEventListener('click', (e) => {
        const s = e.target.closest('.swatch');
        if (!s) return;
        chosenAccent = Number(s.dataset.hex);
        $('thSwatches').querySelectorAll('.swatch').forEach((x) => x.classList.toggle('active', x === s));
      });
      $('thCancel').onclick = closeModal;
      $('thSave').onclick = () => {
        prefs.theme = chosenTheme;
        prefs.accentHex = chosenAccent;
        savePrefs();
        renderSettings();
        renderHabits();
        closeModal();
        toast('Studio theme applied');
      };
    });
  }

  if ($('stRowLayout')) {
    $('stRowLayout').addEventListener('click', () => {
      openModal(`
        <h3 style="margin:0 0 10px;">Dashboard Layout</h3>
        <div class="card-stack">
          <button type="button" class="btn ${prefs.layout !== 'AGENDA' ? 'btn-primary' : 'btn-ghost'} full" style="margin:0;" id="layGrid">Grid View (52-Week Heatmaps)</button>
          <button type="button" class="btn ${prefs.layout === 'AGENDA' ? 'btn-primary' : 'btn-ghost'} full" style="margin:0;" id="layAgenda">Compact Agenda View</button>
          <button type="button" class="btn btn-ghost full" id="layClose">Close</button>
        </div>
      `);
      $('layGrid').onclick = () => { prefs.layout = 'GRID'; savePrefs(); renderSettings(); renderHabits(); closeModal(); };
      $('layAgenda').onclick = () => { prefs.layout = 'AGENDA'; savePrefs(); renderSettings(); renderHabits(); closeModal(); };
      $('layClose').onclick = closeModal;
    });
  }

  if ($('stRowWeekStart')) {
    $('stRowWeekStart').addEventListener('click', () => {
      openModal(`
        <h3 style="margin:0 0 10px;">Week Starts On</h3>
        <div class="card-stack">
          <button type="button" class="btn ${prefs.weekStartDay === 1 ? 'btn-primary' : 'btn-ghost'} full" style="margin:0;" data-ws="1">Monday</button>
          <button type="button" class="btn ${prefs.weekStartDay === 7 ? 'btn-primary' : 'btn-ghost'} full" style="margin:0;" data-ws="7">Sunday</button>
          <button type="button" class="btn ${prefs.weekStartDay === 6 ? 'btn-primary' : 'btn-ghost'} full" style="margin:0;" data-ws="6">Saturday</button>
        </div>
      `);
      $('modalSheet').querySelectorAll('[data-ws]').forEach((b) => {
        b.onclick = () => {
          prefs.weekStartDay = Number(b.dataset.ws);
          savePrefs();
          renderSettings();
          renderHabits();
          closeModal();
        };
      });
    });
  }

  if ($('stRowArchive')) {
    $('stRowArchive').addEventListener('click', () => {
      const listHtml = archivedHabits.length
        ? archivedHabits.map((h) => `
          <div class="lb-row">
            <span>${esc(h.title)}</span>
            <button type="button" class="btn btn-primary btn-sm" data-unarch="${esc(h.clientUuid)}">Restore</button>
          </div>
        `).join('')
        : '<div class="muted small" style="padding:12px 0;">You have no archived habits.</div>';
      openModal(`
        <div class="row-between">
          <h3 style="margin:0;">Archived Habits</h3>
          <button class="icon-btn-sm" id="archClose">✕</button>
        </div>
        <div style="margin-top:10px;">${listHtml}</div>
      `);
      $('archClose').onclick = closeModal;
      $('modalSheet').querySelectorAll('[data-unarch]').forEach((btn) => {
        btn.onclick = async () => {
          const uuid = btn.dataset.unarch;
          const idx = archivedHabits.findIndex((h) => h.clientUuid === uuid);
          if (idx < 0) return;
          const restored = Object.assign({}, archivedHabits[idx], { isArchived: false, updatedAtMillis: Date.now() });
          archivedHabits.splice(idx, 1);
          habits.unshift(restored);
          persistLocalHabits();
          renderSettings();
          renderHabits();
          closeModal();
          try {
            await api('/sync/push', { method: 'POST', body: JSON.stringify({ habits: [restored], logs: [], deletedHabitUuids: [] }) });
            toast('Habit restored!');
          } catch (err) { toast(err.message); }
        };
      });
    });
  }

  function downloadFile(filename, content, mime) {
    const blob = new Blob([content], { type: mime });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  if ($('stRowExportJson')) {
    $('stRowExportJson').addEventListener('click', () => {
      const notes = {};
      for (let i = 0; i < localStorage.length; i++) {
        const k = localStorage.key(i);
        if (k && k.startsWith('dm_note_')) notes[k] = localStorage.getItem(k);
      }
      const payload = {
        exportedAt: new Date().toISOString(),
        user: currentUser ? { displayName: currentUser.displayName, username: currentUser.username } : null,
        categories,
        habits: [...habits, ...archivedHabits],
        logs,
        localNotes: notes,
      };
      downloadFile(`daymark-backup-${new Date().toISOString().slice(0, 10)}.json`, JSON.stringify(payload, null, 2), 'application/json');
      toast('JSON backup downloaded!');
    });
  }

  if ($('stRowExportCsv')) {
    $('stRowExportCsv').addEventListener('click', () => {
      const byUuid = new Map([...habits, ...archivedHabits].map((h) => [h.clientUuid, h.title]));
      const rows = [['Date', 'Habit', 'Completed', 'Count']];
      for (const l of logs) {
        const dt = epochToUtcDate(Number(l.epochDay)).toISOString().slice(0, 10);
        const title = String(byUuid.get(l.habitClientUuid) || l.habitClientUuid).replace(/"/g, '""');
        rows.push([dt, `"${title}"`, l.isCompleted ? 'true' : 'false', String(l.completedCount || 0)]);
      }
      downloadFile(`daymark-logs-${new Date().toISOString().slice(0, 10)}.csv`, rows.map((r) => r.join(',')).join('\n'), 'text/csv');
      toast('CSV exported!');
    });
  }

  if ($('stRowDeleteAccount')) {
    $('stRowDeleteAccount').addEventListener('click', () => {
      openModal(`
        <h3 style="margin:0 0 6px;color:var(--danger);">Delete Account Permanently?</h3>
        <p class="muted small" style="margin:0 0 14px;">This permanently deletes your DayMark account, synced habits, friends, and challenge records from our servers. This cannot be undone.</p>
        <div class="row-gap">
          <button type="button" class="btn btn-ghost" style="flex:1;" id="delCancel">Cancel</button>
          <button type="button" class="btn btn-danger" style="flex:1;" id="delConfirm">Delete Forever</button>
        </div>
      `);
      $('delCancel').onclick = closeModal;
      $('delConfirm').onclick = async () => {
        try {
          await api('/profile/me', { method: 'DELETE' });
          clearSession();
          closeModal();
          showAuth();
          toast('Account deleted.');
        } catch (err) { toast(err.message); }
      };
    });
  }

  // --- FOCUS POMODORO STUDIO + OFFLINE WEB AUDIO SOUNDSCAPE ---
  const focusStudio = {
    remainingSec: 25 * 60,
    running: false,
    intervalId: null,
    audioCtx: null,
    audioNode: null,
    soundMode: 'off',
    stopAudio() {
      try { if (this.audioNode) this.audioNode.disconnect(); } catch {}
      try { if (this.audioCtx) this.audioCtx.close(); } catch {}
      this.audioNode = null;
      this.audioCtx = null;
    },
    startAudio(mode) {
      this.stopAudio();
      if (!mode || mode === 'off' || !this.running) return;
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return;
      try {
        const ctx = new AudioCtx();
        const gain = ctx.createGain();
        gain.gain.value = 0.14;
        gain.connect(ctx.destination);
        if (mode === 'hum') {
          const o1 = ctx.createOscillator();
          const o2 = ctx.createOscillator();
          o1.frequency.value = 160;
          o2.frequency.value = 200;
          o1.connect(gain);
          o2.connect(gain);
          o1.start();
          o2.start();
          this.audioNode = gain;
        } else {
          const bufLen = ctx.sampleRate * 2;
          const buffer = ctx.createBuffer(1, bufLen, ctx.sampleRate);
          const data = buffer.getChannelData(0);
          let last = 0;
          for (let i = 0; i < bufLen; i++) {
            const w = Math.random() * 2 - 1;
            if (mode === 'brown') {
              last = Math.max(-1, Math.min(1, last + 0.028 * w));
              data[i] = last * 0.65;
            } else {
              last = last * 0.72 + w * 0.28;
              data[i] = last * 0.45;
            }
          }
          const src = ctx.createBufferSource();
          src.buffer = buffer;
          src.loop = true;
          src.connect(gain);
          src.start();
          this.audioNode = gain;
        }
        this.audioCtx = ctx;
      } catch { /* ignore autoplay restriction */ }
    },
    render() {
      const m = String(Math.floor(this.remainingSec / 60)).padStart(2, '0');
      const s = String(this.remainingSec % 60).padStart(2, '0');
      if ($('focusMiniTime')) $('focusMiniTime').textContent = `${m}:${s}`;
      if ($('focusPlayPauseBtn')) $('focusPlayPauseBtn').textContent = this.running ? 'Pause' : 'Start';
      if ($('focusPulseDot')) $('focusPulseDot').classList.toggle('live', this.running);
    },
    open(title = 'Focus Studio', mins = 25) {
      if (!this.running && this.remainingSec <= 0) this.remainingSec = mins * 60;
      if ($('focusMiniTitle')) $('focusMiniTitle').textContent = title;
      if ($('focusMiniBar')) $('focusMiniBar').classList.remove('hidden');
      this.render();
    },
    toggle() {
      if (this.running) {
        this.running = false;
        clearInterval(this.intervalId);
        this.intervalId = null;
        this.stopAudio();
      } else {
        if (this.remainingSec <= 0) this.remainingSec = 25 * 60;
        this.running = true;
        this.startAudio(this.soundMode);
        this.intervalId = setInterval(() => {
          this.remainingSec = Math.max(0, this.remainingSec - 1);
          this.render();
          if (this.remainingSec === 0) {
            this.running = false;
            clearInterval(this.intervalId);
            this.intervalId = null;
            this.stopAudio();
            this.render();
            toast('Focus session complete!');
            if (typeof Notification !== 'undefined' && Notification.permission === 'granted') {
              new Notification('DayMark Focus Complete', { body: 'Awesome focus block! Time to check in.' });
            }
          }
        }, 1000);
      }
      this.render();
    },
    stopAndClose() {
      this.running = false;
      clearInterval(this.intervalId);
      this.intervalId = null;
      this.stopAudio();
      this.remainingSec = 25 * 60;
      if ($('focusMiniBar')) $('focusMiniBar').classList.add('hidden');
      this.render();
    }
  };

  if ($('btnFocusTop')) $('btnFocusTop').addEventListener('click', () => focusStudio.open('Focus Studio', 25));
  if ($('focusPlayPauseBtn')) $('focusPlayPauseBtn').addEventListener('click', () => focusStudio.toggle());
  if ($('focusPlus5Btn')) $('focusPlus5Btn').addEventListener('click', () => { focusStudio.remainingSec += 300; focusStudio.render(); });
  if ($('focusStopBtn')) $('focusStopBtn').addEventListener('click', () => focusStudio.stopAndClose());
  if ($('focusSoundSelect')) {
    $('focusSoundSelect').addEventListener('change', (e) => {
      focusStudio.soundMode = e.target.value;
      if (focusStudio.running) focusStudio.startAudio(focusStudio.soundMode);
    });
  }

  // --- CTRL+K / CMD+K COMMAND PALETTE ---
  let cmdSelectedIdx = 0;
  let cmdFiltered = [];

  function buildCommandItems(query) {
    const q = String(query || '').trim().toLowerCase();
    const actions = [];
    for (const h of habits) {
      actions.push({
        title: `Toggle: ${h.title}`,
        tag: 'Habit',
        color: hexCss(h.colorHex),
        run: () => {
          const btn = document.querySelector(`.habit-card[data-uuid="${CSS.escape(h.clientUuid)}"] .check-btn`);
          if (btn) btn.click();
          else toast(`Open Habits tab to check in "${h.title}"`);
        }
      });
    }
    actions.push(
      { title: 'New Habit', tag: 'Create', color: 'var(--accent)', run: () => $('btnSidebarAdd')?.click() || $('btnBottomAdd')?.click() },
      { title: 'Start 25m Focus Studio Pomodoro', tag: 'Focus', color: '#4fc3f7', run: () => { focusStudio.open('Deep Focus', 25); if (!focusStudio.running) focusStudio.toggle(); } },
      { title: 'Sync All Devices Now', tag: 'Sync', color: '#4ade80', run: () => $('btnSync')?.click() },
      { title: 'Go to Habits', tag: 'Tab', color: 'var(--accent)', run: () => document.querySelector('[data-tab="habits"]')?.click() },
      { title: 'Go to Timeline', tag: 'Tab', color: 'var(--accent)', run: () => document.querySelector('[data-tab="timeline"]')?.click() },
      { title: 'Go to Friends', tag: 'Tab', color: 'var(--accent)', run: () => document.querySelector('[data-tab="friends"]')?.click() },
      { title: 'Go to Challenges', tag: 'Tab', color: 'var(--accent)', run: () => document.querySelector('[data-tab="challenges"]')?.click() },
      { title: 'Go to Settings', tag: 'Tab', color: 'var(--accent)', run: () => $('btnSettings')?.click() }
    );
    for (const th of STUDIO_THEMES) {
      actions.push({
        title: `Theme: ${th.label}`,
        tag: 'Atmosphere',
        color: th.bg === '#f6f4ef' ? '#e5e0d4' : th.surf,
        run: () => {
          prefs.theme = th.id;
          savePrefs();
          renderSettings();
          toast(`Theme: ${th.label}`);
        }
      });
    }
    return q ? actions.filter((a) => a.title.toLowerCase().includes(q) || a.tag.toLowerCase().includes(q)) : actions.slice(0, 14);
  }

  function renderCmdList() {
    const list = $('cmdList');
    if (!list) return;
    if (!cmdFiltered.length) {
      list.innerHTML = '<div class="muted small" style="padding:16px;text-align:center;">No matching commands</div>';
      return;
    }
    cmdSelectedIdx = Math.max(0, Math.min(cmdSelectedIdx, cmdFiltered.length - 1));
    list.innerHTML = cmdFiltered.map((item, idx) => `
      <button type="button" class="cmd-item ${idx === cmdSelectedIdx ? 'selected' : ''}" data-cmd-idx="${idx}">
        <span class="cmd-item-left">
          <span class="cmd-dot" style="background:${item.color};"></span>
          <span class="cmd-item-title">${esc(item.title)}</span>
        </span>
        <span class="cmd-item-tag">${esc(item.tag)}</span>
      </button>
    `).join('');
  }

  function openCmdPalette() {
    if (!$('cmdPaletteBackdrop')) return;
    $('cmdPaletteBackdrop').classList.remove('hidden');
    if ($('cmdSearchInput')) {
      $('cmdSearchInput').value = '';
      $('cmdSearchInput').focus();
    }
    cmdSelectedIdx = 0;
    cmdFiltered = buildCommandItems('');
    renderCmdList();
  }

  function closeCmdPalette() {
    if ($('cmdPaletteBackdrop')) $('cmdPaletteBackdrop').classList.add('hidden');
  }

  if ($('btnSidebarCmd')) $('btnSidebarCmd').addEventListener('click', openCmdPalette);
  if ($('btnCmdTop')) $('btnCmdTop').addEventListener('click', openCmdPalette);
  if ($('cmdPaletteBackdrop')) {
    $('cmdPaletteBackdrop').addEventListener('click', (e) => {
      if (e.target === $('cmdPaletteBackdrop')) closeCmdPalette();
    });
  }
  if ($('cmdSearchInput')) {
    $('cmdSearchInput').addEventListener('input', (e) => {
      cmdSelectedIdx = 0;
      cmdFiltered = buildCommandItems(e.target.value);
      renderCmdList();
    });
    $('cmdSearchInput').addEventListener('keydown', (e) => {
      if (e.key === 'ArrowDown') {
        e.preventDefault();
        cmdSelectedIdx = (cmdSelectedIdx + 1) % Math.max(1, cmdFiltered.length);
        renderCmdList();
      } else if (e.key === 'ArrowUp') {
        e.preventDefault();
        cmdSelectedIdx = (cmdSelectedIdx - 1 + Math.max(1, cmdFiltered.length)) % Math.max(1, cmdFiltered.length);
        renderCmdList();
      } else if (e.key === 'Enter' && cmdFiltered[cmdSelectedIdx]) {
        e.preventDefault();
        const chosen = cmdFiltered[cmdSelectedIdx];
        closeCmdPalette();
        chosen.run();
      } else if (e.key === 'Escape') {
        e.preventDefault();
        closeCmdPalette();
      }
    });
  }
  if ($('cmdList')) {
    $('cmdList').addEventListener('click', (e) => {
      const btn = e.target.closest('[data-cmd-idx]');
      if (!btn) return;
      const item = cmdFiltered[Number(btn.dataset.cmdIdx)];
      if (item) {
        closeCmdPalette();
        item.run();
      }
    });
  }

  window.addEventListener('keydown', (e) => {
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
      e.preventDefault();
      if ($('cmdPaletteBackdrop')?.classList.contains('hidden')) openCmdPalette();
      else closeCmdPalette();
    } else if (e.key === 'Escape' && !$('cmdPaletteBackdrop')?.classList.contains('hidden')) {
      closeCmdPalette();
    }
  });

  // --- BOOTSTRAP ---
  (async function init() {
    const token = localStorage.getItem(ACCESS_KEY);
    if (!token) return showAuth();
    try {
      const d = await api('/profile/me');
      saveSession(null, null, d.user);
      if (d.user?.profileCompleted) showApp();
      else showSetup();
    } catch {
      showAuth();
    }
  })();
})();
