(() => {
  const API_BASE = '../api';
  const ACCESS_KEY = 'dm_pwa_access';
  const REFRESH_KEY = 'dm_pwa_refresh';
  const USER_KEY = 'dm_pwa_user';
  const HABITS_KEY = 'dm_pwa_habits';
  const LOGS_KEY = 'dm_pwa_logs';
  const SWATCHES = [0xFFFFD600, 0xFF34D399, 0xFF60A5FA, 0xFFF472B6, 0xFFA78BFA, 0xFFFB923C, 0xFFF87171, 0xFF2DD4BF];

  let authMode = 'login';
  let activeTab = 'habits';
  let currentUser = null;
  let habits = [];
  let logs = [];
  let friendsCache = [];
  let pendingJoinCode = null;
  let toastTimer = null;

  const $ = (id) => document.getElementById(id);

  function esc(str) {
    return String(str ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  function hexCss(colorHex) {
    const n = Number(colorHex || 0xFFFFD600) >>> 0;
    return '#' + (n & 0xFFFFFF).toString(16).padStart(6, '0');
  }

  function todayEpoch() {
    const d = new Date();
    const utc = Date.UTC(d.getFullYear(), d.getMonth(), d.getDate());
    return Math.floor(utc / 86400000);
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

  // Register Service Worker + iOS Safari install tip
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
  const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent);
  const isStandalone = window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;
  if (isIos && !isStandalone && !localStorage.getItem('dm_ios_banner_dismissed')) {
    $('iosInstallBanner').classList.remove('hidden');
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

  function showApp() {
    $('authView').classList.add('hidden');
    $('setupView').classList.add('hidden');
    $('appShell').classList.remove('hidden');
    const now = new Date();
    $('topbarSub').textContent = now.toLocaleDateString(undefined, { weekday: 'short', month: 'short', day: 'numeric' });
    loadHabitsFromServer();
    if (pendingJoinCode) {
      const code = pendingJoinCode;
      pendingJoinCode = null;
      joinChallengeCode(code);
    }
  }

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
    document.querySelectorAll('.bnav-item').forEach((b) => b.classList.toggle('active', b.dataset.tab === tab));
    document.querySelectorAll('.tab-view').forEach((v) => v.classList.toggle('hidden', v.id !== `tab-${tab}`));
    const titles = { habits: 'Today', challenges: 'Challenges', friends: 'Friends', roadmap: 'Roadmap' };
    $('topbarTitle').textContent = titles[tab] || 'DayMark';
    if (tab === 'habits') renderHabits();
    if (tab === 'challenges') loadChallenges();
    if (tab === 'friends') loadFriends();
    if (tab === 'roadmap') loadRoadmap();
  }
  document.querySelectorAll('.bnav-item').forEach((b) => b.addEventListener('click', () => switchTab(b.dataset.tab)));
  $('btnRoadmapTop').addEventListener('click', () => switchTab('roadmap'));
  $('btnSync').addEventListener('click', () => {
    loadHabitsFromServer(true);
    if (activeTab === 'challenges') loadChallenges();
    if (activeTab === 'friends') loadFriends();
  });

  // --- HABITS ---
  function persistLocalHabits() {
    localStorage.setItem(HABITS_KEY, JSON.stringify(habits));
    localStorage.setItem(LOGS_KEY, JSON.stringify(logs));
  }

  async function loadHabitsFromServer(showMsg = false) {
    try {
      habits = JSON.parse(localStorage.getItem(HABITS_KEY) || '[]');
      logs = JSON.parse(localStorage.getItem(LOGS_KEY) || '[]');
      renderHabits();
    } catch { /* ignore */ }
    try {
      const d = await api('/sync/pull?since=0');
      habits = (d.habits || []).filter((h) => !h.isArchived);
      logs = d.logs || [];
      persistLocalHabits();
      renderHabits();
      if (showMsg) toast('Synced!');
    } catch (err) {
      if (showMsg) toast(err.message);
    }
  }

  function calcStreak(habitUuid) {
    const done = new Set(logs.filter((l) => l.habitClientUuid === habitUuid && l.isCompleted).map((l) => Number(l.epochDay)));
    const t = todayEpoch();
    let cur = done.has(t) ? t : t - 1;
    let s = 0;
    while (done.has(cur)) { s++; cur--; }
    return s;
  }

  function buildHeatmapHtml(habitUuid, colorCss) {
    const doneSet = new Set(logs.filter((l) => l.habitClientUuid === habitUuid && l.isCompleted).map((l) => Number(l.epochDay)));
    const t = todayEpoch();
    const now = new Date();
    const year = now.getFullYear();
    const jan1 = new Date(Date.UTC(year, 0, 1));
    const dec31 = new Date(Date.UTC(year, 11, 31));
    const startUtc = new Date(jan1.getTime() - jan1.getUTCDay() * 86400000);
    const endUtc = new Date(dec31.getTime() + (6 - dec31.getUTCDay()) * 86400000);
    const weeks = Math.round((endUtc - startUtc) / (7 * 86400000)) + 1;
    const startEpoch = Math.floor(startUtc.getTime() / 86400000);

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
        const isDone = doneSet.has(ep);
        const isFuture = ep > t;
        const bg = isDone ? colorCss : (isFuture ? 'rgba(255,255,255,0.04)' : 'rgba(255,255,255,0.12)');
        const ring = ep === t && !isDone ? `outline:1px solid ${colorCss};` : '';
        cellsHtml += `<span class="hm-cell" style="background:${bg};${ring}"></span>`;
      }
    }
    return `<div class="hm-scroll"><div class="hm-months" style="width:${weeks * 12.5}px">${monthsHtml}</div><div class="hm-grid" style="width:${weeks * 12.5}px">${cellsHtml}</div></div>`;
  }

  function renderHabits() {
    const t = todayEpoch();
    if (!habits.length) {
      $('habitsList').innerHTML = `<div class="card" style="text-align:center;padding:28px;">
        <div style="font-size:32px;margin-bottom:8px;">✨</div>
        <strong>No habits yet</strong>
        <p class="muted small">Tap <strong>+ Habit</strong> above to start tracking your year.</p>
      </div>`;
      return;
    }
    $('habitsList').innerHTML = habits.map((h) => {
      const c = hexCss(h.colorHex);
      const done = logs.some((l) => l.habitClientUuid === h.clientUuid && Number(l.epochDay) === t && l.isCompleted);
      const streak = calcStreak(h.clientUuid);
      const note = localStorage.getItem(`dm_note_${h.clientUuid}_${t}`) || '';
      return `<div class="card">
        <div class="habit-head">
          <div class="habit-dot" style="background:${c}24;color:${c};">★</div>
          <div class="habit-info">
            <div class="habit-title">${esc(h.title)}</div>
            <div class="habit-meta">🔥 ${streak}d streak · ${esc(h.type || 'BUILD')}${note ? ' · 📝 Note saved locally' : ''}</div>
          </div>
          <button class="icon-btn-sm" data-note-uuid="${esc(h.clientUuid)}" data-note-title="${esc(h.title)}" title="Private local note">📝</button>
          <button class="check-btn ${done ? 'done' : ''}" style="${done ? `background:${c};` : ''}" data-toggle-habit="${esc(h.clientUuid)}">${done ? '✓' : ''}</button>
        </div>
        ${buildHeatmapHtml(h.clientUuid, c)}
      </div>`;
    }).join('');
  }

  $('habitsList').addEventListener('click', async (e) => {
    const tBtn = e.target.closest('[data-toggle-habit]');
    if (tBtn) {
      const uuid = tBtn.dataset.toggleHabit;
      const t = todayEpoch();
      const idx = logs.findIndex((l) => l.habitClientUuid === uuid && Number(l.epochDay) === t);
      const nowDone = !(idx >= 0 && logs[idx].isCompleted);
      const updated = {
        habitClientUuid: uuid,
        epochDay: t,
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
      const uuid = nBtn.dataset.noteUuid;
      const t = todayEpoch();
      const key = `dm_note_${uuid}_${t}`;
      const existing = localStorage.getItem(key) || '';
      openModal(`
        <h3 style="margin:0 0 4px;">Private Note · ${esc(nBtn.dataset.noteTitle)}</h3>
        <p class="muted small" style="margin:0 0 10px;">Stored 100% locally on your device — never uploaded to any server.</p>
        <textarea id="localNoteInput" rows="4" style="width:100%;" placeholder="Write your daily note...">${esc(existing)}</textarea>
        <div class="row-gap" style="margin-top:12px;">
          <button class="btn btn-ghost" style="flex:1" id="mCancel">Cancel</button>
          <button class="btn btn-primary" style="flex:1;margin:0;" id="mSaveNote">Save Locally</button>
        </div>
      `);
      $('mCancel').onclick = closeModal;
      $('mSaveNote').onclick = () => {
        localStorage.setItem(key, $('localNoteInput').value.trim());
        closeModal();
        renderHabits();
        toast('Note saved on this device');
      };
    }
  });

  $('btnNewHabit').addEventListener('click', () => {
    let pickedColor = SWATCHES[0];
    openModal(`
      <h3 style="margin:0 0 8px;">New Habit</h3>
      <form id="newHabitForm">
        <label>Habit Title
          <input type="text" id="nhTitle" required maxlength="120" placeholder="e.g. Morning Workout, Read 20 Pages" />
        </label>
        <label>Type
          <select id="nhType">
            <option value="BUILD">Build a Habit</option>
            <option value="QUIT">Quit a Bad Habit</option>
          </select>
        </label>
        <label>Accent Color
          <div class="swatch-row" id="nhSwatches">
            ${SWATCHES.map((hex, i) => `<button type="button" class="swatch ${i === 0 ? 'active' : ''}" data-hex="${hex}" style="background:${hexCss(hex)}"></button>`).join('')}
          </div>
        </label>
        <div class="row-gap" style="margin-top:16px;">
          <button type="button" class="btn btn-ghost" style="flex:1" id="mCancel">Cancel</button>
          <button type="submit" class="btn btn-primary" style="flex:1;margin:0;">Create</button>
        </div>
      </form>
    `);
    $('mCancel').onclick = closeModal;
    $('nhSwatches').addEventListener('click', (e) => {
      const s = e.target.closest('.swatch');
      if (!s) return;
      pickedColor = Number(s.dataset.hex);
      $('nhSwatches').querySelectorAll('.swatch').forEach((b) => b.classList.toggle('active', b === s));
    });
    $('newHabitForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      const title = $('nhTitle').value.trim();
      if (!title) return;
      const newH = {
        clientUuid: (crypto.randomUUID ? crypto.randomUUID() : `web-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`),
        title,
        description: '',
        colorHex: pickedColor,
        iconKey: 'star',
        type: $('nhType').value,
        frequencyType: 'EVERYDAY',
        frequencyDaysCsv: '',
        targetDaysPerPeriod: 3,
        periodUnit: 'WEEK',
        trackingType: 'TICK',
        targetCount: 1,
        countUnit: '',
        checklistItemsJson: '[]',
        timerTargetMinutes: 15,
        timeOfDay: 'ANYTIME',
        isArchived: false,
        createdDateEpochDay: todayEpoch(),
        updatedAtMillis: Date.now(),
      };
      habits.unshift(newH);
      persistLocalHabits();
      closeModal();
      renderHabits();
      try {
        await api('/sync/push', { method: 'POST', body: JSON.stringify({ habits: [newH], logs: [], deletedHabitUuids: [] }) });
        toast('Habit created & synced!');
      } catch (err) {
        toast(err.message);
      }
    });
  });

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
        $('challengesList').innerHTML = '<div class="card muted small" style="text-align:center;padding:24px;">No challenges yet. Tap <strong>+ New</strong> or <strong>Join Code</strong> to race your friends!</div>';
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

  async function openChallengeDetail(cid) {
    openModal('<div class="muted small">Loading challenge...</div>');
    try {
      const det = await api(`/challenges/${cid}`);
      const c = det.challenge;
      const me = det.myProgress;
      const isCreator = Number(c.creatorId) === Number(currentUser?.id);
      const isSuspended = !!(me && me.suspendedUntil);
      const isClosed = !c.isCheckinOpenNow;
      const isAppUsage = String(c.trackingType || '').toUpperCase() === 'APP_USAGE';
      const canAct = c.status === 'ACTIVE' && !isSuspended && !isClosed && !isAppUsage;

      let statusBanner = '';
      if (isSuspended) {
        statusBanner = `<div class="banner-danger">You're suspended from this challenge until ${esc(new Date(me.suspendedUntil).toLocaleString())}${me.suspensionReason ? ' · ' + esc(me.suspensionReason) : ''}</div>`;
      } else if (isAppUsage && c.status === 'ACTIVE') {
        statusBanner = `<div class="banner-warn">📱 Phone Usage mode is tracked automatically from your Android device — manual check-ins are disabled.</div>`;
      } else if (isClosed && c.status === 'ACTIVE') {
        statusBanner = `<div class="banner-warn">Check-ins are closed right now. Open ${esc(c.checkinWindowLabel)} (${esc(c.timezone)}).</div>`;
      }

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
            <div class="muted small">${esc(c.trackingType)} · ${esc(c.checkinWindowLabel)} (${esc(c.timezone)})</div>
          </div>
          <button class="icon-btn-sm" id="cdClose">✕</button>
        </div>
        ${c.description ? `<p class="muted small" style="margin:8px 0 0;">${esc(c.description)}</p>` : ''}
        ${statusBanner}
        <div style="margin-top:14px;">
          ${c.status === 'ACTIVE' ? (isAppUsage ? '' : `
            <button id="cdToggleCheck" class="btn ${me?.todayCompleted ? 'btn-ghost' : 'btn-primary'} full" ${canAct ? '' : 'disabled'}>
              ${me?.todayCompleted ? '✓ Done Today · Tap to Undo' : 'Check In & Claim Speed Points'}
            </button>`) : '<div class="pill pill-gold" style="margin-top:8px;">Challenge Finished</div>'}
        </div>
        <div class="row-gap" style="margin-top:10px;">
          <button id="cdShare" class="btn btn-ghost btn-sm" style="flex:1;">Share Invite Link</button>
          ${isCreator && c.status === 'ACTIVE' ? '<button id="cdEdit" class="btn btn-ghost btn-sm">Edit</button>' : ''}
          <button id="cdDelete" class="btn btn-danger btn-sm">${isCreator ? 'Delete' : 'Leave'}</button>
        </div>
        <div class="section-label" style="margin-top:16px;">Leaderboard</div>
        ${lbHtml}
      `);

      $('cdClose').onclick = closeModal;
      if ($('cdToggleCheck')) {
        $('cdToggleCheck').onclick = async () => {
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
          } catch (err) { toast(err.message); }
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
      openModal(`<div class="banner-danger">${esc(err.message)}</div><button class="btn btn-ghost full" style="margin-top:12px;" id="mCloseErr">Close</button>`);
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

  function openEditChallengeModal(c) {
    openModal(`
      <h3 style="margin:0 0 8px;">Edit Challenge</h3>
      <form id="editChForm">
        <label>Title <input type="text" id="ecTitle" required maxlength="160" value="${esc(c.title)}" /></label>
        <label>Description <input type="text" id="ecDesc" maxlength="500" value="${esc(c.description || '')}" /></label>
        <div class="row-gap">
          <label style="flex:1;">Opens At (blank = all day) <input type="time" id="ecOpen" value="${minsToTimeInput(c.checkinOpenMinute)}" /></label>
          <label style="flex:1;">Closes At (optional) <input type="time" id="ecClose" value="${minsToTimeInput(c.checkinCloseMinute)}" /></label>
        </div>
        <div class="row-gap" style="margin-top:16px;">
          <button type="button" class="btn btn-ghost" style="flex:1;" id="ecCancel">Cancel</button>
          <button type="submit" class="btn btn-primary" style="flex:1;margin:0;">Save</button>
        </div>
      </form>
    `);
    $('ecCancel').onclick = () => openChallengeDetail(c.id);
    $('editChForm').onsubmit = async (e) => {
      e.preventDefault();
      try {
        await api(`/challenges/${c.id}`, {
          method: 'PATCH',
          body: JSON.stringify({
            title: $('ecTitle').value.trim(),
            description: $('ecDesc').value.trim(),
            checkinOpenMinute: timeInputToMins($('ecOpen').value),
            checkinCloseMinute: timeInputToMins($('ecClose').value),
          }),
        });
        toast('Challenge updated!');
        openChallengeDetail(c.id);
        loadChallenges();
      } catch (err) { toast(err.message); }
    };
  }

  $('btnNewChallenge').addEventListener('click', () => {
    openModal(`
      <h3 style="margin:0 0 8px;">New Challenge</h3>
      <form id="newChForm">
        <label>Challenge Title <input type="text" id="ncTitle" required maxlength="160" placeholder="e.g. 14-Day Wake Up Before 7" /></label>
        <label>Description (optional) <input type="text" id="ncDesc" maxlength="500" /></label>
        <div class="row-gap">
          <label style="flex:1;">Duration
            <select id="ncDur"><option value="ONGOING">Ongoing</option><option value="FIXED">Fixed Days</option></select>
          </label>
          <label style="flex:1;">Days (if Fixed) <input type="number" id="ncDays" value="14" min="1" max="365" /></label>
        </div>
        <div class="row-gap">
          <label style="flex:1;">Check-ins Open At (opt.) <input type="time" id="ncOpen" /></label>
          <label style="flex:1;">Close At (opt.) <input type="time" id="ncClose" /></label>
        </div>
        <div class="row-gap" style="margin-top:16px;">
          <button type="button" class="btn btn-ghost" style="flex:1;" id="ncCancel">Cancel</button>
          <button type="submit" class="btn btn-primary" style="flex:1;margin:0;">Launch</button>
        </div>
      </form>
    `);
    $('ncCancel').onclick = closeModal;
    $('newChForm').onsubmit = async (e) => {
      e.preventDefault();
      try {
        const tz = Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
        const d = await api('/challenges', {
          method: 'POST',
          body: JSON.stringify({
            title: $('ncTitle').value.trim(),
            description: $('ncDesc').value.trim(),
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
      } catch (err) { toast(err.message); }
    };
  });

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
        : '<div class="card muted small" style="text-align:center;">No friends yet — share your friend code above!</div>';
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
        $('rmVotePane').innerHTML = '<div class="card muted small" style="text-align:center;">No roadmap items yet — submit your first idea in the Send Feedback tab!</div>';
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
          metadata: { platform: isIos ? 'iOS PWA' : 'Web PWA' },
        }),
      });
      $('fbMessage').value = '';
      toast('Thank you! Feedback sent.');
      loadRoadmap();
    } catch (err) { toast(err.message); }
  });

  // --- ACCOUNT / SETTINGS ---
  $('btnSettings').addEventListener('click', () => {
    openModal(`
      <h3 style="margin:0 0 6px;">Account</h3>
      <div class="muted small" style="margin-bottom:14px;">${esc(currentUser?.displayName || '')} · @${esc(currentUser?.username || '')} · ${esc(currentUser?.email || '')}</div>
      <div class="card-stack">
        <button class="btn btn-ghost full" id="stSync">↻ Sync Now</button>
        <button class="btn btn-danger full" id="stLogout">Sign Out</button>
        <button class="btn btn-ghost full" id="stClose">Close</button>
      </div>
    `);
    $('stSync').onclick = () => { closeModal(); loadHabitsFromServer(true); };
    $('stLogout').onclick = () => { clearSession(); closeModal(); showAuth(); };
    $('stClose').onclick = closeModal;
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
