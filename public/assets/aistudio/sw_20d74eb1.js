const CACHE_NAME = "printsetu-mobile-admin-v13-globalotp";
const SHELL_FILES = ["./", "./index.html", "./manifest.json", "./icon192.png", "./icon256.png", "./icon512.png"];

self.addEventListener("install", (e) => {
  e.waitUntil(caches.open(CACHE_NAME).then((c) => c.addAll(SHELL_FILES)).catch(() => {}));
  self.skipWaiting();
});

self.addEventListener("activate", (e) => {
  e.waitUntil(
    caches.keys().then((keys) => Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k))))
  );
  self.clients.claim();
});

self.addEventListener("fetch", (e) => {
  const url = e.request.url;
  if (e.request.method !== "GET" || url.includes("/api/") || url.includes("firebaseio.com") || url.includes("firebasedatabase.app")) {
    return;
  }
  e.respondWith(fetch(e.request).catch(() => caches.match(e.request)));
});
