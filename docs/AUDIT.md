# DDTube — release audit

Audited artefact: `DDTube-universal.apk`, DDTube **2.2.0** (`versionCode 5`),
40,026,888 bytes, built from commit `cc932081d` on branch `ddtube`.
Audit date: 28 Nov 2026.

Everything below was read out of **the APK itself** — `aapt dump badging`,
`aapt dump xmltree AndroidManifest.xml`, `apksigner verify`, the unpacked archive, and a
string scan of the concatenated `classes*.dex` — and then traced back to source. Gradle
declarations were used only to explain *why* something is in the APK, never as evidence
that it is.

Fixes that came out of this audit shipped in **2.3.0** and are marked as such. Findings
left open are marked open, with the reason.

---

## 1. Package identity and signing

| | |
|---|---|
| Application id | `com.arjunhanvi.ddtube` |
| Label | DDTube |
| `versionCode` / `versionName` | 5 / 2.2.0 |
| `minSdkVersion` | 17 (Android 4.2) |
| `targetSdkVersion` | 34 |
| `compileSdkVersion` | 34 |
| Native ABIs in the universal APK | `arm64-v8a`, `armeabi-v7a` |

Signing, from `apksigner verify --print-certs`:

| | |
|---|---|
| Signers | 1 |
| Certificate DN | `CN=DDTube, OU=DDTube, O=DDTube, C=IN` |
| Key | RSA 4096 |
| Certificate SHA-256 | `e1937158a520adcbe7152140b35ce4a4a505abdaf95385ae04d48a3d05ef6c4e` |
| Certificate SHA-1 | `88af28f4fdcf8533989b5a5cb42cdb572ff4fff5` |
| v1 (JAR) | verified |
| v2 | verified |
| v3 | **not present** |
| v4 | not present |

This certificate is identical in every DDTube release from 1.0.0 onward, so in-place
updates work and the signing identity has never been rotated.

**A1 — no v3 signature.** v3 is the only scheme that can carry a signing-key rotation
proof. Without it the current key could never be retired without breaking in-place
updates for every installed copy. **Fixed in 2.3.0:** `enableV1Signing`,
`enableV2Signing` and `enableV3Signing` are now all set explicitly, and 2.3.0 verifies
under v1, v2 and v3. The keystore, alias and certificate are unchanged, so 2.3.0 still
updates over 1.0.x–2.2.0.

---

## 2. Permissions

21 permissions reach the merged manifest. Only five are declared by DDTube's own app
module; the rest are merged in from libraries.

