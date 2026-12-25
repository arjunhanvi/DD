# DDTube — attribution and third-party notices

DDTube is an independent, unofficial Android TV client. It is **not** affiliated with,
endorsed by, or produced by Google LLC or YouTube. "YouTube", "Google TV" and "Android TV"
are trademarks of Google LLC and are used here only to describe compatibility.

DDTube does not use Google's logo, wordmark or any proprietary Google asset. The DDTube
name, mark and artwork are original to this project.

---

## Upstream project

DDTube is a derivative work of **SmartTube**.

- Upstream: https://github.com/yuliskov/SmartTube
- Copyright © 2020-present yuliskov
- Licence: MIT

The MIT licence text is preserved verbatim in [`LICENSE`](LICENSE), and the upstream
copyright and permission notice are retained in full as that licence requires. The
original machine-readable metadata is kept in [`.reuse/dep5`](.reuse/dep5).

DDTube modifications are likewise released under the MIT licence.

---

## Bundled components

Verified present in the shipped APK — see [`docs/AUDIT.md`](docs/AUDIT.md) §5 for the
method and for what each one is for.

| Component | Origin | Licence |
|---|---|---|
| MediaServiceCore | yuliskov | MIT — see `MediaServiceCore/LICENSE` |
| SharedModules | yuliskov | MIT — see `SharedModules/LICENSE` |
| appupdatechecker2 | yuliskov / Steve Pomeroy | MIT — see `SharedModules/appupdatechecker2/LICENSE` |
| ExoPlayer (Amazon fork, 2.10.6) | Google LLC / Amazon | Apache 2.0 — see `exoplayer-amzn-2.10.6/LICENSE` |
| AndroidX Leanback (vendored fork 1.0.0) | The Android Open Source Project | Apache 2.0 — see `leanback-1.0.0/LICENSE` |
| AndroidX Fragment (vendored fork 1.1.0) | The Android Open Source Project | Apache 2.0 — see `fragment-1.1.0/LICENSE` |
| **J2V8 6.2.1** (embedded V8 JavaScript engine) | EclipseSource | **Eclipse Public License 1.0** — see `SharedModules/j2v8/LICENSE.txt` |
| Cronet 105 | The Chromium Authors | BSD-3-Clause |
| Conscrypt 2.5.3 | The Android Open Source Project | Apache 2.0 |
| OkHttp 3.12.13, okhttp-brotli, okhttp-dnsoverhttps, logging-interceptor | Square, Inc. | Apache 2.0 |
| Okio | Square, Inc. | Apache 2.0 |
| Retrofit 2.5.0 | Square, Inc. | Apache 2.0 |
| Gson 2.8.2 | Google LLC | Apache 2.0 |
| protobuf-javalite | Google LLC | BSD-3-Clause |
| Guava 31.1-android | Google LLC | Apache 2.0 |
| Glide 4.11.0, webpdecoder | Sam Judd / Google LLC | BSD-2-Clause / Apache 2.0 |
| RxJava 2.2.21, RxAndroid | RxJava contributors | Apache 2.0 |
| json-path 2.4.0 | Jayway | Apache 2.0 |
| json-smart / minidev | Uriel Chemouni | Apache 2.0 |
| nanojson 1.7 | Tim Burrell / Stephen Gold | MIT |
| `com.florianingerl.util:regex` | Florian Ingerl | Apache 2.0 |
| AndroidX (appcompat, core, work, media, recyclerview, preference, webkit, browser, startup, room, constraintlayout) | The Android Open Source Project | Apache 2.0 |
| Material Components 1.5.0, FlexboxLayout 3.0.0 | Google LLC | Apache 2.0 |
| Kotlin stdlib, kotlinx-coroutines | JetBrains | Apache 2.0 |
| process-phoenix 3.0.0 | Jake Wharton | Apache 2.0 |
| DiskLruCache | Jake Wharton | Apache 2.0 |
| ChatKit v0.4.1 | stfalcon.com | Apache 2.0 — see `chatkit/LICENSE` |
| DoubleTapPlayerView | Vincent Kammerer | MIT — see `doubletapplayerview/LICENSE` |
| MaterialFilePicker | arte.programar | Apache 2.0 — see `filepicker-lib/LICENSE` |
| Slidr | Kyle Ippolito | MIT — see `slidableactivity/LICENSE.md` |
| `net.gotev:speech` 1.1.7 | Aleksandar Gotev | Apache 2.0 |
| dnsjava 2.1.9 | Brian Wellington | BSD-3-Clause |
| NetCipher 2.1.0 | The Guardian Project | Apache 2.0 |
| Apache Commons IO 2.8.0, Commons Lang | The Apache Software Foundation | Apache 2.0 — see `SharedModules/commons-io-2.8.0/LICENSE.txt`, `NOTICE.txt` |
| OkHttp Profiler 1.0.8 (debug builds only) | LocaleBro | Apache 2.0 |
| **ZXing core 3.3.3** | ZXing Authors | Apache 2.0 |
| Roboto typeface | Google LLC | Apache 2.0 — the Android platform family, requested as `sans-serif`; not bundled |
| League Gothic typeface | The League of Moveable Type (Tyler Finck, Caroline Hadilaksono, Micah Rich) | SIL Open Font License 1.1 — revival of Alternate Gothic No. 1; used only to render the DDTube wordmark artwork (`tools/make_brand.py`) and the shapes of its six letters in the intro (`tools/make_intro_assets.py`); font and licence in `tools/brand/fonts/`, not bundled in the APK |

