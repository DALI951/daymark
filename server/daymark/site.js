(() => {
  // 0. Propagate ?ref= or ?utm_source= referral tag to every APK download link
  try {
    const params = new URLSearchParams(window.location.search);
    const rawRef = params.get('ref') || params.get('utm_source') || sessionStorage.getItem('dm_ref') || '';
    const cleanRef = rawRef.replace(/[^a-zA-Z0-9_-]/g, '').toLowerCase().slice(0, 64);
    if (cleanRef) {
      sessionStorage.setItem('dm_ref', cleanRef);
      document.querySelectorAll('a[href]').forEach((a) => {
        const href = a.getAttribute('href') || '';
        if (/(?:^|\/)download(?:\.php)?(?:\?|$)/i.test(href) && !/[?&]ref=/i.test(href)) {
          const sep = href.includes('?') ? '&' : '?';
          a.setAttribute('href', `${href}${sep}ref=${encodeURIComponent(cleanRef)}`);
        }
      });
    }
  } catch { /* ignore storage errors */ }

  // 1. Populate animated mini heatmaps inside the interactive phone showcase
  document.querySelectorAll('.heatmap').forEach((grid) => {
    const color = grid.dataset.color || 'gold';
    const pattern = [1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 1];
    grid.innerHTML = pattern
      .map((on) => `<span class="hm-cell ${on ? `on-${color}` : ''}"></span>`)
      .join('');
  });

  // 2. Interactive phone tabs
  const tabs = document.querySelectorAll('.mock-tab');
  const panes = document.querySelectorAll('.mock-pane');
  tabs.forEach((btn) => {
    btn.addEventListener('click', () => {
      tabs.forEach((t) => t.classList.remove('active'));
      panes.forEach((p) => p.classList.remove('active'));
      btn.classList.add('active');
      const target = document.getElementById(`mock-${btn.dataset.mock}`);
      if (target) target.classList.add('active');
    });
  });

  // 3. Scroll reveal animations
  const observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('visible');
          observer.unobserve(entry.target);
        }
      });
    },
    { threshold: 0.12 }
  );
  document.querySelectorAll('.reveal').forEach((el) => observer.observe(el));

  // 4. Fetch live latest APK release metadata from /daymark/download.php?info=1 (always fresh, never preset)
  fetch('./download.php?info=1', { cache: 'no-store' })
    .then((r) => (r.ok ? r.json() : null))
    .then((meta) => {
      if (!meta || !meta.tag) return;
      const badge = document.getElementById('liveVersionBadge');
      const heroMeta = document.getElementById('heroFileMeta');
      const bottomMeta = document.getElementById('bottomFileMeta');
      const navBtn = document.getElementById('navDownloadBtn');
      if (badge) badge.textContent = `Android APK · ${meta.tag} Live Now`;
      if (heroMeta) heroMeta.textContent = `Direct download · ${meta.tag} · ${meta.sizeLabel} · Free`;
      if (bottomMeta) bottomMeta.textContent = `Direct download · ${meta.fileName} (${meta.sizeLabel})`;
      if (navBtn) navBtn.textContent = `Download ${meta.tag}`;

      if (Array.isArray(meta.notes) && meta.notes.length > 0) {
        const box = document.getElementById('whatsNewBox');
        const title = document.getElementById('whatsNewTitle');
        const list = document.getElementById('whatsNewList');
        if (box && title && list) {
          title.textContent = `What's New in ${meta.tag}`;
          list.innerHTML = meta.notes
            .map((n) => `<li>${String(n).replace(/</g, '&lt;')}</li>`)
            .join('');
          box.style.display = 'block';
        }
      }
    })
    .catch(() => { /* Keep clean fallback labels */ });
})();
