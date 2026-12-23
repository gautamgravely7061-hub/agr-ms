const STATIC_CACHE = "agrismart-static-v3";
const PRECACHE_URLS = [
  "/",
  "/index.html",
  "/offline.html",
  "/manifest.webmanifest",
  "/icons/icon-192.png",
  "/icons/icon-512.png",
  "/icons/icon-maskable-512.png",
  "/icons/apple-touch-icon.png",
  "/images/hero-farm.jpg",
  "/images/soil-sprout.jpg",
  "/images/smart-irrigation.jpg",
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(STATIC_CACHE).then((cache) => cache.addAll(PRECACHE_URLS))
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(
          keys
            .filter((key) => key !== STATIC_CACHE)
            .map((staleKey) => caches.delete(staleKey))
        )
      )
      .then(() => self.clients.claim())
  );
});

self.addEventListener("message", (event) => {
  if (event.data && event.data.type === "SKIP_WAITING") {
    self.skipWaiting();
  }
});

function isSafeStaticAsset(url) {
  return (
    url.pathname.startsWith("/assets/") ||
    url.pathname.startsWith("/icons/") ||
    url.pathname.startsWith("/images/") ||
    url.pathname === "/manifest.webmanifest" ||
    url.pathname === "/offline.html"
  );
}

self.addEventListener("fetch", (event) => {
  const { request } = event;
  if (request.method !== "GET") {
    return;
  }

  const url = new URL(request.url);

  // Never intercept cross-origin APIs (e.g. backend :8080, Open-Meteo, fonts)
  if (url.origin !== self.location.origin) {
    return;
  }

  // Never cache private/authenticated API requests
  if (url.pathname.startsWith("/api/") || request.headers.has("Authorization")) {
    return;
  }

  if (request.mode === "navigate") {
    event.respondWith(
      fetch(request).catch(async () => {
        const cache = await caches.open(STATIC_CACHE);
        const offlinePage = await cache.match("/offline.html");
        if (offlinePage) return offlinePage;
        const shell = await cache.match("/index.html");
        return shell || Response.error();
      })
    );
    return;
  }

  if (!isSafeStaticAsset(url)) {
    return;
  }

  event.respondWith(
    caches.open(STATIC_CACHE).then(async (cache) => {
      const cached = await cache.match(request);
      const networkPromise = fetch(request)
        .then((networkRes) => {
          if (networkRes && networkRes.ok && networkRes.type === "basic") {
            cache.put(request, networkRes.clone());
          }
          return networkRes;
        })
        .catch(() => cached);

      return cached || networkPromise;
    })
  );
});
