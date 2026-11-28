<div align="center">

<img src="docs/assets/banner/hero-banner.png" alt="WebNest — অ্যান্ড্রয়েডের জন্য অফলাইন HTML/CSS/JS স্টুডিও, কোড এডিটর এবং লোকাল সার্ভার" width="100%" />

<br />
<br />

<img src="docs/assets/logo/logo-256.png" alt="WebNest অ্যাপ আইকন" width="96" height="96" />

# WebNest

**আপনার HTML, CSS এবং JavaScript প্রোজেক্টগুলোকে অ্যান্ড্রয়েডে বিচ্ছিন্ন অফলাইন ওয়েব অ্যাপ হিসেবে চালান — Sora + TextMate এডিটরে কোড করুন, লাইভ প্রিভিউ দেখুন এবং Wi-Fi LAN বা SSH টানেলে শেয়ার করুন।**

[![ভার্সন](https://img.shields.io/badge/Version-v1.0.0-5F6DF2?style=for-the-badge)](https://github.com/mochivex/WebNest/releases)
[![অ্যান্ড্রয়েড](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%E2%80%9336)-1E9E75?style=for-the-badge)](https://developer.android.com/)
[![কটলিন](https://img.shields.io/badge/Kotlin-2.4.21%20%E2%80%A2%20Compose-A788F5?style=for-the-badge)](https://kotlinlang.org/)
[![অফলাইন](https://img.shields.io/badge/Offline--First-Zero%20Tracking-56B4F9?style=for-the-badge)](PRIVACY.md)
[![লাইসেন্স](https://img.shields.io/badge/License-MIT-DF742B?style=for-the-badge)](LICENSE)

[ফিচারসমূহ](#ফিচারসমূহ) • [স্ক্রিনশট](#স্ক্রিনশট) • [কীভাবে কাজ করে](#কীভাবে-কাজ-করে) • [আর্কিটেকচার](#আর্কিটেকচার-ও-কোডবেস) • [অনুমতি ও প্রাইভেসি](#অনুমতি-ও-গোপনীয়তা) • [ইনস্টলেশন ও বিল্ড](#ইনস্টলেশন-ও-কুইক-স্টার্ট) • [রোডম্যাপ](#রোডম্যাপ) • [English README](README.md)

</div>

---

## মূল সমস্যা ও কেন WebNest তৈরি করা হয়েছে

মোবাইলে ওয়েব ডেভেলপার, শিক্ষার্থী বা AI-সহায়তায় তৈরি ছোট-বড় HTML/CSS/JS অ্যাপ চালাতে গেলে সাধারণত চারটি সমস্যায় পড়তে হয়:

১. **ব্রাউজারে `file://` দিয়ে চালালে আধুনিক ওয়েব অ্যাপ ভেঙে যায়:** রিলেটিভ পাথ, ES মডিউল, অ্যাসেট রাউটিং এবং `localStorage` / `IndexedDB` ঠিকমতো আলাদা থাকে না।  
২. **ভালো কোড এডিটর ও লাইভ প্রিভিউ একসাথে পাওয়া যায় না:** বেশিরভাগ মোবাইল এডিটর কেবল সাধারণ টেক্সট বক্স, যেখানে সিনট্যাক্স হাইলাইটিং বা প্রোগ্রামিং সিম্বল বার থাকে না।  
৩. **ল্যাপটপ ছাড়া অন্য ডিভাইসে টেস্ট করা কঠিন:** লোকাল HTTP সার্ভার এবং ব্রাউজার কনসোল না থাকলে রেসপন্সিভ ডিজাইন বা JS ত্রুটি বোঝা কষ্টকর।  
৪. **অফলাইন টুলে ট্র্যাকিং থাকা উচিত নয়:** কোড এবং প্রোজেক্ট ফাইল সম্পূর্ণ নিজের ডিভাইসে নিরাপদ থাকা উচিত, কোনো বিজ্ঞাপন বা গোপন টেলিমেট্রি ছাড়াই।

**WebNest কটলিন ও জেটপ্যাক কম্পোজে এই সবগুলোর সমাধান দেয়**: প্রতিটি প্রোজেক্ট নিজস্ব সিনথেটিক লোকাল HTTPS অরিজিনে (`https://proj-<id>.webnest.local/`) কাস্টম রিকোয়েস্ট ইন্টারসেপ্টরের (`LocalProjectWebViewClient.shouldInterceptRequest`) মাধ্যমে রান হয়, **Sora + TextMate** এডিটরে কোড করা যায় এবং Wi-Fi LAN বা SSH টানেলে শেয়ার করা যায়।

---

## ফিচারসমূহ

| আইকন | মডিউল | কোডে বাস্তবায়িত প্রকৃত সুবিধাসমূহ |
| :---: | :--- | :--- |
| <img src="docs/assets/icons/import.svg" width="38" alt="Import" /> | **স্মার্ট প্রোজেক্ট ইম্পোর্টার** | `.zip` আর্কাইভ, একক `.html`/`.htm` ফাইল, **অ্যান্ড্রয়েড Open-With / Share** ইন্টেন্ট, **GitHub পাবলিক রিপো** (ব্রাঞ্চ নির্বাচনসহ), ডাইরেক্ট ZIP/HTML URL, **AI Markdown কোড-ব্লক পার্সার** (ফাইলের নাম ও ভাষা শনাক্তকরণসহ), খালি প্রোজেক্ট এবং ৪টি স্টার্টার টেমপ্লেট। ডুপ্লিকেট প্রোজেক্ট কনফ্লিক্ট সমাধানের সুবিধা। |
| <img src="docs/assets/icons/sandbox.svg" width="38" alt="Sandbox" /> | **আইসোলেটেড WebView রানটাইম ও ডায়াগনস্টিকস** | কাস্টম রিকোয়েস্ট ইন্টারসেপ্টরের (`LocalProjectWebViewClient.shouldInterceptRequest`) মাধ্যমে প্রাইভেট স্টোরেজ থেকে প্রতিটি প্রোজেক্টের জন্য আলাদা অরিজিনে (`https://proj-<id>.webnest.local/`) ফাইল পরিবেশন করে। প্রতি প্রোজেক্টে আলাদা এন্ট্রি ফাইল, ফুলস্ক্রিন, ওরিয়েন্টেশন, কিপ-স্ক্রিন-অন, হার্ডওয়্যার পারমিশন গেট (ক্যামেরা, মাইক, লোকেশন), হোম-স্ক্রিন শর্টকাট, স্ক্রিনশট ক্যাপচার, আইসোলেটেড সাইট স্টোরেজ দেখা ও ক্লিয়ার, **প্রোজেক্ট হেলথ অ্যানালাইজার**, **অফলাইন CDN ফিক্সার** এবং **WebP ইমেজ অপটিমাইজার**। |
| <img src="docs/assets/icons/editor.svg" width="38" alt="Editor" /> | **প্রো কোড এডিটর ও লাইভ প্লেগ্রাউন্ড** | **Sora Code Editor (`0.23.7`) + TextMate গ্রামার** (`HTML`, `CSS`, `JS`, `JSON`, `Markdown`) ও ৫টি এডিটর থিম। ৩-প্যান HTML/CSS/JS প্লেগ্রাউন্ড, মাল্টি-ট্যাব প্রোজেক্ট IDE, ফাইল/ফোল্ডার ম্যানেজার (HTML-এ নতুন CSS/JS অটো-লিংকিংসহ), কিবোর্ডের ঠিক ওপরে **সিম্বল বার**, **Emmet** এক্সপ্যানশন, কোড ফরম্যাটার, Find & Replace, **ভার্সন হিস্ট্রি ও Diff রিভিউ**, AI কনটেক্সট কপি এবং **ইন-অ্যাপ ওয়েব কনসোল**। |
| <img src="docs/assets/icons/server.svg" width="38" alt="Server" /> | **লোকাল HTTP/1.1 সার্ভার ও অনলাইন টানেল** | ফোরগ্রাউন্ড `ServerSocket` HTTP/1.1 সার্ভার—সব প্রোজেক্ট বা লাইভ প্লেগ্রাউন্ড সার্ভ করার জন্য। কাস্টম পোর্ট, Wi-Fi LAN বাইন্ডিং, ঐচ্ছিক **Wi-Fi PIN অথেনটিকেশন**, অটো-স্টপ টাইমার, **SSE লাইভ হট রিলোড**, **রিমোট ব্রাউজার কনসোল**, রিকোয়েস্ট লগ, QR কোড এবং **JSch SSH রিভার্স টানেল** (`Auto`, `localhost.run`, `free.pinggy.io`, `serveo.net`)। |
| <img src="docs/assets/icons/theme.svg" width="38" alt="Theme" /> | **Soft Clay 3D ডিজাইন ও গভীর কাস্টমাইজেশন** | ক্যাশড শ্যাডোসহ (`drawWithCache`) Soft Clay 3D UI এবং ৩টি **পারফরম্যান্স মোড** (`OFF` / `BALANCED` / `MAX`)। ৮+ থিম বান্ডেল, লাইট/ডার্ক/AMOLED/ডায়নামিক কালার, কাস্টম HSV/Hex অ্যাক্সেন্ট, ৪টি কার্ড স্টাইল, কর্নার রেডিয়াস, শ্যাডো গভীরতা, ৫টি ফন্ট (**Noto Sans Bengali** সহ), কাস্টম ওয়ালপেপার (ব্লার/ডিম), হোম লেআউট অর্ডার এবং JSON সেটিংস এক্সপোর্ট/ইম্পোর্ট। |
| <img src="docs/assets/icons/security.svg" width="38" alt="Security" /> | **ওয়ার্কস্পেস নিরাপত্তা ও লক ভল্ট** | অ্যাপ লক এবং প্রোজেক্ট ভল্ট লক (পিন, পাসওয়ার্ড, অ্যান্ড্রয়েডেক্স `BiometricPrompt`), অটো-লক টাইমআউট, হিডেন প্রোজেক্ট ভল্ট, **ইনকগনিটো লঞ্চ**, ক্লিপবোর্ড অটো-ক্লিয়ার, `FLAG_SECURE` স্ক্রিনশট ব্লকিং, **Strict Offline Sandbox** এবং ক্র্যাশ রিকভারি স্ক্রিন। |
| <img src="docs/assets/icons/backup.svg" width="38" alt="Backup" /> | **পোর্টেবল ব্যাকআপ ও ট্র্যাশ রিকভারি** | পুরো ওয়ার্কস্পেস পোর্টেবল `.zip` ফাইলে ব্যাকআপ ও রিস্টোর করার সুবিধা, ব্যাকআপ রিমাইন্ডার এবং ডিলিট হওয়া ফাইল/প্রোজেক্ট পুনরায় ফেরত আনার জন্য রিসাইকেল বিন। |

---

## স্ক্রিনশট

> [!NOTE]
> [`docs/assets/screenshots/raw/`](docs/assets/screenshots/raw/README.md) ফোল্ডারে আসল ডিভাইসের স্ক্রিনশট যোগ না করা পর্যন্ত নিচে Soft Clay প্লেসহোল্ডার প্রিভিউ দেখানো হচ্ছে। আসল স্ক্রিনশট রেখে `python3 docs/tools/frame_screenshots.py` চালালেই সব ফ্রেম স্বয়ংক্রিয়ভাবে আপডেট হবে।

<div align="center">

### মূল শোকেস কোলাজ — হোম, লাইভ প্লেগ্রাউন্ড ও লোকাল সার্ভার
<img src="docs/assets/screenshots/framed/hero-collage.png" alt="WebNest 3-Phone Showcase Collage" width="92%" />

### Soft Clay লাইট এবং ডার্ক / AMOLED থিম তুলনা
<img src="docs/assets/screenshots/framed/dark-light-pair.png" alt="WebNest Light vs Dark Pair" width="84%" />

### ওয়ার্কফ্লো স্ট্রিপ — ইম্পোর্ট, রানার, মাল্টি-ট্যাব IDE ও ভল্ট লক
<img src="docs/assets/screenshots/framed/feature-strip.png" alt="WebNest 4-Screen Strip" width="96%" />

</div>

<details>
<summary><strong>১০টি আলাদা ফ্রেম করা স্ক্রিন দেখুন</strong></summary>

<br />

| হোম ও প্রোজেক্টস | ইম্পোর্ট ও রানার | এডিটর ও প্লেগ্রাউন্ড | IDE ও সার্ভার | থিম ও নিরাপত্তা |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/assets/screenshots/framed/01-home.png" width="170" alt="01 Home" /><br /><sub>**০১ — হোম ড্যাশবোর্ড**</sub> | <img src="docs/assets/screenshots/framed/03-import.png" width="170" alt="03 Import" /><br /><sub>**০৩ — স্মার্ট ইম্পোর্টার**</sub> | <img src="docs/assets/screenshots/framed/05-editor-home.png" width="170" alt="05 Editor Hub" /><br /><sub>**০৫ — এডিটর হাব**</sub> | <img src="docs/assets/screenshots/framed/07-project-ide.png" width="170" alt="07 Project IDE" /><br /><sub>**০৭ — প্রোজেক্ট IDE**</sub> | <img src="docs/assets/screenshots/framed/09-appearance.png" width="170" alt="09 Appearance" /><br /><sub>**০৯ — কাস্টমাইজেশন**</sub> |
| <img src="docs/assets/screenshots/framed/02-projects.png" width="170" alt="02 Projects" /><br /><sub>**০২ — প্রোজেক্ট লাইব্রেরি**</sub> | <img src="docs/assets/screenshots/framed/04-runner.png" width="170" alt="04 Runner" /><br /><sub>**০৪ — আইসোলেটেড রানার**</sub> | <img src="docs/assets/screenshots/framed/06-playground.png" width="170" alt="06 Playground" /><br /><sub>**০৬ — লাইভ প্লেগ্রাউন্ড**</sub> | <img src="docs/assets/screenshots/framed/08-server.png" width="170" alt="08 Server" /><br /><sub>**০৮ — লোকাল সার্ভার**</sub> | <img src="docs/assets/screenshots/framed/10-lock.png" width="170" alt="10 Lock" /><br /><sub>**১০ — ভল্ট ও ব্যাকআপ**</sub> |

</details>

---

## কীভাবে কাজ করে

```mermaid
flowchart LR
    A["ইনপুট সোর্স\nZIP • HTML • GitHub রিপো\nAI Markdown • টেমপ্লেট"] --> B["স্যানিটাইজার ও এক্সট্রাক্টর\nপাথ ট্র্যাভার্সাল প্রতিরোধ\nস্লাগ ও এন্ট্রি শনাক্তকরণ"]
    B --> C[("প্রাইভেট অ্যাপ স্টোরেজ\nRoom মেটাডাটা ও ফাইল")]
    C --> D["আইসোলেটেড রানার\nshouldInterceptRequest\nhttps://proj-<id>.webnest.local/"]
    C --> E["Sora + TextMate স্টুডিও\nপ্লেগ্রাউন্ড ও মাল্টি-ট্যাব IDE\nEmmet • Diff • কনসোল"]
    C --> F["লোকাল HTTP/1.1 সার্ভার\nWi-Fi QR • পিন গেট\nSSE রিলোড • SSH টানেল"]
```

<div align="center">
<img src="docs/assets/diagrams/origin-sandbox.svg" alt="Per-Project Synthetic Origin Isolation Diagram" width="92%" />
</div>

---

## আর্কিটেকচার ও কোডবেস

WebNest পরিষ্কার **MVVM + মডুলার ইঞ্জিন** কাঠামোতে নির্মিত (`৫৬`টি কটলিন ফাইলে মোট `৪২,০৭৪` লাইন কোড):

<div align="center">
<img src="docs/assets/diagrams/architecture.svg" alt="WebNest Architecture Diagram" width="94%" />
</div>

```mermaid
pie showData
    title কোডবেস বিভাজন (৪২,০৭৪ লাইন Kotlin কোড, ৫৬টি ফাইল)
    "ui/screens (স্ক্রিন ও রানার)" : 15786
    "engine (সার্ভার, টানেল, ZIP, স্যান্ডবক্স)" : 7813
    "ui/editor (Sora, TextMate, প্লেগ্রাউন্ড)" : 7116
    "viewmodel (WebNestViewModel)" : 3635
    "data (Room, DataStore, থিম মডেল)" : 2517
    "ui/components (Soft Clay কম্পোনেন্ট)" : 2339
    "root (MainActivity ও ক্র্যাশ ফলব্যাক)" : 1703
    "ui/theme (কালার, ফন্ট, MotionSpec)" : 1165
```

---

## তুলনামূলক তালিকা

| সুবিধা | WebNest | ব্রাউজার (`file://`) | সাধারণ কোডপ্যাড অ্যাপ |
| :--- | :---: | :---: | :---: |
| প্রতিটি প্রোজেক্টের জন্য আলাদা HTTPS অরিজিন (`localStorage` বিচ্ছিন্নতা) | **হ্যাঁ** | শেয়ার্ড / ত্রুটিপূর্ণ | সাধারণত না |
| মাল্টি-ফাইল ZIP, GitHub ব্রাঞ্চ ও AI Markdown ইম্পোর্ট | **হ্যাঁ** | না | বিরল |
| প্রো কোড এডিটর (`Sora` + `TextMate`) ও সিম্বল বার | **হ্যাঁ** | না | সাধারণ `EditText` |
| ৩-প্যান HTML/CSS/JS প্লেগ্রাউন্ড ও লাইভ প্রিভিউ | **হ্যাঁ** | না | প্রাথমিক পর্যায়ের |
| Wi-Fi লোকাল HTTP/1.1 সার্ভার + QR + পিন + SSE হট রিলোড | **হ্যাঁ** | না | না |
| বিল্ট-ইন SSH রিভার্স টানেল (`Share Online`) | **হ্যাঁ** | না | না |
| অফলাইন CDN ফিক্সার + হেলথ অ্যানালাইজার + WebP অপটিমাইজার | **হ্যাঁ** | না | না |
| অ্যাপ/প্রোজেক্ট ভল্ট লক ও সম্পূর্ণ ট্র্যাকিং-মুক্ত ব্যবহার | **হ্যাঁ** | না | বিরল |

---

## অনুমতি ও গোপনীয়তা

WebNest-এ **কোনো বিজ্ঞাপন, অ্যানালিটিক্স বা ব্যাকগ্রাউন্ড ট্র্যাকিং নেই**। [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml)-এর প্রতিটি পারমিশন কেবল নির্দিষ্ট ইউজার ফিচারের জন্য ব্যবহৃত হয়:

| পারমিশন | ধরন | কেন প্রয়োজন | কখন ব্যবহৃত হয় |
| :--- | :--- | :--- | :--- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | নরমাল | GitHub/URL ইম্পোর্ট, অফলাইন CDN ফিক্সার, LAN/SSH টানেল | কেবল ইউজারের সরাসরি অনুরোধে |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | নরমাল | ব্যাকগ্রাউন্ডে লোকাল HTTP/1.1 সার্ভার সচল রাখা | কেবল লোকাল সার্ভার চালু থাকলে |
| `POST_NOTIFICATIONS` | রানটাইম | সার্ভার স্ট্যাটাস ও Stop অ্যাকশন নোটিফিকেশন দেখানো | সার্ভার চালুর সময় (Android 13+) |
| `com.android.launcher.permission.INSTALL_SHORTCUT` | নরমাল | প্রোজেক্টকে অ্যান্ড্রয়েড হোম স্ক্রিনে পিন করা | *Create Shortcut* চাপলে |
| `CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | রানটাইম | HTML5 অ্যাপের WebRTC/Geolocation সাপোর্ট | অ্যান্ড্রয়েড ও প্রোজেক্ট-ভিত্তিক অনুমতির পর |
| `USE_BIOMETRIC` | নরমাল | `BiometricPrompt` দিয়ে অ্যাপ বা প্রোজেক্ট ভল্ট আনলক | কেবল বায়োমেট্রিক লক চালু করলে |

> বিস্তারিত জানতে দেখুন: [PRIVACY.md](PRIVACY.md), [TERMS.md](TERMS.md), এবং [DISCLAIMER.md](DISCLAIMER.md)।

---

## ইনস্টলেশন ও কুইক স্টার্ট

### পদ্ধতি ১ — APK ইনস্টল (সহজ উপায়)
১. [**GitHub Releases**](https://github.com/mochivex/WebNest/releases) থেকে `WebNest-debug.apk` ডাউনলোড করুন।  
২. অ্যান্ড্রয়েডে ইনস্টল করে **+ New** বাটনে ট্যাপ করুন বা সরাসরি **Editor** ট্যাবে গিয়ে প্লেগ্রাউন্ড শুরু করুন।

### পদ্ধতি ২ — সোর্স কোড থেকে বিল্ড (Android Studio / Termux / Linux)
```bash
git clone https://github.com/mochivex/WebNest.git
cd WebNest

# ডিবাগ APK বিল্ড করুন
./gradlew :app:assembleDebug

# JVM ইউনিট টেস্ট চালান
./gradlew :app:testDebugUnitTest
```
*প্রয়োজনীয়তা: JDK 17 এবং Android SDK Platform 36 (`minSdk 24`)।*

---

## টেক স্ট্যাক

| স্তর | প্রযুক্তি ও ভার্সন | ভূমিকা |
| :--- | :--- | :--- |
| ভাষা ও বিল্ড | Kotlin `2.4.21` • AGP `9.1.1` • Gradle `9.3.1` | অ্যাপ লজিক ও KSP কম্পাইলেশন |
| UI ফ্রেমওয়ার্ক | Jetpack Compose (BOM `2024.09.00`) • Material 3 | এজ-টু-এজ Soft Clay 3D ইন্টারফেস |
| কোড এডিটর | Sora Editor + Language TextMate (`0.23.7`) | সিনট্যাক্স হাইলাইটিং ও কোড এডিটিং |
| লোকাল স্টোরেজ | AndroidX Room `2.7.0` • DataStore `1.1.7` | প্রোজেক্ট মেটাডাটা ও সেটিংস সংরক্ষণ |
| নেটওয়ার্ক ও টানেল | OkHttp `4.10.0` • JSch `2.28.7` | GitHub/ZIP ডাউনলোড ও SSH রিভার্স টানেল |
| মিডিয়া ও নিরাপত্তা | Coil `2.7.0` • ProfileInstaller `1.4.1` • Biometric `1.1.0` | ইমেজ ক্যাশিং, স্টার্টআপ প্রোফাইল ও ভল্ট লক |

---

## রোডম্যাপ

```mermaid
timeline
    title WebNest রিলিজ ও ভবিষ্যৎ পরিকল্পনা
    v1.0.0 (প্রকাশিত) : আইসোলেটেড সিনথেটিক অরিজিন
                      : Sora + TextMate প্লেগ্রাউন্ড ও প্রোজেক্ট IDE
                      : লোকাল HTTP/1.1 সার্ভার, Wi-Fi পিন ও SSH টানেল
                      : Soft Clay 3D কাস্টমাইজেশন ও বায়োমেট্রিক ভল্ট
    পরবর্তী (পরিকল্পিত) : HTML-থেকে-স্বতন্ত্র APK বিল্ডার
                      : এক-ট্যাপ GitHub Pages পাবলিশার
                      : কাস্টম TextMate গ্রামার লোডার
                      : ট্যাবলেট মাল্টি-উইন্ডো স্প্লিট প্রিভিউ
```

| ফিচার | অবস্থা | নোট |
| :--- | :---: | :--- |
| অফলাইন ZIP / HTML / GitHub / AI Paste ইম্পোর্ট | **প্রকাশিত (v1.0.0)** | সম্পূর্ণ কার্যকর |
| Sora + TextMate IDE, প্লেগ্রাউন্ড, Diff ও কনসোল | **প্রকাশিত (v1.0.0)** | সম্পূর্ণ কার্যকর |
| লোকাল HTTP/1.1 সার্ভার, পিন গেট, SSE রিলোড ও SSH টানেল | **প্রকাশিত (v1.0.0)** | সম্পূর্ণ কার্যকর |
| Soft Clay 3D থিম, বাংলা ফন্ট ও ভল্ট লক | **প্রকাশিত (v1.0.0)** | সম্পূর্ণ কার্যকর |
| HTML-থেকে-APK প্যাকার | **পরিকল্পিত (Planned)** | ভবিষ্যৎ আপডেটের জন্য |
| GitHub Pages ডাইরেক্ট পাবলিশার | **পরিকল্পিত (Planned)** | ভবিষ্যৎ আপডেটের জন্য |

---

## সচরাচর জিজ্ঞাসিত প্রশ্ন (FAQ)

<details>
<summary><strong>WebNest ব্যবহার করতে কি ইন্টারনেট বা অ্যাকাউন্ট লাগে?</strong></summary>

না। WebNest সম্পূর্ণ অফলাইনে কাজ করে এবং সব ডেটা ফোনের প্রাইভেট স্টোরেজে সংরক্ষিত থাকে। কেবল GitHub রিপো ইম্পোর্ট, অফলাইন CDN ফিক্সার বা Share Online SSH টানেল চালালে আপনার অনুমতি সাপেক্ষে ইন্টারনেট ব্যবহৃত হয়।

</details>

<details>
<summary><strong>কেন <code>file://</code>-এর বদলে আলাদা <code>https://proj-&lt;id&gt;.webnest.local/</code> অরিজিন ব্যবহার করা হয়েছে?</strong></summary>

`file://` দিয়ে চালালে সব অ্যাপ একই গ্লোবাল অরিজিন শেয়ার করে এবং আধুনিক JS মডিউল বা রিলেটিভ পাথ ভেঙে যায়। WebNest নিজস্ব কাস্টম রিকোয়েস্ট ইন্টারসেপ্টর (`LocalProjectWebViewClient.shouldInterceptRequest`)-এর মাধ্যমে প্রাইভেট স্টোরেজ থেকে ফাইল পরিবেশন করে প্রতিটি প্রোজেক্টের `localStorage` ও `IndexedDB` সম্পূর্ণ আলাদা ও নিরাপদ রাখে।

</details>

<details>
<summary><strong>অ্যাপ আনইনস্টল করলে কি প্রোজেক্টগুলো মুছে যাবে?</strong></summary>

হ্যাঁ, অ্যান্ড্রয়েডের নিয়ম অনুযায়ী অ্যাপ আনইনস্টল করলে প্রাইভেট স্টোরেজ মুছে যায়। তাই আগে থেকেই **Settings > Backup** থেকে পূর্ণ ওয়ার্কস্পেসের `.zip` ব্যাকআপ এক্সপোর্ট করে রাখুন।

</details>

<details>
<summary><strong>Soft Clay UI কি বাংলা ফন্ট সাপোর্ট করে?</strong></summary>

হ্যাঁ! অ্যাপের ভেতরেই **Noto Sans Bengali** ফন্ট (`app/src/main/res/font/noto_sans_bengali.ttf`) যুক্ত রয়েছে এবং Appearance সেটিংস থেকে ফন্ট পরিবর্তন করা যায়।

</details>

---

## অবদান, নিরাপত্তা ও আইনি নথি

- কন্ট্রিবিউট করতে [CONTRIBUTING.md](CONTRIBUTING.md) ও [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) পড়ুন।
- নিরাপত্তা সংক্রান্ত দুর্বলতা জানাতে [SECURITY.md](SECURITY.md) অনুসরণ করুন।
- আরও দেখুন: [PRIVACY.md](PRIVACY.md), [TERMS.md](TERMS.md), [DISCLAIMER.md](DISCLAIMER.md), [CHANGELOG.md](CHANGELOG.md), ও [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)।

---

## লাইসেন্স ও ডেভেলপার

<div align="center">

[**MIT License**](LICENSE)-এর অধীনে প্রকাশিত।  
তৈরি করেছেন [**mochivex**](https://github.com/mochivex) — *বাংলাদেশি স্বাধীন ডেভেলপার, অফলাইন-ফার্স্ট ওয়েব ও অ্যান্ড্রয়েড টুল নির্মাতা।*

**প্যাকেজ আইডি:** `io.github.mochivex.webnest` • **রিপোজিটরি:** [github.com/mochivex/WebNest](https://github.com/mochivex/WebNest)

</div>
