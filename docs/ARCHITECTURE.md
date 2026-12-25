# DDTube — architecture and ownership

Phase 5 of the ownership review. This document exists so that DDTube can be maintained
by one person over years: what it is made of, what it talks to, what it stores, how it
is built and signed, and what has to change next.

Companion documents:
- `AUDIT.md` — what is actually in the shipped APK, verified from the APK.
- `YOUTUBE-SERVICE-REALITY.md` — what Google's official interfaces can and cannot do.
- `RELIABILITY.md` — the measurement programme. Emulator numbers: `PERFORMANCE.md`.
- `SIGNING.md` — keystore handling and backup.

---

## 1. What DDTube is

A single Android TV application, package `com.arjunhanvi.ddtube`, sideloaded onto a TCL
Google TV. It is a derivative of **SmartTube** (MIT, yuliskov) with DDTube's own
identity, interface work and release pipeline on top.

It is unofficial. It is not affiliated with Google or YouTube. It plays YouTube content
by speaking YouTube's private InnerTube API, which is not a sanctioned interface — see
`YOUTUBE-SERVICE-REALITY.md` for exactly why no official alternative exists.

### The ownership boundary, stated plainly

**Ours** (in this repository, changeable here):

| Area | Where |
|---|---|
| Application identity, flavours, signing, APK naming | `smarttubetv/build.gradle` |
| Brand mark, banner, launcher icons | `tools/make_brand.py`, `smarttubetv/src/ststable/res/` |
| Typography system (Manrope, four instanced weights) | `smarttubetv/src/main/res/font/`, `values/dimens.xml` |
| Navigation rail behaviour | `BrowseFragment`, `IconHeaderItemPresenter` |
| Card focus treatment, duration badges | `ComplexImageView`, `ComplexImageCardView`, `ddtube_*.xml` drawables |
| Player transport row layout | `res/layout/lb_playback_transport_controls_row.xml` |
| Remote input state machine | `common/.../misc/input/PlayerInputCoordinator.java` + 24 tests |
| Local QR generation | `common/.../utils/QrCodes.java` + 6 round-trip tests |
| Next-video preload fix | `common/.../VideoLoaderController.java` |
| Feature flags | `common/.../misc/DDTubeFlags.java` |
| Endpoint and default decisions | `update_urls.xml`, `donations.xml`, `feedback.xml`, `PlayerData`, `GeneralData` |
| Benchmark harness | `tools/benchmark/` |
| Release feed | `release/ddtube_stable.json` |

**Not ours** (upstream, consumed as git submodules — *cannot be changed from this
repository*):

| Submodule | What it provides |
|---|---|
| `MediaServiceCore` | YouTube extraction: InnerTube, auth, PO tokens, SABR, Data API, Drive |
| `SharedModules` | HTTP stack, preferences, update checker, J2V8 wrapper, helpers |

**Vendored** (in-tree copies, editable but deliberately untouched):
`exoplayer-amzn-2.10.6`, `leanback-1.0.0`, `fragment-1.1.0`, `chatkit`,
`doubletapplayerview`, `filepicker-lib`, `slidableactivity`.

`git diff master..ddtube` shows **zero** changes to MediaServiceCore, SharedModules, the
ExoPlayer fork, the Leanback fork, SponsorBlock or ContentBlock. That is intentional:
the engine is the part most likely to need an upstream fix at short notice, and keeping
it pristine means a fix can be pulled rather than re-derived.

**The consequence to be honest about:** anything wrong *inside* a submodule cannot be
fixed here. Finding B6 in `AUDIT.md` is exactly that case.

---

## 2. Every external endpoint

Complete list, as of 2.3.0. Verified from the APK, not from the source.

### Required for the app to function

