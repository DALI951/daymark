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
    if (activeTab === 'users') return loadUsers();
    if (activeTab === 'challenges') return loadChallenges();
    if (activeTab === 'broadcast') return loadBroadcasts();
  }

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
