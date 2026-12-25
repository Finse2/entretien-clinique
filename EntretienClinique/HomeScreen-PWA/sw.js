"use strict";
const CACHE = "entretien-clinique-v1";
const ASSETS = ["./index.html", "./manifest.webmanifest", "./icon-192.png", "./icon-512.png"];
const urls = ASSETS.map(x => new URL(x, self.registration.scope).href);
const root = new URL("./", self.registration.scope).href;
self.addEventListener("install", event => {
  event.waitUntil(caches.open(CACHE).then(cache => cache.addAll(urls)).then(() => self.skipWaiting()));
});
self.addEventListener("activate", event => {
  event.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k.startsWith("entretien-clinique-") && k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener("fetch", event => {
  const request = event.request;
  if (request.method !== "GET") return;
  const url = request.url;
  if (url === root || (request.mode === "navigate" && url === urls[0])) {
    event.respondWith(caches.open(CACHE).then(cache => cache.match(urls[0])).then(response => response || fetch(request)));
  } else if (urls.includes(url)) {
    event.respondWith(caches.open(CACHE).then(cache => cache.match(url)).then(response => response || fetch(request)));
  }
});
