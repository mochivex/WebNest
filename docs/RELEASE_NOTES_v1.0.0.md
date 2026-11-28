# WebNest v1.0.0 — Release Notes

**Package ID:** `io.github.mochivex.webnest`  
**Build:** `1` (`minSdk 24` / Android 7.0+, `targetSdk 36`)  
**Release Type:** Initial Stable Open-Source Release

---

## Highlights

- **Offline HTML/CSS/JS App Launcher & Sandbox**
  - Import multi-page ZIP archives, single `.html` files, GitHub public repositories (with branch selection), direct URLs, AI Markdown code blocks, or built-in starter templates.
  - Every imported project executes under its own synthetic HTTPS origin (`https://proj-<slug>.webnest.local/`), isolating `localStorage` and `IndexedDB` across projects.
- **Built-In Pro Code Editor & Live Playground**
  - Powered by **Sora Editor + TextMate** grammars (`HTML`, `CSS`, `JavaScript`, `JSON`, `Markdown`), multi-tab file editing, undo/redo, Emmet expansion, code formatting, Find & Replace, IME-pinned Symbol Keyboard Bar, Version History & Diff Review, and In-App Web Console.
- **Local HTTP/1.1 Server & Share Online Tunnel**
  - Serve any project or the live Playground over Wi-Fi/LAN with QR code scanning, optional Wi-Fi PIN auth cookie gate, SSE hot reload, Remote Browser DevTools Console, and one-tap SSH reverse tunneling (`localhost.run` / `Pinggy` / `Serveo`).
- **Soft Clay 3D Design System & Deep Customization**
  - 8+ Theme Bundles, Light/Dark/AMOLED/Dynamic Color, custom accent & surface controls, 5 bundled fonts (including `Noto Sans Bengali`), wallpaper & background effects, customizable Home layout, and 3 Performance Tiers (`OFF` / `BALANCED` / `MAX`).
- **Privacy & Security**
  - App Lock & Per-Project Vault Lock (PIN, Password, Biometric), Hidden Vault, Incognito Launch, Clipboard Auto-Clear, `FLAG_SECURE` screenshot blocking, Strict Offline Sandbox, and full portable ZIP Backup/Restore.

## Verification Notes

- Unit tests (`ExampleUnitTest`): 11/11 passing on JVM.
- Zero analytics, zero ads, zero hidden network calls.