| Permission | Declared by | Purpose | Essential? | Removable? |
|---|---|---|---|---|
| `INTERNET` | app, `youtubeapi`, `appupdatechecker2` | all network I/O | yes | no |
| `ACCESS_NETWORK_STATE` | ExoPlayer, `appupdatechecker2` | connectivity change detection, retry policy | yes | no |
| `WAKE_LOCK` | `androidx.work` | keeps the CPU alive for queued background work | yes, while WorkManager is used | only by dropping WorkManager |
| `FOREGROUND_SERVICE` | `common` | `BackgroundPlaybackService` | yes, for audio-only playback | only by dropping background playback |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | `common` | API 34 typed variant of the above | yes | no |
| `RECORD_AUDIO` | app | voice search | no, feature-level | yes, at the cost of voice search |
| `POST_NOTIFICATIONS` | app | API 33+ notification consent | no | yes |
| `RECEIVE_BOOT_COMPLETED`, `QUICKBOOT_POWERON` | `common`, `leanbackassistant` | rebuild Google TV home-screen channels after a reboot | no | yes, at the cost of TV channel rows |
| `READ_EPG_DATA`, `WRITE_EPG_DATA` | `leanbackassistant` | write recommendation rows into the launcher | no | yes, same cost |
| `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE` | `common`, `filepicker-lib`, `appupdatechecker2` | settings backup/restore to a file, APK staging | no | yes, at the cost of local backup |
| `SYSTEM_ALERT_WINDOW`, `ACTION_MANAGE_OVERLAY_PERMISSION` | `common` | overlay playback on firmwares without real picture-in-picture | no | yes |
| `REQUEST_INSTALL_PACKAGES` | `appupdatechecker2` | hands an APK to the system package installer | only while the in-app updater stays | yes, by dropping in-app update |
| `REQUEST_DELETE_PACKAGES` | `common` | offers to uninstall a stale build | no | yes |
| `CHANGE_WIFI_MULTICAST_STATE` | app | DIAL/SSDP discovery for phone-to-TV casting | no | yes, at the cost of "play on TV" |
| `BLUETOOTH` | `sharedutils` | remote/controller identification quirks | no | yes |
| `${applicationId}.ACCESS_VIDEO_DATA` | app | guards DDTube's own `VideoContentProvider` | yes | no |
| `${applicationId}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | `androidx.core` | auto-generated receiver guard | yes | no |
| `READ_PRIVILEGED_PHONE_STATE` | `common` | declared, but only grantable to system apps | no | yes |

**A2 — `READ_PRIVILEGED_PHONE_STATE` is declared and can never be granted.** It is a
`signature|privileged` permission, so on a sideloaded build it is silently ignored. It
does nothing except sit in the permission list looking alarming. **Open:** it comes from
the upstream `common` manifest, and removing it is cosmetic with a small chance of
changing behaviour on a rooted or system-installed copy.

No permission in the APK serves advertising, analytics, location, contacts, camera,
call logs, SMS, or any identifier gathering.

---

## 3. Manifest components

24 activities, 7 services, 10 receivers, 3 providers — reproducible with
`aapt dump xmltree`. Nothing from Firebase, Google Play Services, an ad SDK, or an
analytics SDK appears anywhere in it.

Services, in full:

| Service | Origin | Network? |
|---|---|---|
| `BackgroundPlaybackService` | DDTube/SmartTube | yes — it *is* playback |
| `RemoteControlService` | DDTube/SmartTube | yes — polls YouTube's own pairing endpoint when "play on TV" is on |
| `PhoenixService` | process-phoenix | no — restarts the process after a settings change |
| `MultiInstanceInvalidationService` | androidx.room | no |
| `SystemAlarmService`, `SystemJobService`, `SystemForegroundService` | androidx.work | not in themselves; they run DDTube's own queued jobs |

Providers: `VideoContentProvider` (DDTube's search-suggestion provider, guarded by
`ACCESS_VIDEO_DATA`), `FileProvider` (androidx, local sharing),
`InitializationProvider` (androidx.startup).

---

## 4. Network endpoints

Extracted from the DEX string table, then traced to a reachable call site in source.

### 4.1 Google / YouTube — the content provider

| Host | Purpose |
|---|---|
| `www.youtube.com`, `m.youtube.com`, `youtubei.googleapis.com` | InnerTube: feeds, search, metadata, playback config |
| `suggestqueries-clients6.youtube.com` | search suggestions |
| `oauth2.googleapis.com` | OAuth 2.0 device flow — `/device/code`, `/token` |
| `www.googleapis.com` | YouTube Data API v3, and Drive v3 for settings backup into **the user's own** Drive |
| `jnn-pa.googleapis.com` | BotGuard / PO token attestation — required for playback |
| `yt3.ggpht.com`, `yt4.ggpht.com` | avatars and thumbnails |
| `*.googlevideo.com` | media segments; resolved at runtime, so not a DEX literal |

### 4.2 Third-party services

| Host | Reached from | Default | Verdict |
|---|---|---|---|
| `sponsor.ajay.app`, `api.sponsor.ajay.app` | SponsorBlock segment lookup | on | **keep** — it is the feature |
| `dearrow-thumb.ajay.app` | DeArrow titles and thumbnails | off | keep, opt-in |
| `returnyoutubedislikeapi.com` | dislike counts | on when the dislike count is shown | keep, documented |
| `api.qrserver.com` | **every QR code the app drew** | on | **removed in 2.3.0** — see B1 |
| `flagcdn.com` | flag image for the language top-button | off by default | **removed in 2.3.0** — see B2 |
| `github.com/yuliskov/SmartTubeNext` (update feed) | in-app updater, **at every launch** | on | **repointed in 2.3.0** — see B3 |
| `github.com/yuliskov/SmartTubeNext` (bridge APKs) | "Install bridge", "Enable voice search", "Restore stable" | on demand | **removed in 2.3.0** — see B4 |
| `github.com/yuliskov/SmartTube/.../constants.json` | OAuth client id, client secret, Data API key | on, lazily | **OPEN — see B6, the most serious finding here** |

### 4.3 Strings that are **not** on any reachable path

Verified by tracing every reference, not by assuming:

- `service1.com`, `service2.com`, `http://192.168.31.61:4416` — base URLs in
  `youtubeapi/app/potokencloud` and `potokencloud2`, an abandoned *cloud* PO token
  design. Nothing outside those packages references `PoTokenCloudService` or
  `PoTokenCloudApi`, and `PoTokenGate` wires only `potokennp2`, which computes PO
  tokens locally in V8. The LAN address is the upstream author's test server: dead
  weight, not a live callback.
