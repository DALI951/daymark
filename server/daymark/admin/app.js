(() => {
  const API_BASE = '../api';
  const TOKEN_KEY = 'daymark_admin_token';
  const ADMIN_KEY = 'daymark_admin_user';

  let activeTab = 'overview';
  let resetTargetId = null;

  const $ = (id) => document.getElementById(id);

  function getToken() {
    return localStorage.getItem(TOKEN_KEY) || '';
  }

  function escapeHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  async function api(path, options = {}) {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    const token = getToken();
    if (token) headers['Authorization'] = `Bearer ${token}`;

    const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
    const data = await res.json().catch(() => ({}));
    if (res.status === 401 && path !== '/admin/login') {
      logout();
      throw new Error('Session expired. Please sign in again.');
    }
    if (!res.ok) {
      throw new Error(data?.error?.message || `HTTP ${res.status}`);
    }
    return data;
  }

  function logout() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(ADMIN_KEY);
    $('appView').classList.add('hidden');
    $('loginView').classList.remove('hidden');
  }

  function showApp() {
    $('loginView').classList.add('hidden');
    $('appView').classList.remove('hidden');
    try {
      const admin = JSON.parse(localStorage.getItem(ADMIN_KEY) || '{}');
      $('adminIdentity').textContent = admin.email || 'Admin';
    } catch { /* ignore */ }
    loadActiveTab();
  }

  $('loginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    $('loginError').classList.add('hidden');
    try {
      const data = await api('/admin/login', {
        method: 'POST',
        body: JSON.stringify({
          email: $('loginEmail').value.trim(),
          password: $('loginPassword').value,
        }),
      });
      localStorage.setItem(TOKEN_KEY, data.accessToken);
      localStorage.setItem(ADMIN_KEY, JSON.stringify(data.admin || {}));
      showApp();
    } catch (err) {
      $('loginError').textContent = err.message;
      $('loginError').classList.remove('hidden');
    }
  });

  $('logoutBtn').addEventListener('click', logout);
  $('refreshBtn').addEventListener('click', () => loadActiveTab());

  document.querySelectorAll('.nav-item').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.nav-item').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      activeTab = btn.dataset.tab;
      document.querySelectorAll('.tab-panel').forEach((p) => p.classList.add('hidden'));
      $(`tab-${activeTab}`).classList.remove('hidden');
      $('pageTitle').textContent = btn.textContent;
      loadActiveTab();
    });
  });

  async function loadActiveTab() {
    if (activeTab === 'overview') return loadOverview();
    if (activeTab === 'analytics') return loadAnalytics();
    if (activeTab === 'feedback') return loadFeedback();
    if (activeTab === 'users') return loadUsers();
    if (activeTab === 'challenges') return loadChallenges();
    if (activeTab === 'broadcast') return loadBroadcasts();
  }

  function renderMiniBars(items, color = '#ffd600') {
    if (!items.length) return '<div class="muted small">No data yet.</div>';
    const maxVal = Math.max(1, ...items.map((x) => x.value));
    return items
      .map((item) => {
        const pct = Math.max(4, Math.round((item.value / maxVal) * 100));
        return `<div style="margin-bottom:8px;">
          <div style="display:flex;justify-content:space-between;font-size:12px;margin-bottom:3px;">
            <span>${escapeHtml(item.label)}</span>
            <strong>${item.value}</strong>
          </div>
          <div style="height:8px;background:#1d202d;border-radius:999px;overflow:hidden;">
            <div style="height:100%;width:${pct}%;background:${color};border-radius:999px;"></div>
          </div>
        </div>`;
      })
      .join('');
  }

  async function loadAnalytics() {
    const d = await api('/admin/analytics');
    const kpis = [
      ['Telemetry DAU', d.dau],
      ['Telemetry WAU', d.wau],
      ['Telemetry MAU', d.mau],
      ['Avg Habits / User', d.avgHabitsPerUser],
      ['Crashes (7d)', d.crashes7d],
      ['Tracked Users (30d)', d.usersTracked],
    ];
    $('analyticsKpiGrid').innerHTML = kpis
      .map(([lbl, val]) => `<div class="kpi-card"><div class="kpi-label">${lbl}</div><div class="kpi-value">${val}</div></div>`)
      .join('');

    $('versionBars').innerHTML = renderMiniBars(d.versions.map((v) => ({ label: `v${v.version.replace(/^v/, '')}`, value: v.count })));
    $('layoutBars').innerHTML = renderMiniBars(d.layouts.map((l) => ({ label: `Layout: ${l.layout}`, value: l.count })), '#60a5fa');
    $('brandBars').innerHTML = renderMiniBars(d.brands.map((b) => ({ label: `Brand: ${b.brand}`, value: b.count })), '#34d399');

    $('featureBars').innerHTML = renderMiniBars([
      { label: 'Build Habits', value: d.habitTypes.build },
      { label: 'Quit Habits', value: d.habitTypes.quit },
      { label: 'Tick Mode', value: d.trackingModes.tick },
      { label: 'Count Mode', value: d.trackingModes.count },
      { label: 'Focus Timer Mode', value: d.trackingModes.timer },
      { label: 'Checklist Mode', value: d.trackingModes.checklist },
      { label: 'Everyday Schedule', value: d.schedules.everyday },
      { label: 'Weekly Schedule', value: d.schedules.weekly },
      { label: 'Monthly Schedule', value: d.schedules.monthly },
      { label: 'X-Days/Period', value: d.schedules.xdays },
    ]);

    const pf = d.powerFeatures;
    $('powerFeatureBars').innerHTML = renderMiniBars([
      { label: 'Users w/ Reminders', value: pf.usersWithReminders },
      { label: 'Users w/ Notif Permission', value: pf.usersWithNotifPerm },
      { label: 'Users w/ App Lock', value: pf.usersWithAppLock },
      { label: 'Users w/ Home Widgets', value: pf.usersWithWidgets },
      { label: 'Streak Freezes Used', value: pf.freezesUsedTotal },
      { label: 'Focus Sessions Completed', value: pf.focusSessionsTotal },
    ], '#f472b6');

    if (!d.recentCrashes.length) {
      $('crashList').innerHTML = '<div class="muted small">Zero crashes reported. Smooth sailing!</div>';
    } else {
      $('crashList').innerHTML = d.recentCrashes
        .map((c) => `<div class="history-item">
          <div style="display:flex;justify-content:space-between;gap:8px;flex-wrap:wrap;">
            <strong>${escapeHtml(c.exceptionType)}</strong>
            <span class="pill pill-danger">v${escapeHtml(c.appVersion)} · Android ${escapeHtml(c.osVersion)}</span>
          </div>
          <div class="muted small" style="margin:4px 0;">${escapeHtml(c.message)}</div>
          <div class="muted small">${escapeHtml(c.deviceModel)} · ${escapeHtml(c.userEmail || 'Unknown')} · ${escapeHtml(c.createdAt)}</div>
          <details style="margin-top:6px;"><summary class="muted small" style="cursor:pointer;">Stack trace</summary>
            <pre style="white-space:pre-wrap;font-size:11px;background:#0a0b10;padding:8px;border-radius:8px;overflow:auto;max-height:180px;">${escapeHtml(c.stackTrace)}</pre>
          </details>
        </div>`)
        .join('');
    }
  }

  $('fbCategoryFilter').addEventListener('change', loadFeedback);
  $('fbStatusFilter').addEventListener('change', loadFeedback);

  async function loadFeedback() {
    const cat = encodeURIComponent($('fbCategoryFilter').value);
    const st = encodeURIComponent($('fbStatusFilter').value);
    const d = await api(`/admin/feedback?category=${cat}&status=${st}`);
    if (!d.items.length) {
      $('feedbackList').innerHTML = '<div class="panel muted">No feedback submissions yet.</div>';
      return;
    }
    $('feedbackList').innerHTML = d.items
      .map((item) => {
        const metaStr = Object.entries(item.metadata || {})
          .map(([k, v]) => `${k}: ${v}`)
          .join(' · ');
        const authorPref = item.showUsernamePublicly ? 'Wants @username shown' : 'Prefers anonymous';
        return `<div class="challenge-card" data-fb-id="${item.id}">
          <div class="challenge-head">
            <div>
              <span class="pill pill-gold">${escapeHtml(item.category)}</span>
              <span class="pill ${item.isPublicRoadmap ? 'pill-ok' : 'pill-male'}">${item.isPublicRoadmap ? 'Public Roadmap' : 'Private'}</span>
              <span class="muted small" style="margin-left:6px;">▲ ${item.voteCount} votes</span>
            </div>
            <span class="muted small">${escapeHtml(item.createdAt)}</span>
          </div>
          <p style="margin:10px 0 6px;font-size:14px;line-height:1.5;">${escapeHtml(item.message)}</p>
          <div class="muted small">From: <strong>${escapeHtml(item.userEmail)}</strong> ${item.username ? '(@' + escapeHtml(item.username) + ')' : ''} · ${authorPref}</div>
          ${metaStr ? `<div class="muted small" style="margin-top:4px;opacity:0.85;">Metadata: ${escapeHtml(metaStr)}</div>` : ''}
          <div style="display:flex;flex-wrap:wrap;gap:8px;margin-top:12px;align-items:center;">
            <select class="fb-status" style="padding:6px 8px;border-radius:8px;background:#10121a;color:#fff;border:1px solid #2b3044;">
              ${['NEW', 'UNDER_REVIEW', 'PLANNED', 'IN_PROGRESS', 'SHIPPED'].map((s) => `<option value="${s}" ${item.status === s ? 'selected' : ''}>${s}</option>`).join('')}
            </select>
            <input type="text" class="fb-title" value="${escapeHtml(item.publicTitle)}" placeholder="Public Roadmap Title (optional)" style="flex:1;min-width:160px;padding:6px 10px;border-radius:8px;background:#10121a;color:#fff;border:1px solid #2b3044;" />
            <label style="display:flex;align-items:center;gap:5px;font-size:12px;margin:0;cursor:pointer;">
              <input type="checkbox" class="fb-public" ${item.isPublicRoadmap ? 'checked' : ''} /> Show on Roadmap
            </label>
            <button class="btn btn-primary btn-sm fb-save-btn">Save</button>
          </div>
        </div>`;
      })
      .join('');
  }

  $('feedbackList').addEventListener('click', async (e) => {
    const btn = e.target.closest('.fb-save-btn');
    if (!btn) return;
    const card = btn.closest('[data-fb-id]');
    const id = Number(card.dataset.fbId);
    try {
      await api(`/admin/feedback/${id}`, {
        method: 'PATCH',
        body: JSON.stringify({
          status: card.querySelector('.fb-status').value,
          publicTitle: card.querySelector('.fb-title').value.trim(),
          isPublicRoadmap: card.querySelector('.fb-public').checked,
        }),
      });
      btn.textContent = 'Saved ✓';
      setTimeout(() => { btn.textContent = 'Save'; loadFeedback(); }, 700);
    } catch (err) {
      alert(err.message);
    }
  });

  async function loadOverview() {
    const d = await api('/admin/overview');
    const kpis = [
      ['Total Users', d.totalUsers],
      ['Active Today (DAU)', d.dau],
      ['Active 7d (WAU)', d.wau],
      ['Active Habits', d.totalHabits],
      ['Check-ins Today', d.checkinsToday],
      ['Active Challenges', d.activeChallenges],
    ];
    $('kpiGrid').innerHTML = kpis
      .map(([lbl, val]) => `<div class="kpi-card"><div class="kpi-label">${lbl}</div><div class="kpi-value">${val}</div></div>`)
      .join('');

    const maxCnt = Math.max(1, ...d.signupsLast14Days.map((x) => x.count));
    $('signupsChart').innerHTML = d.signupsLast14Days
      .map((x) => {
        const pct = Math.max(4, Math.round((x.count / maxCnt) * 100));
        return `<div class="bar-col">
          <div class="bar-val">${x.count || ''}</div>
          <div class="bar-fill" style="height:${pct}%"></div>
          <div class="bar-lbl">${x.date.slice(5)}</div>
        </div>`;
      })
      .join('');

    const f = d.genderBreakdown?.female || 0;
    const m = d.genderBreakdown?.male || 0;
    const tot = Math.max(1, f + m);
    const fPct = Math.round((f / tot) * 100);
    const mPct = 100 - fPct;
    $('genderSplit').innerHTML = `
      <div class="split-bar">
        <div class="split-f" style="width:${fPct}%"></div>
        <div class="split-m" style="width:${mPct}%"></div>
      </div>
      <div class="split-legend">
        <span><span class="pill pill-female">Women</span> ${f} (${fPct}%)</span>
        <span><span class="pill pill-male">Men</span> ${m} (${mPct}%)</span>
      </div>`;
  }

  let searchTimer = null;
  $('userSearch').addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(loadUsers, 250);
  });
  $('styleFilter').addEventListener('change', loadUsers);

  async function loadUsers() {
    const q = encodeURIComponent($('userSearch').value.trim());
    const style = encodeURIComponent($('styleFilter').value);
    const d = await api(`/admin/users?q=${q}&style=${style}`);
    if (!d.users.length) {
      $('usersTableBody').innerHTML = '<tr><td colspan="8" class="muted">No users found.</td></tr>';
      return;
    }
    $('usersTableBody').innerHTML = d.users
      .map((u) => {
        const stylePill = u.notificationStyle === 'FEMALE'
          ? '<span class="pill pill-female">Women</span>'
          : '<span class="pill pill-male">Men</span>';
        const statusPill = u.isSuspended
          ? '<span class="pill pill-danger">Suspended</span>'
          : '<span class="pill pill-ok">Active</span>';
        return `<tr>
          <td>
            <div><strong>${escapeHtml(u.displayName || '(Setup pending)')}</strong> <span class="muted small">#${u.id}</span></div>
            <div class="muted small">${u.username ? '@' + escapeHtml(u.username) + ' · ' : ''}${escapeHtml(u.email)}</div>
          </td>
          <td>${stylePill}</td>
          <td>${u.habitCount}</td>
          <td>${u.friendCount}</td>
          <td>${u.challengeCount}</td>
          <td class="muted small">${escapeHtml(u.lastActiveAt)}</td>
          <td>${statusPill}</td>
          <td>
            <div class="actions-row">
              <button class="btn btn-ghost btn-sm" data-action="suspend" data-id="${u.id}" data-val="${u.isSuspended ? '0' : '1'}">${u.isSuspended ? 'Unsuspend' : 'Suspend'}</button>
              <button class="btn btn-ghost btn-sm" data-action="reset" data-id="${u.id}" data-email="${escapeHtml(u.email)}">Reset PW</button>
              <button class="btn btn-danger btn-sm" data-action="delete" data-id="${u.id}" data-email="${escapeHtml(u.email)}">Delete</button>
            </div>
          </td>
        </tr>`;
      })
      .join('');
  }

  $('usersTableBody').addEventListener('click', async (e) => {
    const btn = e.target.closest('button[data-action]');
    if (!btn) return;
    const id = Number(btn.dataset.id);
    const action = btn.dataset.action;

    try {
      if (action === 'suspend') {
        await api(`/admin/users/${id}/suspend`, {
          method: 'POST',
          body: JSON.stringify({ suspended: btn.dataset.val === '1' }),
        });
        loadUsers();
      } else if (action === 'reset') {
        resetTargetId = id;
        $('resetTargetLabel').textContent = `User #${id} (${btn.dataset.email})`;
        $('resetNewPassword').value = '';
        $('resetModal').classList.remove('hidden');
      } else if (action === 'delete') {
        if (!confirm(`Permanently delete user #${id} (${btn.dataset.email}) and all their data?`)) return;
        await api(`/admin/users/${id}`, { method: 'DELETE' });
        loadUsers();
      }
    } catch (err) {
      alert(err.message);
    }
  });

  $('resetCancelBtn').addEventListener('click', () => $('resetModal').classList.add('hidden'));
  $('resetConfirmBtn').addEventListener('click', async () => {
    const pw = $('resetNewPassword').value;
    if (pw.length < 6) {
      alert('Password must be at least 6 characters.');
      return;
    }
    try {
      await api(`/admin/users/${resetTargetId}/reset-password`, {
        method: 'POST',
        body: JSON.stringify({ newPassword: pw }),
      });
      $('resetModal').classList.add('hidden');
      alert('Password updated successfully.');
    } catch (err) {
      alert(err.message);
    }
  });

  async function loadChallenges() {
    const d = await api('/admin/challenges');
    if (!d.challenges.length) {
      $('challengesList').innerHTML = '<div class="panel muted">No challenges created yet.</div>';
      return;
    }
    $('challengesList').innerHTML = d.challenges
      .map((item) => {
        const c = item.challenge;
        const badge = c.status === 'ACTIVE'
          ? '<span class="pill pill-ok">ACTIVE</span>'
          : '<span class="pill pill-gold">COMPLETED</span>';
        const lbHtml = item.leaderboard
          .map((m) => `<div class="lb-row">
            <span>#${m.position} ${m.isWinner ? '👑 ' : ''}${escapeHtml(m.displayName || m.username || 'User')}</span>
            <span><strong>${m.totalPoints} pts</strong> · ${m.currentStreak}d ${m.todayCompleted ? '✅' : '⏳'}</span>
          </div>`)
          .join('');
        return `<div class="challenge-card">
          <div class="challenge-head">
            <div>
              <strong>${escapeHtml(c.title)}</strong>
              <div class="muted small">${escapeHtml(c.habitType)} · ${escapeHtml(c.trackingType)} · ${escapeHtml(c.durationType)} · by ${escapeHtml(c.creatorName)}</div>
            </div>
            ${badge}
          </div>
          ${lbHtml || '<div class="muted small">No accepted members yet</div>'}
        </div>`;
      })
      .join('');
  }

  $('bcTarget').addEventListener('change', () => {
    $('bcUserIdWrap').classList.toggle('hidden', $('bcTarget').value !== 'USER');
  });

  $('broadcastForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const st = $('bcStatus');
    st.classList.add('hidden');
    try {
      const payload = {
        target: $('bcTarget').value,
        title: $('bcTitle').value.trim(),
        body: $('bcBody').value.trim(),
      };
      if (payload.target === 'USER') {
        payload.targetUserId = Number($('bcUserId').value);
      }
      const res = await api('/admin/broadcast', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
      st.textContent = `Broadcast logged! Targeted ${res.recipientCount} user(s), delivered to ${res.sentCount} registered device(s).`;
      st.classList.remove('hidden');
      $('bcTitle').value = '';
      $('bcBody').value = '';
      loadBroadcasts();
    } catch (err) {
      alert(err.message);
    }
  });

  async function loadBroadcasts() {
    const d = await api('/admin/broadcasts');
    if (!d.broadcasts.length) {
      $('broadcastHistory').innerHTML = '<div class="muted small">No broadcasts sent yet.</div>';
      return;
    }
    $('broadcastHistory').innerHTML = d.broadcasts
      .map((b) => `<div class="history-item">
        <div style="display:flex;justify-content:space-between;gap:8px;">
          <strong>${escapeHtml(b.title)}</strong>
          <span class="pill pill-gold">${escapeHtml(b.target)}</span>
        </div>
        <div class="muted small" style="margin:6px 0;">${escapeHtml(b.body)}</div>
        <div class="muted small">Delivered: ${b.sentCount} · ${escapeHtml(b.createdAt)}</div>
      </div>`)
      .join('');
  }

  if (getToken()) {
    showApp();
  }
})();
