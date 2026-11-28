# Privacy Policy — WebNest

**Effective Version:** 1.0.0  
**Author:** [mochivex](https://github.com/mochivex)

## 1. Offline-First Architecture

WebNest operates locally on your device. All imported HTML, CSS, JavaScript, and media files are extracted and stored strictly inside WebNest's private application storage directory. App settings and project metadata are stored locally using Android Room and DataStore Preferences.

## 2. Zero Analytics, Ads, or Tracking

WebNest contains no advertising SDKs, analytics trackers, telemetry beacons, or hidden remote data collection.

## 3. Network Access & Optional Features

Internet access is used solely when you explicitly request an action such as:

- Importing a repository archive or ZIP from GitHub / URL
- Enabling LAN access on the Local HTTP Server or Share Online SSH tunnel
- Opening external documentation/GitHub links from **Settings > About**
- Loading remote resources inside a web project when you disable **Strict Offline Sandbox**

## 4. Sensitive Device Permissions

- **Camera, Microphone, and Location** permissions are declared only so local HTML5 apps you run can use WebRTC/`getUserMedia` or Geolocation after you explicitly grant Android runtime permission and approve the per-project prompt.
- **Biometric authentication** uses AndroidX `BiometricPrompt` to unlock protected workspaces and never leaves your device.
- **Photo Picker** uses Android's zero-permission system media picker (`PickVisualMedia`) for project icons, covers, and wallpapers.

## 5. Contact

Questions or privacy concerns can be submitted at [github.com/mochivex/WebNest/issues](https://github.com/mochivex/WebNest/issues).
