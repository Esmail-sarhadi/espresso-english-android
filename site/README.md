# Espresso English — marketing site (5.9.0 · Amber Glass)

The public landing page for **Espresso English 5.9.0** (versionCode 16, 103,371,588 bytes / 103.37 MB,
ARM64 `arm64-v8a`, Android 7.0+). Static site: **no build step, no npm, no external requests** — all fonts
(Vazirmatn via `assets/fonts.css`), 3D icons, WebP screenshots and web-optimized MP4 videos are local under
`site/` and relative paths are used everywhere so the site also works from disk (`file://`).

Design system: **Amber Glass** (`styles.css`) — dark espresso background `#0B0806`, glossy amber gradient
accents (`#FBBF24` → `#F59E0B`), translucent dark-glass cards and the app's 3D glossy `brand_emblem` logo.

Pages:
- `index.html` — Persian RTL landing (`5.9.0`, real release APK link, interactive Before/After sliders for
  the 5.7.0 → 5.9.0 leap, version-size timeline, 4 new videos with clickable chapter seek for the full film,
  bento feature grid with real `ic3d` icons, honest offline/online notes, FAQ and APK SHA-256).
- `en.html` — English LTR landing sharing the same design system and media.
- `gallery.html` — all 4 videos + 32 filterable WebP screenshots (lightbox via `gallery.js`).
- `permissions.html` — MIUI/Xiaomi permission walkthrough updated to 5.9.0 links and header.
- `privacy.html` — privacy policy page.

Deployment: pushing `site/**` to `main` runs `.github/workflows/pages.yml` (upload-pages-artifact → deploy-pages)
at `https://esmail-sarhadi.github.io/espresso-english-android/`.