- `dns.google`, `dns.cloudflare.com`, `1.1.1.1`, `doh.cleanbrowsing.org` — DNS-over-HTTPS
  provider builders in `sharedutils`. `wrapDnsOverHttps()` is never called and the
  settings entry that would enable it is commented out. **No DNS provider is forced**;
  DDTube uses the system resolver.
- `f-droid.org/...psiphon3`, `...torproject.android`, `check.torproject.org` — upstream
  anti-censorship helper strings, no reachable call path.
- `www.reddit.com`, `play.google.com`, `issuetracker.google.com`, `exoplayer.dev`,
  `w3.org`, `slf4j.org` and similar — documentation links and library constants.

### 4.4 Findings and fixes

**B1 — the sign-in pairing URL was sent to a third party. (HIGH, fixed in 2.3.0)**
`Utils.toQrCodeLink()` built
`https://api.qrserver.com/v1/create-qr-code/?data=<payload>` and the app loaded the
returned image. On the sign-in screen that payload is the Google device-activation URL
*carrying the pairing code*, so goqr.me was handed an in-flight authentication URL on
every single sign-in. The same call told that service which video the user was sharing
from the player, and sign-in broke whenever the service was unreachable.

Fixed by generating QR codes on the device: `common/.../utils/QrCodes.java`, using
ZXing core (Apache 2.0). The sign-in screen now renders a `Bitmap` straight into the
view; the remaining call sites get a self-contained `data:` URL. No network request is
made. Verified by encoding each real payload shape and **decoding it back** in six JVM
unit tests — a QR code that is merely produced is worthless if a camera cannot read it,
and no camera has been pointed at this television.

**B2 — a CDN request for a decorative flag. (LOW, fixed in 2.3.0)** The language
top-button fetched `flagcdn.com/w160/<cc>.png`. The button is off by default, so it only
fired if the user enabled it. The request is gone; the button, the language picker and
the tooltip all still work, and only the flag picture is no longer drawn.

**B3 — DDTube offered to install upstream SmartTube. (HIGH, fixed in 2.3.0)**
`common/src/ststable/res/values/update_urls.xml` still pointed at
`github.com/yuliskov/SmartTubeNext/releases/download/latest/smarttube_stable2.json`, and
`BootDialogPresenter` calls `AppUpdatePresenter.start(false)` on **every launch**. The
updater compares `versionCode`: DDTube's was 5 and upstream's is in the four figures, so
the check would always report an update and offer to download and install
`smarttube_stable.apk` — a different application, signed by a different key, through
`REQUEST_INSTALL_PACKAGES`. The feed now points at DDTube's own `ddtube_stable.json`,
published from this repository with each release.

**B4 — three more upstream APK download-and-install paths. (MEDIUM, fixed in 2.3.0)**
`ATVBridgePresenter`, `AmazonBridgePresenter` and `StableRestorePresenter` each
downloaded an APK from the upstream author's GitHub releases and handed it to the
package installer. The first two were reachable from Settings → About; the third was
already orphaned. All four classes, including the `BridgePresenter` base, are deleted and
both Settings entries removed.

**B5 — upstream's donation and support channels were presented as DDTube's. (HIGH, fixed in 2.3.0)**
`donations.xml` shipped the upstream author's PayPal address, Patreon page and eleven
personal cryptocurrency wallets; `feedback.xml` pointed "Feedback" at the SmartTube
Telegram and Discord groups. A DDTube user donating would have sent money to a different
project while believing they were supporting this one. The donations array is now empty,
so the category does not render at all, and feedback points at
`github.com/arjunhanvi/DD/issues`.

**B6 — DDTube's OAuth client credentials are downloaded at runtime from upstream's GitHub release. (HIGH, OPEN)**

This is the single most important finding in the audit, and the direct answer to
"can it operate without a third-party backend".

`MediaServiceCore/.../googlecommon/common/constants/ConstantsApi.kt` declares:

```kotlin
@GET("https://github.com/yuliskov/SmartTube/releases/download/latest/constants.json")
fun getConstants(): Call<ConstantsResult?>
```

and `ConstantsResult` carries exactly three fields: `clientId`, `clientSecret`,
`youtubeDataApiKey`. `OAuth2Service.getClientId()` and `getClientSecret()` read them
lazily, and `YouTubeDataApi` reads the API key.

