// Service worker for the whist-score webApp.
//
// Goal: make a resume/reload (e.g. after the phone was idle and Chrome
// discarded the tab) fast, even though GitHub Pages can only serve a ~10-minute
// cache TTL and cannot set custom headers. The only lever is Cache Storage.
//
// Strategy — chosen so a rebuild can never serve a stale app:
//   * navigations + webApp.js  -> network-first (always the current build;
//                                  cache only as an offline fallback)
//   * content-hashed *.wasm    -> cache-first (immutable per build, so safe)
//   * everything else          -> plain network (no caching, no staleness risk)
//
// The two big payloads (skiko.wasm ~3 MB gz + app wasm ~1.2 MB gz) are the
// content-hashed .wasm files, so a warm Cache Storage serves them instantly on
// a reload instead of re-downloading over the network.

const PAGES_CACHE = 'whist-pages-v1';
const ASSETS_CACHE = 'whist-assets-v1';
// Content-hashed wasm names look like 6c56c39d16176f79727d.wasm (webpack hashes).
const HASHED_WASM = /[0-9a-f]{16,24}\.wasm/;

self.addEventListener('install', () => {
    self.skipWaiting();
});

self.addEventListener('activate', (event) => {
    event.waitUntil((async () => {
        const keys = await caches.keys();
        await Promise.all(
            keys.filter((k) => k !== PAGES_CACHE && k !== ASSETS_CACHE).map((k) => caches.delete(k)),
        );
        await self.clients.claim();
        await pruneStaleWasm();
    })());
});

// Drop cached wasm that the current build no longer references, so repeated
// deploys don't grow the cache without bound. Discovery reads the live
// webApp.js; if that fails we keep everything (safe — only costs storage).
async function pruneStaleWasm() {
    try {
        const res = await fetch('webApp.js', { cache: 'reload' });
        const current = new Set((await res.text()).match(HASHED_WASM) ?? []);
        const cache = await caches.open(ASSETS_CACHE);
        for (const req of await cache.keys()) {
            const m = req.url.match(HASHED_WASM);
            if (m && !current.has(m[0])) await cache.delete(req);
        }
    } catch {
        // Keep the cache as-is; pruning is best-effort.
    }
}

self.addEventListener('fetch', (event) => {
    const req = event.request;
    if (req.method !== 'GET') return;
    const url = new URL(req.url);
    if (url.origin !== self.location.origin) return;

    if (req.mode === 'navigate' || url.pathname.endsWith('/webApp.js')) {
        event.respondWith(networkFirst(req, PAGES_CACHE));
        return;
    }

    if (HASHED_WASM.test(url.pathname)) {
        event.respondWith(cacheFirst(req, ASSETS_CACHE));
        return;
    }
    // styles.css, manifest.json, fonts, icons: left to the network on purpose.
});

async function networkFirst(req, cacheName) {
    try {
        const res = await fetch(req);
        const cache = await caches.open(cacheName);
        cache.put(req, res.clone());
        return res;
    } catch {
        const cached = await caches.match(req);
        return cached ?? new Response('offline', { status: 503, statusText: 'offline' });
    }
}

async function cacheFirst(req, cacheName) {
    const cache = await caches.open(cacheName);
    const cached = await cache.match(req);
    if (cached) return cached;
    const res = await fetch(req);
    if (res.ok && res.headers.get('Cache-Control') !== 'no-store') {
        cache.put(req, res.clone());
    }
    return res;
}
