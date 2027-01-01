const CACHE = 'seojaen-v8.9.1';
const ASSETS = ['./', './index.html', './manifest.webmanifest', './manifest.en.webmanifest', './icon-192.png', './icon-512.png', './zxing-reader.js', './zxing_reader.wasm', './home/shelf1.webp', './home/shelf2.webp', './home/shelf3.webp', './home/shelf4.webp', './home/shelf5.webp', './home/shelf6.webp', './home/shelf7.webp', './home/shelf8.webp', './home/shelf9.webp', './home/shelf10.webp', './home/shelf11.webp', './home/shelf12.webp'];
self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(ASSETS).catch(() => {})).then(() => self.skipWaiting()));
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
// 앱 화면은 네트워크 우선(새 버전 즉시 반영), 실패 시 캐시 → 오프라인에서도 실행
self.addEventListener('fetch', e => {
  const u = new URL(e.request.url);
  if (e.request.method !== 'GET' || u.origin !== location.origin) return;
  e.respondWith(fetch(e.request).then(r => { const cp = r.clone(); caches.open(CACHE).then(c => c.put(e.request, cp)); return r; })
    .catch(() => caches.match(e.request).then(r => r || caches.match('./index.html'))));
});
