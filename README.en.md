# Origin AtomicLyric — Maintenance Discontinued

> Due to limited time for personal matters, development and maintenance of this module are discontinued effective immediately. No further issue reports or compatibility requests will be accepted.
>
> This is an LSPosed module. Its source code is fully available on GitHub under GPL-3.0. Anyone is free to fetch, modify, build and redistribute it; further use and maintenance are the responsibility of the user.
>
> Thank you for the feedback and support during its lifetime.

---

<p align="center">
  <a href="README.md">简体中文</a> · <strong>English</strong>
</p>

<h1 align="center">Origin AtomicLyric</h1>

<p align="center">
  <strong>Bring lyrics into the vivo OriginOS atom island.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-15%2B-3DDC84?style=flat-square" alt="Android 15+" />
  <img src="https://img.shields.io/badge/ABI-arm64--v8a-64748B?style=flat-square" alt="arm64-v8a" />
  <img src="https://img.shields.io/badge/LSPosed-API%20102-6D28D9?style=flat-square" alt="LSPosed API 102" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-2563EB?style=flat-square" alt="GPL-3.0 license" /></a>
</p>

<p align="center">
  <a href="https://github.com/ENDDREAM-ZM/Origin-AtomicLyric/releases"><strong>Download</strong></a> ·
  <a href="#preview">Screenshots</a> ·
  <a href="https://github.com/ENDDREAM-ZM/Origin-AtomicLyric/issues">Issues</a>
</p>

---

Origin AtomicLyric is an LSPosed module for the **vivo OriginOS atom island**. It works as a receiver for **SuperLyric**, obtains the full track and lyric data over Binder, and injects it into the system UI plugin's island templates.

The module only targets `com.vivo.systemuiplugin`, does not modify music apps, and uploads no data.

> [!IMPORTANT]
> Enable [SuperLyric](https://github.com/HChenX/SuperLyric) in LSPosed as well. Origin AtomicLyric only receives and renders lyrics.

<a id="preview"></a>
## Screenshots

<p align="center">
  <a href="assets/screenshots/island.jpg"><img src="assets/screenshots/island.jpg" alt="Atom island lyrics" width="100%" /></a>
</p>
<p align="center">
  <sub><strong>Atom island</strong> · left/right lyrics · title and vocals · camera clearance</sub>
</p>

<p align="center">
  <a href="assets/screenshots/app-pages.jpg"><img src="assets/screenshots/app-pages.jpg" alt="App screens" width="100%" /></a>
</p>
<p align="center">
  <sub><strong>App screens</strong> · Home · Island · Settings · About</sub>
</p>

Click an image to view the original. Screenshots come from different devices and configurations.

## Features

| Area | Description |
| :--- | :--- |
| **Lyric source** | Receives title, artist and lyrics over the SuperLyric Binder API, updating on track changes |
| **Island layout** | Left and right slots can show title, artist, album, current lyric or next line independently |
| **Typography** | Font size, multi-line scale, weight, italic, narrow Latin font, karaoke colouring |
| **Scrolling & animation** | Speed, delay, loop and multiple lyric transition animations |
| **Camera clearance** | Calculates inner margins from the system cutout and vendor `mCenterCutout` |
| **Configuration** | One-tap backup and restore of every setting |
| **Diagnostics** | Log level, log viewer and full log export |

## Quick start

1. Install the `Origin-AtomicLyric` APK.
2. Enable the module in LSPosed. Its scope is fixed to `com.vivo.systemuiplugin`; no manual selection is needed.
3. Enable [SuperLyric](https://github.com/HChenX/SuperLyric) in LSPosed.
4. Tap the restart button in the top-right corner of the home page to restart the island component once.
5. Play music and adjust the island layout and typography as needed.

## Compatibility

- System: OriginOS 5/6/7
- ABI: arm64-v8a
- Support: Android 15 and above
- Framework: LSPosed / libxposed API 102

Injection is limited to the `:island` process of `com.vivo.systemuiplugin`. Other ROMs and non-OriginOS devices are not supported.

## Development and building

Requires JDK 21 and Android SDK (compileSdk 37, buildTools 37.0.0).

```bash
gradle assembleRelease
```

The APK is written to `app/build/outputs/apk/release/app-release.apk`.

Release builds are signed (v3 only) with the keystore described in `keystore.properties` at the repository root:

```properties
storeFile=/path/to/keystore.jks
storePassword=…
keyAlias=…
keyPassword=…
```

Without that file the release build falls back to the debug signature.

## Credits and license

- [libxposed](https://github.com/libxposed/api) — module API and framework service
- [SuperLyric](https://github.com/HChenX/SuperLyric) / [SuperLyricApi](https://github.com/HChenX/SuperLyricApi) — lyric publishing and Binder API
- [Miuix](https://github.com/miuix-kotlin-multiplatform/miuix) — UI components
- [KernelSU](https://github.com/tiann/KernelSU) — glass animation, drag interaction and floating bar implementation reference
- [Jetpack Compose](https://developer.android.com/jetpack/compose) — UI toolkit
- [HyperIsland](https://github.com/1812z/HyperIsland) — colour palettes and implementation reference for the about page gradient

Released under the **GNU General Public License v3.0**. See [LICENSE](LICENSE).
