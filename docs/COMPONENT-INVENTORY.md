# DDTube — component inventory: retain, replace, remove

Deliverable 3 of 5. The instruction: *"Do not preserve an existing component simply
because modifying it is inconvenient. Do not rewrite working infrastructure
unnecessarily."* Each entry below states which of those two applies and why.

Verdicts: **RETAIN** (do not touch) · **RETAIN+RESTYLE** (keep the mechanism, replace
its appearance) · **REPLACE** (new component, old one deleted) · **BUILD** (does not
exist) · **REMOVE** (delete outright).

---

## 1. Engine and services — RETAIN, untouched

| Component | Verdict | Reason |
|---|---|---|
| `MediaServiceCore` (submodule) | RETAIN | Extraction, InnerTube, auth, PO tokens, SABR. Cannot be edited from this repo; rewriting it would destroy the product. |
| `SharedModules` (submodule) | RETAIN | HTTP stack, prefs, J2V8, updater. Same constraint. |
| `exoplayer-amzn-2.10.6` | RETAIN | Playback. Media3 migration explicitly excluded by M5. |
| `common/.../playback/controllers/*` (14) | RETAIN | Player orchestration, SponsorBlock, ContentBlock, suggestions. Behavioural, not presentational. |
| `ExoMediaSourceFactory` | RETAIN | Network/media wiring. Changes need measurement (N-01), which does not exist. |
| `GlobalPreferences`, `MainUIData`, `PlayerData`, `PlayerTweaksData`, `GeneralData` | RETAIN | Positional serialisation makes edits risky; nothing about the rebuild requires them to change. |
| `SidebarService` | RETAIN | Section model is sound; only its defaults were adjusted. |
| `leanbackassistant` | RETAIN | Google TV home channels. Orthogonal. |

---

## 2. Presentation — the rebuild surface

### 2.1 Navigation and sidebar

| Component | Verdict | Notes |
|---|---|---|
| `BrowseFragment` | RETAIN+RESTYLE | Hosts everything; replacing it means replacing `BrowseSupportFragment`, which owns headers, rows, transitions and focus. Too much blast radius for the gain. |
| `ExtendedHeadersSupportFragment` | RETAIN | SmartTube's headers host. |
| `IconHeaderItemPresenter` | **REPLACE** | Currently a `RowHeaderPresenter` subclass patched with alpha tricks and a static expanded flag. Should become a proper `DDTubeNavRowPresenter` with explicit collapsed/expanded states, its own layout, and no reliance on select-level side effects. |
| `layout/icon_header_item.xml` | **REPLACE** | Must support icon-only and icon+label without changing root geometry — the 2.4.1 regression came from changing it. |
| The `NAV_RAIL_ENABLED` mechanism | **REMOVE** | Drove the rail from a focus listener, a bind-time static and a theme margin that disagreed with the real headers width. Replace with one owner of rail state. |
| `NavigateTitleView` | RETAIN+RESTYLE | Already DDTube's. Needs the account/profile affordance and alignment work. |
| `DDTubeSearchFieldView` | RETAIN | Correct approach, already DDTube's. |

### 2.2 Cards and shelves

| Component | Verdict | Notes |
|---|---|---|
| `VideoCardPresenter` | RETAIN+RESTYLE | Holds dimension logic, preview, badges, multiline rules. The white-fill bug was in its theme inputs, not its structure. |
| `ComplexImageCardView` / `ComplexImageView` | RETAIN+RESTYLE | Already carries the DDTube focus border and badge. Needs the channel avatar (C-04). |
| `lb_image_card_view.xml` + themed title/content | RETAIN+RESTYLE | Correct structure (thumbnail above, info below). |
| `GridFragmentHelper` | RETAIN | Resolution-aware sizing. Its column-rounding behaviour is now understood and is a tool, not a bug. |
| `CustomListRowPresenter` | RETAIN+RESTYLE | Shelf headings and spacing live here. |
| `ShortsCardPresenter` | RETAIN | Vertical card for the Shorts grid. |
| **Shelf/card component API** | **BUILD** | A-08. One `DDTubeCard` + `DDTubeShelf` contract so Home, Search, Library and Channel stop diverging. |

### 2.3 Player