### Note on J2V8 and the Eclipse Public License

J2V8 is distributed under the **EPL-1.0**, which is a weak copyleft licence and the only
non-permissive licence in this list. DDTube bundles J2V8's prebuilt native library and
Java bindings **unmodified**, which EPL-1.0 permits. The licence text is reproduced in
`SharedModules/j2v8/LICENSE.txt` and is available to anyone who receives this
application. If J2V8 itself is ever modified, EPL-1.0 §3 requires that the modified
source be made available — so modify it in a published repository, or not at all.

---

## Services DDTube contacts

The complete, verified list is in [`docs/AUDIT.md`](docs/AUDIT.md) §4. In summary:

**Google / YouTube** — content, metadata, search, authentication, playback and the
proof-of-origin attestation that playback requires. DDTube talks to Google directly;
nothing is proxied.

**Community services**, each operated independently of DDTube and governed by its own
terms:

- **SponsorBlock** — https://sponsor.ajay.app — on by default
- **Return YouTube Dislike** — https://returnyoutubedislikeapi.com — used when a dislike
  count is displayed
- **DeArrow** — https://dearrow.ajay.app — off by default

**DDTube's own release feed** — https://github.com/arjunhanvi/DD — checked at launch for
a newer DDTube version.

**One remaining upstream dependency** — DDTube still reads OAuth client credentials from
`github.com/yuliskov/SmartTube/releases/.../constants.json`, which affects Google Drive
settings backup and channel-group import only. This is documented as finding B6 in
`docs/AUDIT.md` and is not yet resolved.

DDTube itself operates **no server**. It contains no analytics, no crash reporting, no
advertising SDK, no Firebase, and no telemetry of any kind. This was verified by scanning
the shipped APK, not by reading the build files — see `docs/AUDIT.md` §6.

---

## Note on content

DDTube plays publicly available content through YouTube's private InnerTube interface,
which is not a sanctioned API. See [`docs/YOUTUBE-SERVICE-REALITY.md`](docs/YOUTUBE-SERVICE-REALITY.md)
for exactly what that means, including the fact that it is contrary to YouTube's Terms
of Service and that no official interface offers an alternative. Users are responsible
for complying with the terms of any platform they access through it.
