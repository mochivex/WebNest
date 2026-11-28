# Third-Party Notices — WebNest

WebNest incorporates open-source libraries, grammars, and typefaces. All respective copyrights and license terms belong to their original authors.

## Open-Source Libraries

| Library | Artifact / Upstream | License | Usage in WebNest |
| --- | --- | --- | --- |
| AndroidX Core, Activity, Lifecycle, Biometric, ProfileInstaller | `androidx.*` | Apache-2.0 | Core Android compatibility, Compose integration, biometrics, baseline startup profiles |
| Jetpack Compose & Material 3 | `androidx.compose.*` | Apache-2.0 | Declarative UI toolkit, Material 3 & Soft Clay 3D components, icons |
| AndroidX Room | `androidx.room:room-*` | Apache-2.0 | Local SQLite project metadata persistence |
| AndroidX DataStore Preferences | `androidx.datastore:datastore-preferences` | Apache-2.0 | Local non-blocking preference storage |
| Kotlin & KotlinX Coroutines | `org.jetbrains.kotlin`, `kotlinx-coroutines-*` | Apache-2.0 | Language runtime and asynchronous structured concurrency |
| Sora Code Editor & Language TextMate | `io.github.rosemoe:editor`, `language-textmate` | LGPL-3.0 | Native code editor widget, cursor/selection handling, TextMate grammar engine |
| Coil Compose | `io.coil-kt:coil-compose` | Apache-2.0 | Asynchronous, downsampled image decoding and memory/disk caching |
| OkHttp | `com.squareup.okhttp3:okhttp` | Apache-2.0 | User-initiated GitHub repository / remote ZIP downloads and offline asset caching |
| JSch (mwiede fork) | `com.github.mwiede:jsch` | BSD-3-Clause | Pure-Java SSH2 client for optional Share Online reverse tunnels |
| Android Core Library Desugaring | `com.android.tools:desugar_jdk_libs` | GPL-2.0 with Classpath Exception | Modern Java standard APIs on Android 7.0+ (API 24+) |
| JUnit 4 | `junit:junit` | EPL-1.0 | Local JVM unit testing |

## Bundled Typography (`app/src/main/res/font/`)

| Font File | Typeface | License | Usage |
| --- | --- | --- | --- |
| `jetbrains_mono.ttf` | JetBrains Mono | SIL Open Font License 1.1 (OFL-1.1) | Code editor, diagnostics, paths, badges |
| `space_grotesk.ttf` | Space Grotesk | SIL Open Font License 1.1 (OFL-1.1) | Display & geometric UI typography option |
| `plus_jakarta_sans.ttf` | Plus Jakarta Sans | SIL Open Font License 1.1 (OFL-1.1) | Default rounded UI typography |
| `playfair_display.ttf` | Playfair Display | SIL Open Font License 1.1 (OFL-1.1) | Optional editorial serif UI typography |
| `noto_sans_bengali.ttf` | Noto Sans Bengali | SIL Open Font License 1.1 (OFL-1.1) | Crisp Bengali script rendering & UI font option |

## Bundled Syntax Grammars (`app/src/main/assets/textmate/`)

- TextMate language grammars and configurations (`html`, `css`, `javascript`, `json`, `markdown`) and editor theme definitions (`dracula`, `monokai`, `solarized_light`, `studio_dark`, `studio_light`) used by Sora Editor's `language-textmate` module.
