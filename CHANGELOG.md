# Changelog

All notable changes to **WebNest** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-11-27

### Added
- **Offline HTML/CSS/JS App Ecosystem**
  - ZIP archive import, single HTML file import, OS Share/Open-With intent handling (`VIEW` / `SEND`), GitHub repository branch + zipball/URL import, AI Markdown code-fence parser, Empty project creator, and 4 starter templates.
  - Per-project synthetic HTTPS origins (`https://proj-<slug>.webnest.local/`) via `WebViewAssetLoader` for isolated `localStorage`, `IndexedDB`, and asset routing.
  - Per-project hardware permission gates (Camera, Microphone, Geolocation), external link policy, screen orientation, fullscreen, keep-screen-on, home screen shortcut pinning, screenshot capture, site storage inspector, and Trash bin with auto-retention.
  - Project Health Analyzer (missing entry points, broken asset paths, external CDNs, heavy files), Offline Fixer (local asset downloader & rewriter), and WebP Image Optimizer.
- **Pro Code Editor & Live Playground**
  - Dedicated middle navigation tab featuring Editor Home, quick HTML/CSS/JS Playground, and multi-tab Project IDE.
  - Sora Code Editor (`io.github.rosemoe:editor`) with TextMate syntax highlighting (`HTML`, `CSS`, `JavaScript`, `JSON`, `Markdown`) and 5 bundled editor color themes.
  - IME-pinned Symbol Keyboard Bar, Emmet abbreviation expander, HTML/CSS/JS code formatter, Find & Replace across file/project, file/folder tree manager, media asset previewer, In-App Web Console sheet, Version History snapshots & side-by-side Diff Review, and AI Context exporter.
- **Local HTTP/1.1 Server & Online Tunneling**
  - Foreground HTTP/1.1 server (`LocalHttpServerService`) with configurable port, LAN Wi-Fi binding, Wi-Fi PIN auth cookie gate, auto-stop timer, SSE live reload, Remote Browser Console injection, request logs, and QR code generator.
  - Share Online SSH Reverse Tunnel (`SshReverseTunnelManager` via `JSch`) supporting Auto, `localhost.run`, `free.pinggy.io`, and `serveo.net`.
- **Soft Clay 3D Design System & Deep Customization**
  - Light/Dark/AMOLED/Dynamic Color themes, 8+ curated Theme Bundles, custom HSV/hex accents, surface tones, corner radius & card style controls, shadow depth controls, density tiers, 5 bundled fonts (including `Noto Sans Bengali`), background/wallpaper modes with blur/dim, custom Home layout ordering, and JSON Theme/Settings export & import.
  - 3 Performance Tiers (`OFF` / `BALANCED` / `MAX`) with cached shadow drawing (`drawWithCache`) and `ProfileInstaller` startup optimization.
- **Security, Lock & Portability**
  - Global App Lock & Per-Project Vault Lock (PIN / Password / AndroidX BiometricPrompt), Hidden Projects Vault, Incognito Launch mode, Clipboard auto-clear timer, `FLAG_SECURE` screenshot blocking, Strict Offline Sandbox, Crash Fallback recovery activity, and full Workspace ZIP Backup/Restore.
