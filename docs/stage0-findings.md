# DDTube Stage 0 — de-risk findings

> **HISTORICAL — the UI code described in sections A and B was reverted.**
>
> DDTube's direction changed: it is SmartTube with DDTube branding, not a redesign.
> The navigation rail and the `PlayerInputCoordinator` input state machine were both
> removed from the `ddtube` branch. They remain recoverable from commits `0cddd198e`
> and `f1c2cb644` if ever wanted.
>
> Sections **C** (network and buffering baseline) and **E** (pre-existing upstream test
> breakage) describe unmodified upstream code and are still accurate and useful.
> Section C in particular records the starting state that any future performance work
> must measure against.

Stage 0 exists to prove the two highest-risk mechanisms before any UI work begins, and
to record the *measured or source-verified* starting state of the network and playback
stack before it is touched.

Nothing in this document is an estimate unless it says so.

---

## A. Sidebar navigation rail — feasible, no Leanback fork edit required

**Question:** can the Leanback sidebar become an icon rail that expands on focus?

**Answer: yes, and more cheaply than expected.**

Source-verified mechanics:

| Fact | Location |
|---|---|
| Rail container is `wrap_content`, `clipToPadding=false`, drawn last (on top) | `leanback-1.0.0/.../layout/lb_browse_fragment.xml` → `browse_headers_dock` |
| Rail width is **270dp** | `lb_headers_fragment.xml` via `@dimen/lb_browse_headers_width` |
| Rows indent is a **theme attribute**, not a hardcoded value | `BrowseSupportFragment:1185` reads `browseRowsMarginStart` |
| SmartTube already overrides the rows indent to 265dp | `smarttubetv/res/values/dimens.xml:55` |
| Headers slide off by `-mContainerListMarginStart`; rows shift by the same value | `BrowseSupportFragment:1449-1470` (`setHeadersOnScreen`, `expandMainFragment`) |
| Per-header focus level arrives as a 0→1 float | `IconHeaderItemPresenter.onSelectLevelChanged` |
| Header item is already icon + label in a horizontal row | `res/layout/icon_header_item.xml` |

### Design chosen

`lb_browse_headers_width` is **already 270dp**, which is the *expanded* rail width we
want. So the implementation is:

1. DDTube theme sets `browseRowsMarginStart` to the **collapsed** rail width (~92dp),
   so content starts just right of the icon column and never reflows.
2. `IconHeaderItemPresenter` fades the label in from the existing select level.
3. The browse fragment stops calling `startHeadersTransitionSafe(false)`, so the rail
   stays on screen instead of sliding away.

The revealed label overlays the rows region rather than pushing it, because the dock is
the last child of `BrowseFrameLayout`. **This is also how the official app behaves.**

### Why this is the fast option

Expansion is **alpha + VISIBLE/INVISIBLE only**. No `GONE`, no `LayoutParams` width
change, therefore **no measure/layout pass** when the rail expands. A width animation
would relayout the whole header list on every focus move, which is precisely how TV
sidebars drop frames. `applyRailSelectLevel()` in `IconHeaderItemPresenter` implements
this.

Scoping it to the theme attribute means other colour schemes keep upstream behaviour.

**Leanback fork edits required: none.** Earlier plans assumed `FocusHighlightHelper`
and `ListRowPresenter` might need changes; the theme-attribute route removes that need.

**Status: mechanism source-verified; visual result unverified on device.**

---

## B. Remote input state machine — implemented and unit-tested

**Question:** can scattered key listeners be replaced with a predictable model?

**Answer: yes.** The existing dispatch chain is:

```
MotherActivity.dispatchKeyEvent
  → KeyTranslator / PlayerKeyTranslator        (remap layer)
  → EventsOverridePlaybackFragment.onInterceptInputEvent
  → VideoPlayerGlue.onKey
  → PlayerUIController.onKeyDown
```

`PlayerUIController.onKeyDown` is the actual problem:

