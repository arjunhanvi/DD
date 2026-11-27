# DDTube

An ad-free, YouTube-TV-style client for Android TV and Google TV, built for the living
room and driven entirely by the remote.

DDTube is a derivative of [SmartTube](https://github.com/yuliskov/SmartTube) (MIT). It
keeps SmartTube's playback and extraction engine and rebuilds the identity and interface
around it.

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
official YouTube app and SmartTube rather than replacing either.

---

## What DDTube keeps from upstream

Ad-free playback via direct stream extraction · SponsorBlock · ContentBlock · DeArrow ·
chapters · seek-preview thumbnails · recommendations / Up Next · search with suggestions
and history · subscriptions, playlists and watch history · quality selection, captions and
playback speed · Cronet with OkHttp fallback · SABR and DASH support.

## What DDTube changes

- **Identity** — original DDTube name, mark, launcher icon, TV banner and splash.
- **Theme** — a dark YouTube-TV-inspired palette (`#0F0F0F` / `#FFFFFF` / `#AAAAAA` /
  `#FF0000`), added as a new colour scheme rather than by editing upstream themes, and
  set as the default.
- **Navigation rail** — the sidebar stays on screen as an icon rail and widens on focus,
  instead of sliding entirely off. Implemented with alpha only, so expanding it costs no
  measure/layout pass.
- **No upstream telemetry** — upstream's `google-services.json` pointed at the
  `smarttube-tv` Firebase project, so DDTube crash reports would have gone to the
  upstream author's account. It and the Crashlytics dependency are removed.
- **Remote input model** — a state-based coordinator
  (`PlayerInputCoordinator`) that gives each key exactly one meaning per player state.
  Present and unit-tested; see *Status* below.

---

## Status — read this before trusting any claim

This project distinguishes between what has been **measured or verified** and what has
not. Nothing below is padded.

**Verified**
- Release and debug builds succeed.
- `aapt` confirms package `com.arjunhanvi.ddtube`, label `DDTube`, and a Leanback
  launcher activity.
- `PlayerInputCoordinator` passes 24 JVM unit tests.
- The release APK is signed; the certificate fingerprint is in [docs/SIGNING.md](docs/SIGNING.md).

**Not verified**
- **No on-device testing has been performed.** No Android TV hardware was available
  during development, so the appearance of the rail and theme, D-pad feel, playback,
  buffering and every performance characteristic are unconfirmed on real hardware.
- No performance baseline exists. The harness in
  [tools/benchmark](tools/benchmark) is written and ready but has never been run against
  a device.
- Network and buffering values are **deliberately untouched**: changing them without a
  measured baseline would be guesswork. See
  [docs/stage0-findings.md](docs/stage0-findings.md) for the analysed starting state and
  the specific candidates identified.

---

## Building

Requires **JDK 17** (Gradle 7.5 rejects newer) and Android SDK with platform 34.

```powershell
$env:JAVA_HOME = "<path-to-jdk-17>"
.\gradlew.bat assembleStstableRelease
```

Outputs land in `smarttubetv/build/outputs/apk/ststable/release/` as `DDTube-<abi>.apk`.

Release signing reads `keystore.properties` from the repository root. That file and the
keystore are gitignored and must never be committed — see [docs/SIGNING.md](docs/SIGNING.md).

### Repository layout

| Path | Purpose |
|---|---|
| `smarttubetv/` | TV application module: UI, presenters, branding |
| `common/` | Shared presenters, player controllers, preferences, ExoPlayer glue |
| `leanback-1.0.0/`, `fragment-1.1.0/` | Vendored AndroidX forks (untouched by DDTube) |
| `exoplayer-amzn-2.10.6/` | Vendored ExoPlayer fork, incl. SABR (untouched) |
| `MediaServiceCore/`, `SharedModules/` | Upstream submodules: extraction, networking |
| `tools/benchmark/` | Device-side performance harness |
| `docs/` | Architecture findings, signing, versioning |

`MediaServiceCore`, ad-blocking and SponsorBlock are intentionally **not modified**.

---

## Licence

MIT, as upstream. The original copyright and permission notice are preserved verbatim in
[LICENSE](LICENSE) and [.reuse/dep5](.reuse/dep5).
