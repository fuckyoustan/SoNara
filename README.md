<div align="center">
  <img alt="SoNara" src="Assets/logo.png" width="120">

  <h1><img alt="S" src="Assets/logo_mark.png" height="40" align="absmiddle">oNara</h1>

  <h3>A YouTube and YouTube Music client for Android: ad-free, with Google sign-in and a floating player.</h3>

  <p>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
    <a href="https://github.com/fuckyoustan/SoNara/releases"><img alt="Release" src="https://img.shields.io/github/v/release/fuckyoustan/SoNara?include_prereleases"></a>
    <a href="License"><img alt="License: GPL-3.0" src="https://img.shields.io/badge/License-GPL--3.0-blue"></a>
  </p>

  <p>
    SoNara brings YouTube and YouTube Music together in one app built with Jetpack Compose and Material 3.<br>
    No ads, a Home feed that follows your Google account, and a mini player that stays on top of other apps.
  </p>

  <p>
    <a href="https://appsonara.vercel.app/"><b>Website</b></a> ·
    <a href="https://github.com/fuckyoustan/SoNara/releases"><b>Download APK</b></a> ·
    <a href="https://github.com/fuckyoustan/SoNara/issues"><b>Report an issue</b></a>
  </p>
</div>

---

## Why SoNara?

The official app is full of ads, and alternative clients usually split video from music or do not connect to your account. SoNara puts both in one app: one place to watch and listen, with a library, subscriptions and history that stay in step with the real YouTube.

---

## Features

### Google account
- Sign in with your Google account from the profile menu in the header, and sign out at any time
- Add several Google accounts and switch between them without logging out
- Video and music Home feeds follow your account's recommendations
- Library, playlists and subscriptions sync from YouTube
- Subscribing and unsubscribing in SoNara applies on YouTube too; changes that fail to send are retried on the next sync
- Watch history is recorded on the real YouTube, and your YouTube history and "continue watching" show up in SoNara within seconds
- Write comments from the video player and from Shorts
- Without an account SoNara is still fully usable, and it makes no account requests at all

### Video
- High-quality playback through ExoPlayer (Media3) with a resolution picker
- Ad-free
- SponsorBlock, DeArrow and Return YouTube Dislike
- Background playback with the screen off
- Picture-in-Picture and a floating mini player
- Cast to TVs and streaming devices
- Playback speed, chapters, gesture controls and configurable subtitles
- Downloads in VP9, AV1 and standard formats
- Resume from where you left off
- Shorts with a marker
- A green "Members only" mark on paid members-only videos, like the original YouTube

### Music
- A dedicated music player with album art and an audio visualizer
- A music Home with speed dial, pinned songs, albums and playlists, plus swipeable shelves
- Synced lyrics
- A queue you can add to, remove from and reorder
- Shuffle and repeat
- A mini player with previous, play/pause and next
- Age-restricted songs play when you are signed in

### Recommendations (FlowNeuro)
- An on-device recommendation engine
- Learns from what you watch, skip, like and search for, and how long you watch
- Keeps the feed from narrowing to a handful of topics
- A transparency dashboard: see what the algorithm knows and why a video appeared
- Export and import your recommendation profile

### Privacy and appearance
- No ads, analytics or tracking from SoNara
- Your data stays on your device; export or delete it at any time
- Import subscriptions and history from NewPipe
- A red SoNara default theme, with Material You (dynamic colour from your wallpaper), OLED Black and custom themes as options
- Built entirely with Jetpack Compose and Material 3 Expressive: shapes, motion and typography follow the Material guidelines
- A tidy, compact comment section, and an ambient mode around the player

---

## Download

Get the APK from the [Releases](https://github.com/fuckyoustan/SoNara/releases) page. Minimum requirement: Android 8.0.

| Your device | File |
| :--- | :--- |
| Most phones and tablets (64-bit, `arm64-v8a`) | `arm64-v8a` APK |
| Older 32-bit phones (`armeabi-v7a`) | `armeabi-v7a` APK |
| Any device (universal, larger download) | Universal APK |

Not sure? The `arm64-v8a` APK runs on almost every phone, and the universal APK runs on all of them.

### Nightly builds
> ⚠️ Nightly builds are unstable and may contain bugs.

**SoNara Nightly** installs side by side with the regular version as a separate app with its own data.

---

## Building from source

You need JDK 21 and the Android SDK.

```bash
git clone https://github.com/fuckyoustan/SoNara.git
cd SoNara
./gradlew :app:assembleGithubNightly
```

Before opening a PR, run `./gradlew spotlessCheck`, run the unit tests, and add a nightly note in `.github/nightly-notes/`. The full rules are in [AGENTS.md](AGENTS.md).

---

## Acknowledgements

SoNara stands on the work of many projects:

* **[Flow](https://github.com/Flow-Tube/Flow)** by A-EDev: the foundation of this app, including the FlowNeuro recommendation engine.
* **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)** and **[NewPipe](https://github.com/TeamNewPipe/NewPipe)**: YouTube data extraction and the relative-date word lists.
* **[PipePipe](https://codeberg.org/NullPointerException/PipePipe)**: the SABR and InnerTube implementation that guided the streaming path.
* **[Metrolist](https://github.com/MetrolistGroup/Metrolist)**: the reference for the music Home, speed dial, lyrics and music interface style.
* **[LibreTube](https://github.com/LibreTube/LibreTube)**: the reference for SponsorBlock and DeArrow.
* **[ExoPlayer](https://github.com/google/ExoPlayer)**, **[Jetpack Compose](https://developer.android.com/jetpack/compose)** and **[Material Design 3](https://m3.material.io/)**.

---

## License

SoNara is free software under the **GNU General Public License v3 (GPLv3)**. See the [License](License) file.

Copyright © 2025-2026 A-EDev (Flow) and SoNara contributors.

> This license requires any project that uses SoNara code, including the `FlowNeuroEngine` algorithm, to also be open source under the GPLv3.

SoNara is not an official YouTube or Google product and is not affiliated with either.