So the **OAuth 2.0 client identity DDTube presents to Google**, and the Data API key, are
fetched at runtime from a file on a third party's GitHub release. Whoever controls that
file controls which OAuth client DDTube uses; if it is deleted or changed, the features
built on it stop working.

Scope matters, and it is narrower than it first looks:

- **Not affected:** the main YouTube sign-in, the home feed, subscriptions, search,
  playback and ad blocking. Those use `youtubeapi/auth/V2 AuthService` — the InnerTube
  television device flow — which does not touch `constants.json` at all. This was
  verified by following `YouTubeServiceManager.getSignInService()` through to
  `AuthService.instance()`.
- **Affected:** the secondary Google sign-in (`GoogleSignInPresenter`), Google Drive
  settings backup (`GDriveBackupManager`), and the YouTube Data API v3 paths —
  channel groups and subscription import.

**Not fixed in 2.3.0, and here is the honest reason.** The code is in the
`MediaServiceCore` git submodule, which cannot be changed from this repository, and
there is no override point: the URL is a compile-time Retrofit annotation. Fixing it
properly needs one of:

1. **Register a DDTube Google Cloud OAuth client** ("TV and Limited Input" type) and
   supply its id and secret locally instead of fetching them. This needs a Google Cloud
   project that only the account owner can create, so it is a task for you, not
   something this audit can do.
2. **Vendor `MediaServiceCore`** into this repository instead of consuming it as a
   submodule, which makes the whole extraction layer editable and is the real
   product-ownership step. Cost: upstream fixes stop arriving for free.

Until then: Drive backup and channel-group import depend on a third party's file, and
that must be stated plainly rather than described as independence. See
`ARCHITECTURE.md` §6 for the ranked plan.

---

## 5. SDKs, libraries and native code

### 5.1 Native libraries (per ABI, uncompressed)

| Library | Size | Purpose | Essential? | Replaceable? |
|---|---|---|---|---|
| `libj2v8.so` | **32.2 MB** | embedded V8; runs YouTube's `n`-signature solver and the PO token / BotGuard challenge | **yes** — no PO token, no playback | in principle by QuickJS, Duktape or Rhino; all are slower or less compatible, and a swap needs playback re-verified on the device |
| `libcronet.105.0.5195.68.so` | 5.2 MB | Chromium network stack, used for media | no — OkHttp is the fallback | yes, already optional at runtime |
| `libconscrypt_jni.so` | 2.1 MB | modern TLS on old Android (API 17 has no TLS 1.2 enabled by default) | yes, for the old-device floor | only by raising `minSdkVersion` |
| `libglide-webp.so` | 0.3 MB | WebP thumbnail decoding | no | yes |

`libj2v8.so` is the largest single thing in DDTube by a wide margin — roughly four
fifths of the installed footprint. That is the price of computing PO tokens on the
device instead of asking a server to do it, which is the right trade for an app that is
meant to have no backend.

### 5.2 Java/Kotlin libraries confirmed present in the DEX

| Component | Purpose | Essential | Contacts a service | Licence |
|---|---|---|---|---|
| ExoPlayer 2.10.6, Amazon fork (vendored) | playback, DASH, SABR | yes | media hosts only | Apache 2.0 |
| AndroidX Leanback 1.0.0 (vendored fork) | TV UI | yes | no | Apache 2.0 |
| AndroidX Fragment 1.1.0 (vendored fork) | Leanback dependency | yes | no | Apache 2.0 |
| J2V8 6.2.1 | JS engine, see above | yes | no | **EPL-1.0** |
| Cronet 105 | HTTP stack | no | no | BSD-3-Clause |
| Conscrypt 2.5.3 | TLS provider | yes | no | Apache 2.0 |
| OkHttp 3.12.13 + brotli, dnsoverhttps, logging | HTTP | yes | no | Apache 2.0 |
| Retrofit 2.5.0, Gson 2.8.2 | API binding | yes | no | Apache 2.0 |
| Glide 4.11.0 + webpdecoder | image loading | yes | no | BSD / Apache 2.0 |
| RxJava 2.2.21, RxAndroid | async | yes | no | Apache 2.0 |
| Guava 31.1-android | WorkManager dependency | transitively | no | Apache 2.0 |
| protobuf-javalite | SABR wire format | yes | no | BSD-3-Clause |
| json-path 2.4.0, nanojson 1.7, minidev json | response parsing | yes | no | Apache 2.0 / MIT |
| `com.florianingerl.util:regex` | recursive regex for signature solving | yes | no | Apache 2.0 |
| androidx.work 2.9.1 | scheduled background jobs | yes | no | Apache 2.0 |
| process-phoenix 3.0.0 | clean process restart | no | no | Apache 2.0 |
| chatkit v0.4.1 | live-chat view | no | no | Apache 2.0 |
| flexbox 3.0.0, Material 1.5.0 | layout and widgets | no | no | Apache 2.0 |
| `net.gotev:speech` 1.1.7 | voice search wrapper | no | uses the platform recognizer | Apache 2.0 |
| dnsjava, netcipher | DNS and proxy helpers | no | not on any reachable path | BSD / Apache 2.0 |
| commons-io 2.8.0, commons-lang | utilities | no | no | Apache 2.0 |
| `appupdatechecker2` (vendored) | in-app update | no | **yes** — DDTube's own feed, after B3 | MIT |
| **ZXing core 3.3.3** *(added in 2.3.0)* | local QR generation | yes, for sign-in | **no** | Apache 2.0 |
| Manrope | typeface | yes | no | SIL OFL 1.1 |

