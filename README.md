<div align="center">

<img src="docs/assets/banner/hero-banner.png" alt="WebNest — Offline HTML/CSS/JS Studio, Code Editor & Local Server for Android" width="100%" />

<br />
<br />

<img src="docs/assets/logo/logo-256.png" alt="WebNest App Icon" width="96" height="96" />

# WebNest

**Turn HTML, CSS & JavaScript projects into isolated offline Android web apps — edit with Sora + TextMate, preview live, and serve over LAN or SSH.**

[![Version](https://img.shields.io/badge/Version-v1.0.0-5F6DF2?style=for-the-badge)](https://github.com/mochivex/WebNest/releases)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%E2%80%9336)-1E9E75?style=for-the-badge)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21%20%E2%80%A2%20Compose-A788F5?style=for-the-badge)](https://kotlinlang.org/)
[![Offline](https://img.shields.io/badge/Offline--First-Zero%20Tracking-56B4F9?style=for-the-badge)](PRIVACY.md)
[![License](https://img.shields.io/badge/License-MIT-DF742B?style=for-the-badge)](LICENSE)

[Features](#feature-showcase) • [Screenshots](#screenshots) • [How It Works](#how-it-works) • [Architecture](#architecture--codebase) • [Permissions](#permissions--privacy) • [Build & Install](#installation--quick-start) • [Roadmap](#roadmap) • [বাংলা সংস্করণ (README.bn.md)](README.bn.md)

</div>

---

## The Problem & Why WebNest Exists

Mobile web developers, students, and AI-assisted builders create dozens of self-contained HTML, CSS, and JavaScript tools, games, dashboards, and utilities—yet running them on Android normally hits four walls:

1. **Opening `file://` in a mobile browser breaks modern web apps:** Relative imports, ES modules, asset routes, and `localStorage` / `IndexedDB` behave inconsistently or collide globally across files.
2. **Switching between file managers, weak plain-text editors, and separate previewers kills flow:** Most mobile editors are either cloud-only or plain text boxes without syntax highlighting or quick symbol keys.
3. **Testing on other devices requires a laptop:** Without a local HTTP server and live console, debugging responsive layouts or browser errors on Android is guesswork.
4. **Offline tools shouldn't spy on you:** Developer utilities should stay inside private device storage with zero ads, zero analytics, and strict permission control.

**WebNest solves all four natively in Kotlin & Jetpack Compose**: every imported project runs inside its own synthetic local HTTPS origin (`https://proj-<id>.webnest.local/`) via a custom request interceptor (`LocalProjectWebViewClient.shouldInterceptRequest`), edits smoothly in **Sora Code Editor + TextMate**, and serves cleanly over Wi-Fi LAN or SSH reverse tunnels.

---

## Feature Showcase

| Icon | Module | Real Implemented Capabilities |
| :---: | :--- | :--- |
| <img src="docs/assets/icons/import.svg" width="38" alt="Import" /> | **Smart Project Importer** | Import `.zip` archives, standalone `.html`/`.htm` files, **OS Open-With / Share** (`VIEW` & `SEND`) payloads, **GitHub public repos** with live branch lookup, direct archive URLs, **AI Markdown code-fence parser** (detecting filenames & languages), empty projects, or 4 starter templates. Handles duplicate project conflicts cleanly (*Keep Both / Replace / Cancel*). |
| <img src="docs/assets/icons/sandbox.svg" width="38" alt="Sandbox" /> | **Isolated WebView Runtime & Diagnostics** | Assigns each project a dedicated synthetic origin (`https://proj-<id>.webnest.local/`) served from private storage by a custom interceptor (`LocalProjectWebViewClient.shouldInterceptRequest`). Includes per-project entry point selection, fullscreen/orientation/keep-screen-on toggles, external link policies, hardware permission gates (Camera, Mic, GPS), Home Screen shortcut pinning, screenshot capture, isolated site storage usage & reset, **Project Health Analyzer**, **Offline CDN Asset Fixer**, and **WebP Image Optimizer**. |
| <img src="docs/assets/icons/editor.svg" width="38" alt="Editor" /> | **Pro Code Editor & Live Playground** | Dedicated middle bottom-nav studio powered by **Sora Code Editor (`0.23.7`) + TextMate grammars** (`HTML`, `CSS`, `JS`, `JSON`, `Markdown`) with 5 editor themes. Features a 3-pane HTML/CSS/JS Playground, multi-tab Project IDE, file/folder manager (with optional auto-linking of new CSS/JS files into HTML), IME-pinned **Symbol Keyboard Bar**, **Emmet** expander, HTML/CSS/JS code formatter, Find & Replace, **Version History + Diff Review**, **AI Context Copier**, and **In-App Web Console**. |
| <img src="docs/assets/icons/server.svg" width="38" alt="Server" /> | **Local HTTP/1.1 Server & Online Tunnel** | Foreground `ServerSocket` HTTP/1.1 service serving all projects or the active Playground. Includes configurable port, LAN Wi-Fi binding, optional **Wi-Fi PIN auth** cookie gate, auto-stop timer, **SSE live hot reload**, **Remote Browser Console** injection, request logs, QR code generator, and one-tap **Share Online SSH Reverse Tunnel** (`Auto`, `localhost.run`, `free.pinggy.io`, `serveo.net` via JSch). |
| <img src="docs/assets/icons/theme.svg" width="38" alt="Theme" /> | **Soft Clay 3D UI & Deep Customization** | Material 3 + tactile **Soft Clay 3D** surfaces with pre-cached shadows (`drawWithCache`) and 3 **Performance Tiers** (`OFF` / `BALANCED` / `MAX`). Customize 8+ Theme Bundles, Light/Dark/AMOLED/Dynamic Color, HSV/Hex accents, 4 card styles, corner radius, shadow depth, density, 5 bundled fonts (including **Noto Sans Bengali**), custom photo wallpapers with blur/dim, Home layout ordering, and JSON Settings/Theme export. |
| <img src="docs/assets/icons/security.svg" width="38" alt="Security" /> | **Workspace Security & Vault** | Global **App Lock** & **Per-Project Vault Lock** (PIN, Password, AndroidX `BiometricPrompt`), auto-lock timeout, Hidden Projects vault, **Incognito Launch** mode, clipboard auto-clear timer, `FLAG_SECURE` screenshot blocking inside web apps, **Strict Offline Sandbox** toggle, and custom `CrashFallbackActivity`. |
| <img src="docs/assets/icons/backup.svg" width="38" alt="Backup" /> | **Portable Backups & Trash Recovery** | Export and restore complete workspaces as portable `.zip` archives (`ZipProjectManager`), configure periodic backup reminders, and recover deleted projects or files from the **Recycle Bin / Trash** before retention expiry. |

---

## Screenshots

> [!NOTE]
> Framed previews below currently display Soft Clay screen placeholders where device captures have not yet been supplied in [`docs/assets/screenshots/raw/`](docs/assets/screenshots/raw/README.md). Drop raw PNG/JPG captures there and run `python3 docs/tools/frame_screenshots.py` to auto-frame and regenerate every showcase asset.

<div align="center">

### Showcase Collage — Home, Live Playground & Local Server
<img src="docs/assets/screenshots/framed/hero-collage.png" alt="WebNest 3-Phone Showcase Collage" width="92%" />

### Adaptive Soft Clay Light & Dark / AMOLED Modes
<img src="docs/assets/screenshots/framed/dark-light-pair.png" alt="WebNest Light vs Dark Soft Clay Pair" width="84%" />

### Workflow Strip — Import, Sandbox, Multi-Tab IDE & Vault Lock
<img src="docs/assets/screenshots/framed/feature-strip.png" alt="WebNest 4-Screen Feature Strip" width="96%" />

</div>

<details>
<summary><strong>View All 10 Individual Framed Screens</strong></summary>

<br />

| Home & Projects | Import & Runner | Editor & Playground | IDE & Server | Appearance & Security |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/assets/screenshots/framed/01-home.png" width="170" alt="01 Home" /><br /><sub>**01 — Home Dashboard**</sub> | <img src="docs/assets/screenshots/framed/03-import.png" width="170" alt="03 Import" /><br /><sub>**03 — Smart Importer**</sub> | <img src="docs/assets/screenshots/framed/05-editor-home.png" width="170" alt="05 Editor Hub" /><br /><sub>**05 — Editor Hub**</sub> | <img src="docs/assets/screenshots/framed/07-project-ide.png" width="170" alt="07 Project IDE" /><br /><sub>**07 — Project IDE**</sub> | <img src="docs/assets/screenshots/framed/09-appearance.png" width="170" alt="09 Appearance" /><br /><sub>**09 — Appearance**</sub> |
| <img src="docs/assets/screenshots/framed/02-projects.png" width="170" alt="02 Projects" /><br /><sub>**02 — Projects Library**</sub> | <img src="docs/assets/screenshots/framed/04-runner.png" width="170" alt="04 Runner" /><br /><sub>**04 — Isolated Runner**</sub> | <img src="docs/assets/screenshots/framed/06-playground.png" width="170" alt="06 Playground" /><br /><sub>**06 — Live Playground**</sub> | <img src="docs/assets/screenshots/framed/08-server.png" width="170" alt="08 Server" /><br /><sub>**08 — Local Server**</sub> | <img src="docs/assets/screenshots/framed/10-lock.png" width="170" alt="10 Lock" /><br /><sub>**10 — Vault & Backup**</sub> |

</details>

---

## How It Works

WebNest turns untrusted local archives and quick web snippets into clean, isolated, editable local applications:

```mermaid
flowchart LR
    A["Input Sources\nZIP • HTML • GitHub Repo\nAI Markdown • Templates"] --> B["Sanitizer & Extractor\nCanonical Path Guard\nSlug & Entry Detection"]
    B --> C[("Private App Storage\nRoom Metadata + Files")]
    C --> D["Isolated WebView Runner\nshouldInterceptRequest\nhttps://proj-<id>.webnest.local/"]
    C --> E["Sora + TextMate Studio\nPlayground & Multi-Tab IDE\nEmmet • Diff • Console"]
    C --> F["Local HTTP/1.1 Server\nWi-Fi QR • PIN Auth\nSSE Reload • SSH Tunnel"]
```

<div align="center">
<img src="docs/assets/diagrams/origin-sandbox.svg" alt="Per-Project Synthetic Origin Isolation Diagram" width="92%" />
</div>

---

## Architecture & Codebase

WebNest uses a clean **MVVM + Modular Engine** structure (`42,074` lines of Kotlin across `56` source files in `app/src/main/java/com/example/`):

<div align="center">
<img src="docs/assets/diagrams/architecture.svg" alt="WebNest Architecture Diagram" width="94%" />
</div>

```mermaid
pie showData
    title Codebase Distribution (42,074 Kotlin LOC across 56 files)
    "ui/screens (Home, Projects, Server, Settings, Runner)" : 15786
    "engine (ZIP, Server, Tunnel, Sandbox, Analyzer)" : 7813
    "ui/editor (Sora, TextMate, Playground, IDE)" : 7116
    "viewmodel (WebNestViewModel StateFlow)" : 3635
    "data (Room, DataStore, Theme & Pref Models)" : 2517
    "ui/components (Soft Clay UI & Image Cache)" : 2339
    "root (MainActivity, CrashFallbackActivity)" : 1703
    "ui/theme (Palettes, Fonts, MotionSpec)" : 1165
```

<details>
<summary><strong>Explore Repository & Package Structure</strong></summary>

```text
WebNest/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── assets/
│   │   ├── textmate/              # HTML, CSS, JS, JSON, MD grammars + 5 themes
│   │   └── webnest_remote_console.js
│   ├── java/com/example/
│   │   ├── MainActivity.kt        # Edge-to-edge host, bottom nav, shortcuts, lock gate
│   │   ├── CrashFallbackActivity.kt
│   │   ├── data/                  # Room DB/DAO/Entity, DataStore prefs, CustomizationModels
│   │   ├── engine/                # ZipProjectManager, LocalHttpServerService, SshReverseTunnelManager,
│   │   │                          # LocalProjectWebViewClient, AiCodeParser, WebCodeFormatter,
│   │   │                          # ProjectHealthAnalyzer, OfflineFixerManager, VersionHistoryManager, ...
│   │   ├── ui/
│   │   │   ├── components/        # ClayComponents, ProjectImageCache, WebNestVisualComponents
│   │   │   ├── editor/            # EditorHubScreen, SoraEditorView, TextMateManager, SymbolKeyboardBar
│   │   │   ├── screens/           # Dashboard, Projects, Server, Settings/Appearance/About, Runner
│   │   │   └── theme/             # Color, Type, Theme, MotionSpec, AppStrings
│   │   └── viewmodel/             # WebNestViewModel
│   └── res/font/                  # JetBrains Mono, Space Grotesk, Plus Jakarta Sans, Playfair, Noto Sans Bengali
├── docs/
│   ├── assets/                    # Logos, banners, SVG icons, diagrams & framed screenshots
│   ├── tools/frame_screenshots.py # Reusable Python + ImageMagick framing & asset pipeline
│   └── RELEASE_NOTES_v1.0.0.md
└── .github/                       # Issue & Pull Request templates
```

</details>

---

## Comparison

| Capability | WebNest | Mobile Browser (`file://`) | Basic Codepad Apps |
| :--- | :---: | :---: | :---: |
| Isolated per-project HTTPS origins (`localStorage` separation) | **Yes** | Shared / Broken | Usually No |
| Multi-file ZIP, GitHub Branch & AI Markdown Import | **Yes** | No | Rare |
| Real Code Editor (`Sora` + `TextMate`) + Symbol Keyboard | **Yes** | No | Plain `EditText` |
| 3-Pane HTML/CSS/JS Playground + Split Preview | **Yes** | No | Basic |
| Local Wi-Fi HTTP/1.1 Server + QR + PIN Auth + SSE Reload | **Yes** | No | No |
| Built-in SSH Reverse Tunnel (`Share Online`) | **Yes** | No | No |
| Offline CDN Asset Fixer + Health Analyzer + WebP Optimizer | **Yes** | No | No |
| Per-app Hardware Gates, Vault Lock & Zero Tracking | **Yes** | No | Rare |

---

## Permissions & Privacy

WebNest contains **zero ads, zero analytics, and zero background telemetry**. Every permission in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) exists for an explicit user-controlled feature:

| Android Permission | Type | Why It Exists | When Used |
| :--- | :--- | :--- | :--- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Normal | GitHub/URL import, Offline Fixer CDN caching, LAN/SSH tunnel, non-sandbox web assets | Only on user-initiated actions or non-strict sandbox |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Normal | Keep Local HTTP/1.1 Server alive reliably in background | Only while Local Server is started |
| `POST_NOTIFICATIONS` | Runtime | Display live server status + Stop notification action (Android 13+) | Requested when starting Foreground Server |
| `com.android.launcher.permission.INSTALL_SHORTCUT` | Normal | Pin an offline project directly to the Android Home Screen | When user taps *Create Shortcut* |
| `CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Runtime | Optional WebRTC `getUserMedia` / Geolocation inside user-run HTML5 web apps | Gated by Android runtime prompt **and** per-project policy |
| `USE_BIOMETRIC` | Normal | Unlock App Lock or Project Vault via `BiometricPrompt` | Only if user enables Biometric Lock |

> Read full details in [PRIVACY.md](PRIVACY.md), [TERMS.md](TERMS.md), and [DISCLAIMER.md](DISCLAIMER.md).

---

## Installation & Quick Start

### Option A — Install APK (Fastest)
1. Download the latest version of WebNest from the [**GitHub Releases**](https://github.com/mochivex/WebNest/releases) page.
2. Enable **Install unknown apps** when prompted by Android and open WebNest.
3. Tap **+ New** on Home/Projects (or jump directly to the **Editor** tab) to import a ZIP/GitHub repo or code in the live Playground.

### Option B — Build From Source (Android Studio / Termux / Linux)
```bash
git clone https://github.com/mochivex/WebNest.git
cd WebNest

# Build debug APK
./gradlew :app:assembleDebug

# Run local JVM unit tests
./gradlew :app:testDebugUnitTest
```
*Requirements: JDK 17, Android SDK Platform 36 (`minSdk 24`). If using an environment without Gradle wrapper downloads, run `gradle :app:assembleDebug` directly.*

---

## Tech Stack

| Layer | Technology & Version | Role |
| :--- | :--- | :--- |
| Language & Build | Kotlin `2.4.21` • AGP `9.1.1` • Gradle `9.3.1` | Core application logic & KSP build pipeline |
| UI Framework | Jetpack Compose (BOM `2024.09.00`) • Material 3 | Edge-to-edge Soft Clay 3D reactive UI |
| Code Editor | Sora Editor + Language TextMate (`0.23.7`) | Syntax highlighting, editing, cursor & search engine |
| Local Persistence | AndroidX Room `2.7.0` • DataStore Preferences `1.1.7` | Project metadata & reactive customization preferences |
| Networking & Tunnel | OkHttp `4.10.0` • JSch `2.28.7` (`mwiede`) | GitHub/URL ZIP import & SSH reverse tunnels |
| Media & Startup | Coil Compose `2.7.0` • ProfileInstaller `1.4.1` • Biometric `1.1.0` | Downsampled image caching, startup profiles, vault lock |

---

## Roadmap

```mermaid
timeline
    title WebNest Release & Roadmap
    v1.0.0 (Shipped) : Isolated Synthetic Origins
                     : Sora + TextMate Playground & Project IDE
                     : Local HTTP/1.1 Server, Wi-Fi PIN & SSH Tunnel
                     : Soft Clay 3D Engine, Themes & Biometric Vault
    Next (Planned)   : HTML-to-Standalone APK Packer
                     : One-Tap GitHub Pages Publisher
                     : Custom User TextMate Grammars
                     : Multi-Window Foldable Split Preview
```

| Feature | Status | Notes |
| :--- | :---: | :--- |
| Offline ZIP / HTML / GitHub / AI Paste Import | **Shipped (v1.0.0)** | Verified in `ZipProjectManager`, `Phase4Managers`, `AiCodeParser` |
| Sora + TextMate IDE, Playground, Diff & Console | **Shipped (v1.0.0)** | Verified in `ui/editor/*` and `VersionHistoryManager` |
| Local HTTP/1.1 Server, PIN Gate, SSE Reload & SSH Tunnel | **Shipped (v1.0.0)** | Verified in `LocalHttpServerService` & `SshReverseTunnelManager` |
| Soft Clay 3D Customization, Bengali Font & Vault Lock | **Shipped (v1.0.0)** | Verified in `AppearanceSettingsSection` & `SecurityCryptoManager` |
| HTML-to-Standalone APK Builder | **Planned** | Package any single project into an installable APK |
| GitHub Pages Direct Publisher | **Planned** | Push static project builds directly to `gh-pages` |
| Custom External TextMate Grammar Loader | **Planned** | Extend highlighting beyond HTML/CSS/JS/JSON/MD |

---

## Frequently Asked Questions

<details>
<summary><strong>Does WebNest require an internet connection or user account?</strong></summary>

No. WebNest runs 100% offline with local Room and DataStore storage. Internet is used only when you explicitly fetch a GitHub repository/URL, run Offline Fixer to cache CDN assets locally, start a Share Online SSH tunnel, or allow non-sandbox remote scripts inside a project.

</details>

<details>
<summary><strong>Why does WebNest use synthetic <code>https://proj-&lt;id&gt;.webnest.local/</code> URLs instead of <code>file://</code>?</strong></summary>

Opening apps via `file://` shares one global WebView origin and breaks relative routing, modern ES scripts, and storage isolation. Using a custom request interceptor (`LocalProjectWebViewClient.shouldInterceptRequest`) to serve project files directly from private storage on unique per-project local origins keeps every project's `localStorage` and `IndexedDB` cleanly separated while enforcing canonical path-traversal checks offline.

</details>

<details>
<summary><strong>Are LAN Wi-Fi Server and Share Online tunnels secure?</strong></summary>

By default the Local HTTP Server binds to `127.0.0.1` (device-only) and only exposes LAN Wi-Fi when toggled on. When sharing on Wi-Fi, you can enable **Wi-Fi PIN Auth**, set an automatic stop timer, and monitor live request logs. Share Online SSH tunnels forward only the local proxy port over JSch until stopped.

</details>

<details>
<summary><strong>What happens to my projects if I uninstall WebNest?</strong></summary>

Uninstalling deletes Android's private app storage directory. Always export a **Full Workspace ZIP Backup** from Settings or export individual project ZIPs before uninstalling or switching devices.

</details>

---

## Contributing, Security & Legal

- Read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a Pull Request.
- Community participation follows [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
- Report security issues responsibly via [SECURITY.md](SECURITY.md).
- Review [PRIVACY.md](PRIVACY.md), [TERMS.md](TERMS.md), [DISCLAIMER.md](DISCLAIMER.md), [CHANGELOG.md](CHANGELOG.md), and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

---

## License & Author

<div align="center">

Distributed under the [**MIT License**](LICENSE).  
Built with care by [**mochivex**](https://github.com/mochivex) — *Independent developer from Bangladesh building offline-first web and Android tools.*

**Package ID:** `io.github.mochivex.webnest` • **Repository:** [github.com/mochivex/WebNest](https://github.com/mochivex/WebNest)

</div>