```java
boolean isHandled = handleBackKey(keyCode) || handleMenuKey(keyCode)
        || handleConfirmKey(keyCode) || handleStopKey(keyCode) || handleNumKeys(keyCode)
        || handlePlayPauseKey(keyCode) || handleLeftRightSkip(keyCode) || handleUpDownSkip(keyCode)
        || handleUpSkip(keyCode);
```

Eight handlers race on boolean short-circuit, and each re-derives player state itself.
One key can therefore mean different things depending on which handler claims it first.

### Replacement

`common/.../misc/input/PlayerInputCoordinator` — a **pure** class (no Context, no
singletons, no player reference) exposing:

- `resolveState(dialog, inSeek, suggestions, overlay)` → one of
  `DIALOG > SEEKING > SUGGESTIONS > CONTROLS > NO_OVERLAY` (strict precedence)
- `map(state, keyCode, okTogglesPlayback)` → a single `Action`

Contract implemented:

| State | LEFT / RIGHT | CENTER | UP | DOWN | BACK |
|---|---|---|---|---|---|
| `NO_OVERLAY` | seek | show controls | show controls | recommendations | exit player |
| `CONTROLS` | move between buttons | activate | pass through | recommendations | hide overlay |
| `SUGGESTIONS` | pass through | pass through | pass through | pass through | hide overlay |
| `SEEKING` | seek | pass through | pass through | pass through | pass through |
| `DIALOG` | pass through | pass through | pass through | pass through | pass through |

### Why this is safe for ad-blocking and SponsorBlock

`PASS_THROUGH` means *the coordinator claims nothing*. Every state degrades to upstream
handling rather than swallowing events, so `ContentBlockController` segment skipping and
`SuggestionsController` chapter navigation keep receiving the keys they rely on. A unit
test asserts `PASS_THROUGH` for unrelated keys in **every** state.

`okTogglesPlayback` preserves SmartTube's existing "remap play to OK" option.

**Status: logic verified by JVM unit tests** (`PlayerInputCoordinatorTest`, 22 cases,
no device/emulator/Robolectric needed). **Integration unverified on device.**

---

## C. Network stack baseline — source-verified, nothing changed yet

Read before touching anything, as required.

### Engine selection (already sound — leave the architecture alone)

`ExoMediaSourceFactory.buildHttpDataSourceFactory` selects:

```
PLAYER_DATA_SOURCE_OKHTTP  → OkHttpDataSourceFactory
PLAYER_DATA_SOURCE_CRONET  → CronetDataSourceFactory, but only if CronetManager.getEngine() != null
otherwise                  → DefaultHttpDataSourceFactory
```

Default comes from `Utils.getFasterDataSource()` → Cronet, except OkHttp on
`SHIELD Android TV`. **Cronet with a genuine fallback already exists.** No new network
dependency is needed, and none will be added.

### Measured-from-source configuration (`OkHttpCommons`)

| Setting | Current value | Assessment |
|---|---|---|
| Connect timeout | **20 000 ms** | **Too long.** A stalled connection blocks 20 s before any retry. Prime suspect for the "slow loading / long stalls" complaint. |
| Read timeout | 20 000 ms | Also used as the ExoPlayer datasource read timeout. Generous but defensible for playback. |
| Write timeout | 20 000 ms | Irrelevant to playback. |
| Connection pool | 20 connections, 5 min keep-alive | Good reuse. Leave alone. |
| **Protocols** | **forced to HTTP/1.1** (`fixStreamResetError`) | **Highest-value candidate.** Disables HTTP/2 multiplexing for all OkHttp traffic. Added to fix `StreamResetException`, so it must not be changed without device testing. |
| DNS | system default | Correct. Only overridden if the *user* picks IPv4-first or Google DNS in settings. **No forced DNS, no IPv6 disabling — and none will be added.** |
| TLS | `MODERN_TLS` + extended cipher list | Certificate verification intact. |
| Cert bypass | `configureToIgnoreCertificate` returns early above API 24 | **Does not apply** to a TCL Google TV (API 30+). Verification preserved. |
| Compression | gzip/deflate via `UnzippingInterceptor` | Fine. |
| SABR read timeout | 4 000 ms | Separate, already tight. |

