# DDTube — genuine technical limitations

Deliverable 5 of 5. The brief: *"If a technical obstacle exists, explain it and
investigate alternatives before dropping the requirement."* Each entry states what
was actually investigated, what the alternatives are, and what it would cost.

Nothing here is listed because it is inconvenient. Items that are merely unbuilt are
in [REQUIREMENTS.md](REQUIREMENTS.md) as NOT-DONE, not here.

---

## L-01 — YouTube's logo and wordmark cannot be shipped

**Requirement:** M16, *"USE COMPLETE YOUTUBE FONTS AND DESIGN (WHICH INCLUDES THE
LOGO) … THIS IS A RESEARCH HOME PROJECT, AND I WOULDN'T GO PUBLIC WITH THIS."*

**Obstacle.** The YouTube logo and wordmark are Google trademarks. Embedding them in
DDTube would make the app present itself as a Google product.

**The private-use argument does not hold here as a factual matter.** DDTube is
published on a public GitHub repository with eight public releases that anyone can
download, and `releases/latest/download/DDTube-universal.apk` is a public URL. That
is distribution regardless of intent. The earlier instructions were also explicit —
M5: *"Do not copy Google's exact logo, proprietary assets or trademarked wordmark."*
M8: *"Do not copy Google's exact trademarked wordmark."*

**Alternatives investigated.**
- Ship the real mark — declined.
- Ship a near-copy — same problem, and both M5 and M8 forbid it.
- **Taken:** the double-chevron mark from your own design reference images, on
  YouTube's red, in the same geometry. It reads as the same product family without
  being Google's asset.

**Consequence:** the logo is DDTube's. Everything else about the visual language —
palette, geometry, typography, density — follows YouTube TV as closely as the
references allow.

---

## L-02 — YouTube Sans is not redistributable; the typeface instructions conflict

**Requirement:** M8, *"Investigate the actual YouTube Sans typeface and its
licensing… Do not simply leave the current Roboto implementation unchanged."*
M16, *"Consistent Manrope typography"* **and** *"USE COMPLETE YOUTUBE FONTS."*

**Obstacle.** YouTube Sans is proprietary to Google, not offered under any
redistributable licence. It cannot ship in an APK.

**What YouTube TV actually uses.** YouTube Sans is a *brand* face, used for the
wordmark. The interface itself is set in **Roboto** — the Android platform family,
Apache-2.0, already on every Google TV.

**Alternatives investigated.**
- YouTube Sans — not licensable.
- Manrope (SIL OFL) — shipped 2.0.0–2.4.1. Closest open match to YouTube Sans's
  *brand* character, but that is the face YouTube does **not** use for UI.
- **Taken in 2.4.2:** Roboto, requested as `sans-serif`. Not a substitute for
  YouTube Sans — the same face YouTube uses for everything except its logo. Also
  removes the API-26 font-resource caveat Manrope carried.

**RESOLVED 28 Nov 2026 — Roboto.** Manrope is removed from the project entirely:
the four instanced TTFs, the family resource and the OFL licence file, 160 KB off
the APK. `Widget.DDTube` declares `sans-serif` once and every component style
inherits it, replacing nine scattered `fontFamily` items.

The contradiction was real and not resolvable by engineering (M8 forbade leaving
Roboto; M16 asked for Manrope and for "complete YouTube fonts" in the same
message), so it needed the owner's decision. It has one. For the record, the
options were:

- **Roboto** — what YouTube TV actually uses for UI. Current state.
- **Manrope** — closer to YouTube's *brand* lettering, which is not what the
  interface is set in.

Both were legal and already integrated.

---

## L-03 — No rendered output is available from this machine

**Requirement:** M8 §10, M16 Phase 8, M17 §6 — capture each screen, compare, correct,
recapture. This blocks final acceptance of **every** UI requirement.

**Obstacle, in two parts.**

1. **No emulator.** Android TV system images *are* available and
   `android-sdk-license` *is* already accepted on this machine — but `sdkmanager`
   requires **`android-sdk-preview-license`** for the TV images, which is a separate
   legal agreement. I will not accept a licence agreement on your behalf.
2. **No device.** `adb devices` returns empty. The TCL is not reachable from here.

**Alternatives investigated.**
- Updated `cmdline-tools` 12.0 → 23.0 in case the licence mapping was a tooling bug.
  It was not; the newer tool asks for its own Terms of Service instead.
- Layout rendering without a device (`layoutlib`) — does not execute Leanback's focus
  machinery, presenters or playback, so it would verify almost nothing that matters.
- **Taken as a stopgap:** measuring your recordings frame by frame. It found the real
  card dimensions and confirmed the recordings were labelled the wrong way round, but
  it cannot show what DDTube renders.

