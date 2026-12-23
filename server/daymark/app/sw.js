const CACHE_NAME = 'daymark-pwa-v10';
const SHELL_ASSETS = [
  './',
  './index.html',
  './app.css?v=1.7.8',
  './app.js?v=1.7.8',
  './manifest.webmanifest',
  './icon-180.png',
  './icon-192.png',
  './icon-512.png'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.addAll(SHELL_ASSETS.map((u) => new Request(u, { cache: 'no-cache' }))))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    ).then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const url = new URL(event.request.url);
  if (event.request.method !== 'GET' || url.pathname.includes('/api/')) {
    return; // Never cache API requests
  }
  const isShell = /\.(html|css|js|webmanifest)$/i.test(url.pathname) || url.pathname.endsWith('/');
  const fetchReq = isShell ? new Request(event.request.url, { cache: 'no-cache' }) : event.request;
  event.respondWith(
    fetch(fetchReq)
      .then((res) => {
        if (res && res.status === 200 && res.type === 'basic') {
          const copy = res.clone();
          caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
        }
        return res;
      })
      .catch(() => caches.match(event.request))
  );
});