| Endpoint | Why | Operator |
|---|---|---|
| `www.youtube.com`, `m.youtube.com`, `youtubei.googleapis.com` | InnerTube — feeds, search, metadata, playback config | Google |
| `*.googlevideo.com` | media segments | Google |
| `jnn-pa.googleapis.com` | BotGuard / PO token attestation; without it, no playback | Google |
| `yt3.ggpht.com`, `yt4.ggpht.com` | avatars, thumbnails | Google |
| `suggestqueries-clients6.youtube.com` | search suggestions | Google |
| `oauth2.googleapis.com` | OAuth 2.0 device flow | Google |
| `www.googleapis.com` | Data API v3, Drive v3 (the user's own Drive) | Google |

### Optional features, each switchable off

| Endpoint | Feature | Default | Operator |
|---|---|---|---|
| `sponsor.ajay.app`, `api.sponsor.ajay.app` | SponsorBlock | on | SponsorBlock community |
| `returnyoutubedislikeapi.com` | dislike counts | on with the dislike count | RYD community |
| `dearrow-thumb.ajay.app` | DeArrow titles/thumbnails | off | DeArrow community |

### DDTube's own

| Endpoint | Why | Operator |
|---|---|---|
| `github.com/arjunhanvi/DD/releases/latest/download/ddtube_stable.json` | version check at launch | this repository |
| `github.com/arjunhanvi/DD/releases/latest/download/DDTube-universal.apk` | the update download | this repository |

### Still a third-party dependency — finding B6

| Endpoint | Why | Operator |
|---|---|---|
| `github.com/yuliskov/SmartTube/releases/download/latest/constants.json` | OAuth client id, client secret, Data API key | **upstream SmartTube** |

This is the one remaining case of DDTube's behaviour depending on a file someone else
controls. It affects Google Drive settings backup and the Data-API channel-group
features. It does **not** affect sign-in, the home feed, search or playback. See §6
item 1 for how to close it.

**There is no DDTube server.** No analytics endpoint, no crash endpoint, no remote
config, no relay, no proxy, no DDTube account.

---

## 3. Every stored data type

All of it local, inside the app's private directory, unless stated.

| Data | Mechanism | Lifetime | Leaves the device? |
|---|---|---|---|
| OAuth access and refresh tokens | `SharedPreferences` (`GlobalPreferences`) | until sign-out or clear-data | only to Google, as auth |
| InnerTube session (`visitorData`, cookies) | `SharedPreferences` | session to weeks | only to Google |
| Player preferences (quality, speed, subtitles, buffering) | `SharedPreferences` (`PlayerData`, `PlayerTweaksData`) | until changed | only if the user backs up |
| UI preferences (rows, cards, top buttons, scheme) | `SharedPreferences` (`MainUIData`, `GeneralData`) | until changed | same |
| Watch position per video, pinned rows, channel groups | `SharedPreferences` | until cleared | same |
| Search history | `SharedPreferences` | until cleared | no |
| Thumbnail cache | Glide disk cache, app cache dir | LRU eviction | no |
| HTTP cache | DiskLruCache, app cache dir | LRU eviction | no |
| Settings backup | user's own Drive (`drive.file` scope) **or** a local file | until deleted | yes, to the user's own Drive, if they ask for it |

Nothing is stored encrypted at rest — finding D1. The app sandbox is the only barrier,
which is the Android norm but is not the same as protection on a rooted box.

---

## 4. Build, signing and release

### Toolchain (fixed, do not drift)

| | |
|---|---|
| Gradle | 7.5 |
| Android Gradle Plugin | 7.4.2 |
| JDK | **17** — 21 and 26 are rejected by this AGP |
| compileSdk / buildTools | 34 / auto-provisioned |
| Flavour that ships | `ststable` |

This machine needs two environment settings for Gradle to start at all:

```
JAVA_HOME         = C:\Users\<you>\.jdks\jbr-17.0.14
ANDROID_HOME      = C:\Users\<you>\AppData\Local\Android\Sdk
JAVA_TOOL_OPTIONS = -Djdk.net.unixdomain.tmpdir=C:\Users\<you>\.gradle\sock
```

The last one is not optional. Gradle 7.5 on this JDK opens an AF_UNIX socket for its
worker loopback and fails with `Unable to establish loopback connection` because the
default temp directory cannot host the socket file. The directory must exist. The system
`JAVA_HOME` and `PATH` are deliberately left alone.

### Release command

```
./gradlew :smarttubetv:assembleStstableRelease
```

Outputs, named for direct use by Downloader on the TV:

```
smarttubetv/build/outputs/apk/ststable/release/
    DDTube-universal.apk      <- the one to publish and install
    DDTube-arm64-v8a.apk
    DDTube-armeabi-v7a.apk
    DDTube-x86.apk
```

### Signing

One identity, for the life of the product:

| | |
|---|---|
| Certificate | `CN=DDTube, OU=DDTube, O=DDTube, C=IN`, RSA 4096 |
| SHA-256 | `e1937158a520adcbe7152140b35ce4a4a505abdaf95385ae04d48a3d05ef6c4e` |
| Schemes | v1 + v2 + v3 (v3 added in 2.3.0) |
| Keystore location | **outside this repository**, path in `keystore.properties` |
| In git? | **never.** Neither the keystore nor `keystore.properties` |

If the keystore is lost, no future build can update an installed DDTube — users would
have to uninstall and lose their data. Back it up as `SIGNING.md` describes, and verify
the backup by signing a throwaway APK from it.

`enableV3Signing` matters beyond tidiness: v3 is the only scheme that can carry a
key-rotation proof, so it is what makes retiring this key possible one day without
breaking every installation.

### Release checklist

1. `./gradlew :common:testStstableDebugUnitTest --tests "*PlayerInputCoordinatorTest*" --tests "*QrCodesTest*"`
2. `./gradlew :smarttubetv:assembleStstableRelease`
3. `aapt dump badging` — confirm package, label, versionCode, versionName, both ARM ABIs
4. `apksigner verify --print-certs` — confirm the SHA-256 above, and v1/v2/v3
5. Update `release/ddtube_stable.json`: new version block, bumped `versionCode`
6. Publish the four APKs **and** `ddtube_stable.json` as release assets
7. Re-download `DDTube-universal.apk` from the public URL and compare SHA-256 with the
   locally built file, byte for byte
8. Install on the TV and actually use it — **this step has never been done, and until it
   is, no release is verified**

---

## 5. Failure and recovery behaviour

| Failure | What happens now | What to do |
|---|---|---|
| YouTube changes the PO token / BotGuard challenge | playback stops working; browsing may continue | wait for an upstream extraction fix, bump the submodule, rebuild; meanwhile roll back |
| YouTube changes InnerTube client gating | feeds or playback fail | same |
| Upstream deletes `constants.json` | Drive backup and channel-group import break; **nothing else** | close B6 (§6 item 1) |
| SponsorBlock or RYD is down | segments or counts missing; playback unaffected | nothing; both fail soft |
| DDTube's update feed is unreachable | the launch check fails quietly | nothing |
| A bad DDTube release | user is stuck on it | keep every release on GitHub; install the previous `DDTube-universal.apk` over the top — same key, same package, so it is an in-place downgrade-by-reinstall with data intact |
| Keystore lost | **unrecoverable** — no further updates are possible | prevention only |

Roll-back is the real safety net here, and it works only because every prior release is
kept and signed with the same key. Do not delete old releases.

---

## 6. What must change next, ranked

**1. Close B6 — own the OAuth client. (highest value)**
Register a Google Cloud OAuth 2.0 client of type "TV and Limited Input Device" on your
own account, enable the YouTube Data API v3 and Drive API, and supply the client id and
secret locally instead of letting `ConstantsApi` fetch upstream's. Requires either a
local override in `MediaServiceCore` (which means vendoring it, see item 2) or a small
patch upstream. This is the only remaining third-party dependency that is not a
user-facing feature.

**2. Decide the submodule question deliberately.**
Today `MediaServiceCore` and `SharedModules` are submodules: upstream fixes arrive
cheaply, and nothing inside them can be fixed here. Vendoring them makes the extraction
layer editable — which is what "owning the product" actually means — at the cost of
merging upstream changes by hand forever. Given that extraction breakage is the largest
reliability risk and upstream fixes it faster than one person could, **staying on
submodules is the right call for now**; revisit it if upstream goes quiet. Record the
decision either way rather than drifting into it.

**3. Take the baseline. (see `RELIABILITY.md`)**
Emulator measurements are in `PERFORMANCE.md`; none exist from a television. `tools/benchmark/` is written
and syntax-checked but has never been run against a device. Until it has, every
performance claim — including any comparison with the official YouTube app — is
unfounded.

**4. Verify 2.3.0 on the television.**
Sign-in with the new locally generated QR code is the one change that could break a
first-run experience, and it has only been verified by decoding the matrix in a unit
test. It needs one real sign-in.

**5. D1 — encrypt the token store.**
`EncryptedSharedPreferences` needs API 23; `minSdkVersion` is 17. The practical route is
a dual-path store that encrypts on API 23+ and falls back below, with a one-way
migration and a tested rollback, because getting this wrong silently signs the user out
of a television they then have to re-pair. Not worth doing carelessly.

**6. A2 and C3 — cosmetic cleanups.**
Drop `READ_PRIVILEGED_PHONE_STATE` from the merged manifest; stop packaging the 36
`.proto` source files and the five unused Roboto TTFs. Small, safe, low value.

**7. Dependency refresh policy.**
OkHttp 3.12.13, Cronet 105, Gson 2.8.2, Guava 31 and `minSdkVersion 17` are all pinned
to support Android 4.2 — which a TCL Google TV is not. Raising `minSdkVersion` to 21 or
higher would unlock current, security-maintained versions of all of them and allow
`EncryptedSharedPreferences`. It would also diverge from upstream's own floor, making
submodule merges harder. Decide it as a trade, not by inertia, and write the decision
down here.

**8. Licence hygiene as a habit.**
`NOTICE.md` is now complete, J2V8's EPL-1.0 included. Any new dependency goes into it in
the same commit that adds the dependency — that is the whole policy.