| Component | Verdict | Notes |
|---|---|---|
| `PlaybackFragment` | RETAIN+RESTYLE | 1700 lines of lifecycle, PiP, background playback, subtitles, chat, screensaver. Rewriting it would be rewriting working infrastructure. |
| `layout/lb_playback_fragment.xml` | RETAIN+RESTYLE | Already carries the DDTube title block. |
| `PlaybackTransportRowPresenter` (mod) | RETAIN+RESTYLE | Already extended with a third dock. |
| `layout/lb_playback_transport_controls_row.xml` | RETAIN+RESTYLE | Already DDTube's. Needs E-07 (grouped pill) and E-04 (avatar). |
| `ControlButtonPresenterSelector` (mod) | RETAIN+RESTYLE | Now owns sizing, focus inversion and labels. |
| `lb_control_button_primary/secondary.xml` | RETAIN | Already DDTube's. |
| `VideoPlayerGlue` | RETAIN+RESTYLE | Action registry. Needs the avatar action and the captions/settings split. |
| `PlayerInputCoordinator` | **RETAIN, still disabled** | Sound design, 24 tests, but M16 forbids enabling it without integration testing. Enable only after L-06's device test. |

### 2.4 Shorts

| Component | Verdict | Notes |
|---|---|---|
| `ShortsGridFragment` (8 lines) | RETAIN | The *grid* is fine; it is the browse entry point. |
| Shorts **playback experience** | **BUILD** | F-01. A dedicated fragment: vertical surface, action rail, creator panel, its own key handling. Must not route through the full player overlay (F-10). |
| Shorts preload | **BUILD** | F-06, after F-02's diagnosis — not before. |
| `SHORTS_BACKDROP_ENABLED` | **REMOVE** | Superseded by the real viewer. |

### 2.5 Search, Library, Settings, dialogs, profile

| Component | Verdict | Notes |
|---|---|---|
| `SearchTagsFragment` / `SearchSupportFragment` | RETAIN+RESTYLE | Keyboard, suggestions and history work; appearance is leanback's. |
| `SearchFieldPresenter` | RETAIN+RESTYLE | |
| `layout/lb_search_bar.xml` | **REPLACE** | Must match the top-bar field (D-01) so search looks like one thing in two places. |
| `VideoGridFragment` (Library/History/Playlists) | RETAIN+RESTYLE | |
| **Library destination** | **BUILD** | G-03. One Library screen grouping history, playlists and saved, as YouTube does. |
| `SettingsGridFragment`, `SettingsCardPresenter` | RETAIN+RESTYLE | |
| `App.Theme.DDTube.Preferences` + `PreferenceTheme.DDTube` | RETAIN+RESTYLE | Window and guidance themed; rows, switches, dialog internals are not (J-02). |
| `AppDialogFragment` + 5 preference dialogs | **REPLACE** | K-01. The most visibly upstream surface left. |
| `leanback_list_preference_*.xml`, `dialog_list_preference_item_multi.xml` | **REPLACE** | Same. |
| **Profile/account screen** | **BUILD** | I-01. |
| `ErrorDialogFragment`, `ErrorSupportFragment` | RETAIN+RESTYLE | M-03. |
| **Loading / skeleton components** | **BUILD** | M-01, M-02. |

### 2.6 Design system

| Component | Verdict | Notes |
|---|---|---|
| `values/colors.xml` DDTube tokens | RETAIN | Correct and complete. |
| `values/dimens.xml` DDTube tokens | RETAIN+RESTYLE | Grew ad hoc; needs a spacing scale and an icon scale (A-05). |
| `values/styles.xml` `TextAppearance.DDTube.*` | RETAIN+RESTYLE | 9 styles; needs the A-04 typeface decision settled first. |
| `App.Theme.DDTube.*` | RETAIN+RESTYLE | Browse/Player/Preferences/GuidedStep exist; dialogs and search are unthemed. |
| **Component library** | **BUILD** | A-08. The missing layer that everything above keeps working around. |
| `@font/manrope` + 4 instanced TTFs | **PENDING A-04** | Unused since 2.4.2 moved to Roboto. Remove only once the typeface decision is final. |

---

## 3. Remove outright

| Item | Reason |
|---|---|
| `NAV_RAIL_ENABLED` and its three mechanisms | Replaced by a single rail-state owner. |
| `SHORTS_BACKDROP_ENABLED` | Superseded by the real Shorts viewer. |
| `assets/fonts/Roboto-*.ttf` (5 files) | Platform Roboto is used; these are dead weight (`AUDIT.md` C3). |
| 36 packaged `.proto` source files | Dead weight in the APK (`AUDIT.md` C3). |
| `READ_PRIVILEGED_PHONE_STATE` | Declared, can never be granted (`AUDIT.md` A2). |
| Manrope TTFs | Only after A-04 is settled. |

---

## 4. Explicitly NOT to be rewritten

Recording this so the rebuild does not drift into it:

- Anything inside the two submodules or the three vendored forks.
- `PlaybackFragment`'s lifecycle, PiP, background-playback and subtitle handling.
- The preferences serialisation format.
- The HTTP/network stack, absent measurements (N-01).
- ExoPlayer buffer configuration, absent measurements (N-06).
- `BrowseSupportFragment`'s row/header/transition machinery.