**C1 — J2V8 is EPL-1.0 and was missing from `NOTICE.md`. (fixed in 2.3.0)** EPL-1.0
requires the licence be made available to recipients. `NOTICE.md` now lists J2V8 with
its licence, along with the other components that were absent.

**C2 — a debug HTTP profiler is compiled in. (informational)**
`com.localebro:okhttpprofiler` and OkHttp's body-level `HttpLoggingInterceptor` are both
in the DEX. Verified **not reachable in release**: `OkHttpCommons.debugSetup()` installs
them only inside `if (BuildConfig.DEBUG)`. They are dead weight in a release APK, not a
live log leak. Left alone — removing them is a submodule change for no behavioural gain.

**C3 — packaged dead weight. (open)** The APK carries 36 `.proto` *source* files
(`sabr/`, `google/protobuf/`), five Roboto TTFs in `assets/fonts/` left over from before
the move to Manrope, and `DebugProbesKt.bin` from kotlinx-coroutines. A few hundred
kilobytes, harmless, not yet stripped.

---

## 6. Firebase, Crashlytics, analytics, telemetry, advertising

**None.**

The concatenated `classes*.dex` was scanned for 28 SDK package prefixes:
`com.google.firebase`, `com.crashlytics`, `com.google.android.gms` (the whole tree,
including `/ads`, `/analytics`, `/measurement`), AppsFlyer, Amplitude, Mixpanel, Sentry,
Bugsnag, Flurry, Facebook, Adjust, Supabase, OneSignal, Segment, New Relic, Datadog,
App Center, Umeng, Yandex Metrica, MoPub, Unity Ads, IronSource, AppLovin, Vungle,
Chartboost. **Every count was zero.**

The same scan over the same file returned `com.liskovsoft` 5401, ExoPlayer 2363,
Cronet 297, Glide 788 and J2V8 104, so the method demonstrably detects what is there.

The only `com.google.android.*` packages present are `exoplayer2`, `material` and
`flexbox`. There is no Google Play Services dependency at all.

Upstream shipped a `google-services.json` for the author's own `smarttube-tv` Firebase
project, which would have sent DDTube crash reports to a stranger's console. It was
deleted earlier in this project and the Crashlytics dependencies commented out; this
audit confirms **from the APK** that nothing survived.

**DDTube collects nothing, sends no telemetry, and has no crash reporting.**

---

## 7. Account authentication and data storage

Two independent sign-in paths, both talking directly to Google:

1. **InnerTube television device flow** (`youtubeapi/auth/V1`, `V2`) — the primary
   sign-in, the one behind the `youtube.com/activate` code. This is what the home feed,
   subscriptions, search and playback use.
2. **OAuth 2.0 device flow** — `POST oauth2.googleapis.com/device/code`, then poll
   `POST oauth2.googleapis.com/token`. Scopes: `youtube`, `youtube.readonly`, and
   `drive.file` for settings backup. Used for Drive backup and the Data API paths. Its
   client credentials come from finding **B6**.

No DDTube-operated server, no proxy, no relay. There is no DDTube account.

Storage, all local, all inside the app's private data directory:

| Data | Where | Encrypted at rest? |
|---|---|---|
| OAuth refresh and access tokens | `SharedPreferences` via `GlobalPreferences` | **no** — plain XML, protected only by the app sandbox |
| Settings, per-player state | `SharedPreferences` | no |
| Watch history, pinned rows | `SharedPreferences` | no |
| Thumbnail and HTTP cache | app cache dir, Glide + DiskLruCache | n/a |
| Optional settings backup | the user's **own** Google Drive (`drive.file`), or a local file | as Drive stores it |