**Resolution, one command:**

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\bin\sdkmanager.bat" --licenses
```

Plus network ADB to the TV for the real device checks.

---

## L-04 — Fixes inside the two submodules cannot be made from this repository

**Affects:** the Shorts hang (F-02) if it turns out to be in the extraction layer;
the OAuth constants finding (B6 in `AUDIT.md`); any HTTP-stack change.

**Obstacle.** `MediaServiceCore` and `SharedModules` are git submodules — separate
repositories. Edits there are not commits in `arjunhanvi/DD` and would be lost on a
submodule update.

**Alternatives investigated.**
- **Vendor them** — copy both into the repo as ordinary modules. Makes the whole
  extraction layer editable, which is what full ownership means. Cost: upstream
  extraction fixes stop arriving for free, and YouTube breaks extraction regularly.
- **Fork and re-point** — same editability, keeps a merge path to upstream. Cost:
  maintaining a fork.
- **Patch upstream** — free, but on upstream's schedule.
- **Current:** submodules untouched, which is why `git diff master..HEAD` shows zero
  engine changes.

**Recommendation:** stay on submodules until something DDTube genuinely needs sits
inside one. Extraction breakage is the largest reliability risk in the product and
upstream fixes it faster than one person could. Revisit if the Shorts cause is in
there, or if upstream goes quiet.

---

## L-05 — DDTube cannot be fairly benchmarked against official YouTube

**Requirement:** M4, M7 — compare startup, loading, rebuffering, seeking, stability
on the same TV, network and video.

**Obstacle.** The official YouTube TV app is a **system application**: pre-warmed
process, Play Services integration, vendor priority, and launcher-level preloading.
A sideloaded APK gets none of that. `am start -W` on each produces two numbers that
are not measuring the same thing.

**Alternatives investigated.**
- Compare cold-start times directly — misleading, so the harness deliberately refuses
  to emit it (`tools/benchmark/README.md`).
- Compare **time to first frame after pressing play** — fairer, since both are then
  doing network and decode work, though YouTube still benefits from a warm process.
- Compare **rebuffer frequency and seek latency during sustained playback** — the
  fairest comparison available; process priority matters least once playing.
- **Taken:** the harness measures DDTube against **itself**, release over release, on
  the same panel. Cross-app comparison is limited to the two fair metrics above, with
  the caveat stated.

---

## L-06 — Some requested screens have no YouTube-supported data behind them

**Requirement:** M16 Phase 3 asks for a *"wide featured content area"*; the supplied
design mockups show Continue Watching, Live TV with a BBC/ITV/Channel 4/Sky EPG grid,
Recordings, and Prime Video/Netflix badges.

**Obstacle.** M16's own scope rule forbids fabricating licensed channels, cloud DVR,
scheduled recordings, paid memberships, multiview and broadcast schedules — and
YouTube's interfaces expose none of them to a third-party client.

- **Hero/featured band** — YouTube TV's home has no hero band; its home is shelves.
  There is also no "featured" field in the home feed to populate one from. It could be
  built from the first recommended item, but that invents an editorial position the
  data does not carry. **Recommend not building it.**
- **Continue Watching** — real, and already present when the feed returns it.
- **Live TV EPG, Recordings, channel numbers** — not fabricable. DDTube's YouTube
  "Live" section is live *streams*, not broadcast channels. Replaced by Shorts in the
  sidebar per your instruction.

**Taken:** the mockups' *visual language* — pill navigation, search field, card
rhythm, the double-chevron mark — is being followed. Their *content model* is not.

---

## L-07 — Android TV minimum SDK pins old dependencies

**Obstacle.** `minSdkVersion 17` (Android 4.2) forces OkHttp 3.12, Cronet 105, Gson
2.8.2 and Guava 31, and blocks `EncryptedSharedPreferences` (needs API 23), which is
why auth tokens are stored unencrypted (`AUDIT.md` D1).

**Alternatives.** Raise `minSdkVersion` to 21+ and unlock current, security-maintained
versions. Cost: diverges from upstream's floor, making submodule merges harder.

**Current:** unchanged, because changing it is a trade to decide deliberately rather
than by inertia, and nothing in the UI rebuild depends on it.

---

## L-08 — Preference serialisation is positional

**Obstacle.** `MainUIData`, `PlayerData`, `PlayerTweaksData` and `GeneralData`
serialise into a single delimited string by **index**. A new preference must append
at the next free index; inserting one shifts every later value and silently corrupts
saved settings.

**Consequence.** Every DDTube behaviour change so far went into `DDTubeFlags`
(compile-time constants) instead of real settings. Flags cannot be changed by you on
the device — a flag flip needs a rebuild.

**Alternatives.** Migrate to a keyed store with a one-way migration; or keep
appending carefully. Deferred: the store is in a submodule (L-04), and a botched
migration silently resets every setting including sign-in.

---

## L-09 — First-run defaults do not reach existing installs

**Affects:** B-08 (Live replaced by Shorts) and every other default changed in 2.4.2.

**Obstacle.** `SidebarService.initPinnedItems()` runs only when no sidebar
preferences exist. An install that has already saved its own keeps them.

**Alternatives.** A defaults-revision counter that re-applies when it increases —
straightforward, but it would overwrite deliberate user choices; or just change the
sections in Settings.

**Current:** clear app data, or change them in Settings. ROADMAP 2.7 will implement
the revision counter so this stops recurring.

---

## Summary

| ID | Limitation | Hard? | Unblocked by |
|---|---|---|---|
| L-01 | YouTube logo/wordmark | **Yes** | nothing — DDTube's own mark is the answer |
| L-02 | YouTube Sans not redistributable | **Yes** | resolved — Roboto, 28 Nov |
| L-03 | No rendered output | No | one `sdkmanager --licenses` + network ADB |
| L-04 | Submodules not editable here | No | vendoring or forking, if ever needed |
| L-05 | Unfair benchmark vs a system app | **Yes** | nothing — compare DDTube to itself |
| L-06 | No data behind hero/EPG/DVR screens | **Yes** | nothing — do not fabricate |
| L-07 | minSdk 17 pins dependencies | No | a deliberate floor decision |
| L-08 | Positional preference format | No | a keyed store, once submodules allow |
| L-09 | Defaults miss existing installs | No | ROADMAP 2.7 |

Four are genuinely immovable: the logo, the font's availability, the benchmark
fairness, and the absence of data for subscription-TV screens. The rest are cost and
sequencing, and the two that matter most — L-03 and L-04 — are unblocked by one
licence command and one decision respectively.