### Methodological warning — benchmark release builds only

`OkHttpCommons.debugSetup()` installs `OkHttpProfilerInterceptor` **and**
`HttpLoggingInterceptor` at `Level.BODY` whenever `BuildConfig.DEBUG` is true. BODY-level
logging serialises every response body to logcat.

**A debug APK is therefore materially slower than release, and debug numbers must never
be compared against the official YouTube app.** All benchmarking uses release builds.

### Playback buffering baseline (`ExoPlayerInitializer.createLoadControl`)

Default is `BUFFER_MEDIUM` (`PlayerData:800`):

| Parameter | Default | `BUFFER_LOW` | `BUFFER_HIGH` | `BUFFER_HIGHEST` |
|---|---|---|---|---|
| minBufferMs | 30 000 | 5 000 | 50 000 | 50 000 |
| maxBufferMs | 30 000 | 5 000 | 50 000 | 100 000 |
| bufferForPlaybackMs | 2 500 | 2 500 | 2 500 | 2 500 |
| bufferForPlaybackAfterRebufferMs | 5 000 | 5 000 | 5 000 | 5 000 |

`bufferForPlaybackMs = 2500` is the single value gating *time to first frame*: playback
will not start until 2.5 s of media is buffered. Against a 2–3 s startup target this is
the dominant controllable term and the first thing to tune.

Allocation cap: `mMaxBufferBytes = deviceRam / 18` (196 MB fallback when RAM reads
negative).

**No buffering, timeout or protocol value has been changed. Each requires before/after
device measurement first.**

---

## D. What Stage 0 did *not* establish

No runtime metric exists yet. The development machine has no connected device, no AVD
and no emulator system images, and an x86 emulator on desktop hardware would not
represent ARM TV frame pacing or decoder behaviour.

See `tools/benchmark/README.md`. The first real baseline must be captured from the TCL
TV before Stream G begins.

---

## E. Pre-existing test-suite breakage (upstream, not DDTube)

Running the full `common` unit-test suite reveals **11 pre-existing failures** that exist
in unmodified upstream SmartTube:

| Suite | Result | Cause |
|---|---|---|
| `PlayerInputCoordinatorTest` (DDTube) | **24 / 24 pass** | — |
| `ScreensaverManagerTest` | 10 / 10 fail | `NoClassDefFoundError: android/webkit/RoboCookieManager` |
| `SuggestionsControllerTest` | 1 / 1 fail | same |

Every failure is thrown from `org.robolectric.Shadows.reset()` during **test teardown**,
not from an assertion. It is a Robolectric 4.6.1 incompatibility with the configured SDK
level, unrelated to any DDTube change.

**Consequence for the per-stage discipline:** "run available tests" means the suites that
can actually pass. Until the Robolectric issue is fixed separately, stage verification
uses:

```powershell
.\gradlew.bat :common:testStstableDebugUnitTest --tests "*PlayerInputCoordinatorTest*" assembleStstableDebug
```

Running the unfiltered suite will always report failure and must not be mistaken for a
regression introduced by a DDTube stage. Fixing the Robolectric teardown is tracked as
separate, optional work: it touches test infrastructure only and changes no shipped code.

---

## F. Feature flags

`common/.../misc/DDTubeFlags` holds compile-time constants, both currently `false`:

- `NAV_RAIL_ENABLED`
- `INPUT_STATE_MACHINE_ENABLED`

Disabled branches are stripped by the compiler, so a flag that is off costs nothing at
runtime and the APK behaves exactly like upstream SmartTube. Flags graduate to real
settings only after device verification.