**D1 — tokens are stored unencrypted. (MEDIUM, open)** On a non-rooted Android TV the
app sandbox is the only thing protecting them, which is the platform norm, but
`EncryptedSharedPreferences` would add a real layer. Not changed in 2.3.0: the token
store lives in the `SharedModules` submodule, `minSdkVersion` is 17 while
`androidx.security` requires 23, and a migration that goes wrong silently signs every
user out of a television they then have to re-pair. Plan in `ARCHITECTURE.md` §6.

---

## 8. Background behaviour

| Trigger | What runs | Network |
|---|---|---|
| Launch | `BootDialogPresenter` → update check | one request to DDTube's own release feed — was upstream's, finding B3 |
| Boot, `QUICKBOOT_POWERON` | `UpdateChannelsReceiver` | yes, if Google TV channel rows are enabled |
| "Play on TV" enabled | `RemoteControlService` / `RemoteControlWorker` | yes — polls YouTube's pairing endpoint |
| Audio-only playback | `BackgroundPlaybackService` | yes — it is the playback |
| Queued jobs | androidx.work | only what the job itself does |

Nothing runs on a timer to report anything anywhere.

---

## 9. Answers to the five questions

**1. Which parts of DDTube are genuinely ours?**

The product identity, the interface work and the engineering decisions — not the engine.
Concretely: the application id and signing identity, the branding and artwork, the
typography system, the navigation rail, card and player layout work, `DDTubeFlags`,
`PlayerInputCoordinator` (a pure state machine with 24 tests), the `preloadNextVideo`
fix, `QrCodes` and its six round-trip tests, the release and signing pipeline, the
benchmark harness, and every default and endpoint decision recorded in this audit.
Measured as a diff, that is a thin but real layer over a large engine. Pretending
otherwise would be dishonest.

**2. Which parts depend on SmartTube or other third-party code?**

Essentially the whole engine. `git diff master..ddtube` shows **zero** changes to
MediaServiceCore, SharedModules, the ExoPlayer fork, the Leanback fork, SponsorBlock or
ContentBlock. YouTube extraction, InnerTube, PO tokens, SABR, authentication, playback
and ad blocking are all upstream SmartTube (MIT), plus the library list in §5.

**3. Which external services does the app contact?**

After 2.3.0: Google and YouTube for content and authentication (§4.1);
`sponsor.ajay.app` for SponsorBlock; `returnyoutubedislikeapi.com` when the dislike
count is shown; `dearrow-thumb.ajay.app` if DeArrow is turned on;
`github.com/arjunhanvi/DD` for DDTube's own update feed; and
`github.com/yuliskov/SmartTube` for the OAuth constants in finding **B6**. Nothing else.

Before 2.3.0, add `api.qrserver.com` on every QR code, `flagcdn.com`, and upstream
SmartTube's release endpoints at every launch.

**4. Can it operate without any third-party backend other than the content provider?**

**For everything that matters, yes — and after 2.3.0 it does.** Sign-in, the home feed,
subscriptions, search, playback and ad blocking need no backend at all: authentication
goes straight to Google, PO tokens are computed on the device in V8, settings live in
local `SharedPreferences`, and the update feed is a static JSON file in this repository.

**But not completely, and the gap is finding B6.** Google Drive settings backup and the
Data-API-backed channel-group features borrow upstream SmartTube's OAuth client
credentials from a file hosted on upstream's GitHub release. Those features are
third-party-dependent today. Everything else is not.

**5. What must change to make it a reliable, independently maintained product?**

Ranked in `ARCHITECTURE.md` §6. The short version: close B6 with a DDTube-owned OAuth
client; take a real performance baseline on the actual television, which has never been
done; fix D1, A2 and C3; and adopt a dependency-refresh policy, because OkHttp 3.12,
Cronet 105, Gson 2.8.2 and Guava 31 are all pinned old for Android 4.2 support that a
Google TV does not need.

---

## 10. What this audit does **not** establish

Nothing here was observed running. There is no television in this environment and no
emulator — the Android TV system image needs an SDK licence accepted interactively on
this machine. Every statement above comes from static analysis of the APK and the
source.

Specifically **unverified at runtime**: that sign-in completes with the locally
generated QR code, that the repointed update feed behaves, that playback is unaffected
by any of this, and every performance characteristic of the application.
