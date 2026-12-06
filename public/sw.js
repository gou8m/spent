// The old web app is retired. Browsers that installed its service worker pick up this file, which removes the worker
// and reloads any open page, so nobody keeps being served stale copies of pages that no longer exist.
self.addEventListener("install", () => self.skipWaiting());
self.addEventListener("activate", (event) => {
  event.waitUntil(
    self.registration
      .unregister()
      .then(() => self.clients.matchAll({ type: "window" }))
      .then((clients) => clients.forEach((client) => client.navigate(client.url))),
  );
});
