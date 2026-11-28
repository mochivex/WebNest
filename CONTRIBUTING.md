# Contributing to WebNest

Thank you for your interest in contributing to **WebNest**! Every bug report, translation refinement, performance improvement, and code contribution helps make offline web development on Android smoother.

## Principles

1. **Offline-First & Private:** Never add analytics, ad SDKs, telemetry, or mandatory cloud accounts.
2. **Respect the Soft Clay 3D Design:** UI additions should use `MaterialTheme.colorScheme`, `rememberClayPalette()`, `ClayCard` / `ClayCapsuleButton`, `WebNestMotionConfig`, and cached shadows (`drawWithCache`) rather than uncached blur layers.
3. **No Dead-End UI:** Only expose controls backed by complete, working logic.
4. **Adaptive Layouts:** Support both compact phones and medium/expanded screens (tablets/foldables) with `48.dp` minimum touch targets and accessibility labels.

## Local Development Setup

### Prerequisites
- Android Studio Ladybug / Meerkat+ (or Gradle CLI)
- JDK 17
- Android SDK Platform 36 (`minSdk = 24`, `targetSdk = 36`)

### Build & Test
```bash
git clone https://github.com/mochivex/WebNest.git
cd WebNest
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

If running in an environment where `gradle` is installed globally without wrapper download access:
```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

## Code Organization

| Package | Responsibility |
| --- | --- |
| `com.example.data` | Room entities/DAO/DB, DataStore preferences, theme & customization codecs |
| `com.example.engine` | ZIP extraction/backup, isolated WebView client, Local HTTP server, SSH tunnel, Sora helpers, health analyzer, offline fixer |
| `com.example.viewmodel` | `WebNestViewModel` centralized reactive state (`StateFlow`) |
| `com.example.ui.theme` | Colors, typography, bundled fonts, centralized motion spec |
| `com.example.ui.components` | Soft Clay 3D primitives, cached shadows, downsampled image cache |
| `com.example.ui.editor` | Sora editor view, TextMate manager, Playground, Symbol bar, Console & Diff sheets |
| `com.example.ui.screens` | Home, Projects, Server, Settings/Appearance/About, WebApp runner |

*(Note: Kotlin `namespace` remains `com.example` internally while `applicationId` is `io.github.mochivex.webnest`.)*

## Submitting a Pull Request

1. Fork the repository and create a branch (`feat/short-name` or `fix/short-name`).
2. Keep changes focused and modular.
3. Verify `./gradlew :app:assembleDebug` and `./gradlew :app:testDebugUnitTest` pass cleanly.
4. Open a Pull Request using the repository PR template and attach screenshots for UI changes.
