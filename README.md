# DDTube

An ad-free YouTube client for Android TV and Google TV.

DDTube is **SmartTube 32.85 with DDTube branding and packaging**. It is not a redesign.
The interface, navigation, player and remote behaviour are upstream SmartTube, unchanged
and intentionally so: that engine is what makes ad-free playback of your own YouTube
account work, and replacing parts of it only risks breaking it.

Upstream: [SmartTube](https://github.com/yuliskov/SmartTube) (MIT).

**DDTube is unofficial and is not affiliated with, endorsed by, or produced by Google LLC
or YouTube.** See [NOTICE.md](NOTICE.md).

---

## Install

On a TCL Google TV, open **Downloader by AFTVnews** and enter:

```
https://github.com/arjunhanvi/DD/releases/latest/download/DDTube-universal.apk
```

Full instructions, including ADB and USB: [INSTALL.md](INSTALL.md).

DDTube uses the application ID `com.arjunhanvi.ddtube`, so it installs **alongside** the
official YouTube app and SmartTube and replaces neither.

---

## What DDTube is

Everything SmartTube does, under a DDTube identity:

- Sign in with your own Google / YouTube account
- Your home feed, recommendations, subscriptions, playlists and watch history
- Search, channels, chapters, captions, quality selection, playback speed
- Ad-free playback via direct stream extraction
- SponsorBlock, ContentBlock and DeArrow
- ExoPlayer with SABR and DASH, Cronet with OkHttp fallback

## What DDTube changes

Only four things, none of which touch the interface:

1. **Identity** — name `DDTube`, application ID `com.arjunhanvi.ddtube`, and original
   DDTube launcher icon, TV banner and logo.
2. **No upstream telemetry** — upstream shipped a `google-services.json` for the
   `smarttube-tv` Firebase project, so DDTube crash reports would have gone to the
   upstream author's account. It and the Crashlytics dependency are removed.
3. **In-app links** point at this repository instead of upstream's channels.
4. **Settings migration** — DDTube's package IDs are added to the backup/restore list
   alongside SmartTube's, so an existing SmartTube install can be restored into DDTube
   via *Settings → Backup and restore*.

### What DDTube is *not*

DDTube does **not** modify, replace or repackage Google's official YouTube application,
and does not run Google's proprietary YouTube interface. Google's APK is signed by Google
and is untouched. DDTube is a separate app that reaches the same YouTube content through
SmartTube's own extraction layer, with SmartTube's interface.

---

## Status — what is and is not verified

**Verified**
- Release and debug builds succeed.
- `aapt` confirms package `com.arjunhanvi.ddtube`, label `DDTube`, Leanback launcher
  activity, and `arm64-v8a` + `armeabi-v7a`.
- The release APK is signed (v1 + v2); fingerprint in [docs/SIGNING.md](docs/SIGNING.md).
- `git diff` confirms **zero** changes to MediaServiceCore, SharedModules, the ExoPlayer
  fork, the Leanback fork, SponsorBlock or ContentBlock. These behave exactly as upstream
  SmartTube 32.85 because they are byte-identical to it.

**Not verified**
- **Nothing has been tested on a television.** No Android TV hardware was available.
  Account sign-in, content loading, search, subscriptions, playlists, playback, ad
  blocking, SponsorBlock and remote navigation are all **untested at runtime** by this
  project. They are unmodified upstream code, which is a strong reason to expect them to
  work — but that is reasoning, not a test result.
- No performance baseline exists. A device-side harness is included at
  [tools/benchmark](tools/benchmark) but has never been run.
- Network and buffering values are unchanged from upstream, deliberately.

---

## Building

Requires **JDK 17** (Gradle 7.5 rejects newer) and Android SDK platform 34.

```powershell
$env:JAVA_HOME = "<path-to-jdk-17>"
.\gradlew.bat assembleStstableRelease
```

Outputs land in `smarttubetv/build/outputs/apk/ststable/release/` as `DDTube-<abi>.apk`.

Release signing reads `keystore.properties` from the repository root. That file and the
keystore are gitignored and must never be committed — see [docs/SIGNING.md](docs/SIGNING.md).

---

## Licence

MIT, as upstream. The original copyright and permission notice are preserved verbatim in
[LICENSE](LICENSE) and [.reuse/dep5](.reuse/dep5).
