# Security Policy — WebNest

## Supported Versions

| Version | Supported |
| ------- | --------- |
| 1.0.x   | Yes       |

## Security Architecture Highlights

- **Per-Project Origin Isolation:** Projects run inside Android WebView under isolated synthetic HTTPS origins (`https://proj-<slug>.webnest.local/`) served via `WebViewAssetLoader`, preventing cross-project `localStorage` and `IndexedDB` leakage.
- **Path Traversal Protection:** ZIP extraction, relative path resolution, and Local HTTP Server file serving canonicalize paths and block directory escapes (`..`).
- **Strict Offline Sandbox:** Enabled optionally per global security configuration to block external remote script/network requests inside the offline runner.
- **Local Workspace Lock:** App Lock and Per-Project Vault Lock store salted cryptographic hashes locally and support AndroidX `BiometricPrompt`.
- **Wi-Fi Server Auth:** Optional Wi-Fi PIN gate (`/__webnest/auth`) issues local HTTP session cookies before serving LAN traffic, paired with automatic server stop timers.
- **Zero Telemetry:** No analytics, crash upload beacons, or hidden remote endpoints exist in the app.

## Reporting a Vulnerability

If you discover a security vulnerability (for example: path traversal in ZIP import or HTTP server routing, origin isolation bypass, XSS in WebNest error/auth pages, or lock bypass):

1. **Do not open a public issue with exploit details first.**
2. Use GitHub's **Private Vulnerability Reporting** (**Security -> Advisories -> Report a vulnerability**) on [github.com/mochivex/WebNest/security/advisories](https://github.com/mochivex/WebNest/security/advisories), or open a minimal contact issue requesting a private channel if Advisories are disabled.
3. Include the affected WebNest version, reproduction steps, and potential impact.

We aim to acknowledge reports within **72 hours** and ship a fix as promptly as possible.
