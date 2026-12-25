HOME SCREEN WEB APP / APPLICATION ÉCRAN D'ACCUEIL

This folder includes a progressive web app (PWA), not a published website.
Serve the contents over HTTPS using an authorized private web hosting
environment. The index, manifest, icon files and service worker must share
the same origin and directory. No build process or backend is needed.

On iPad: open the HTTPS address in Safari; wait for the offline cache
indication; use Share > Add to Home Screen, then open the installed icon
once with internet access and verify it works with airplane mode enabled.
The browser may clear cached web apps; an online reload may be required.

Only static application assets are cached. The clinical form uses memory,
not persistent browser storage or a network submission. Clipboard remains
subject to system settings.

The PWA has not been deployed or verified on a real iPad.
