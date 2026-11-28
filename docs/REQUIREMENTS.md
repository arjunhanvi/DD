# DDTube — requirements traceability matrix

Deliverable 1 of 5. Companions: [ARCHITECTURE-MAP.md](ARCHITECTURE-MAP.md),
[COMPONENT-INVENTORY.md](COMPONENT-INVENTORY.md), [ROADMAP.md](ROADMAP.md),
[LIMITATIONS.md](LIMITATIONS.md).

---

## 0. Provenance — where these requirements came from, and one correction

The instruction was to retrieve and read the complete original specification from
the conversation and project files, not to work from earlier summaries. That was
done by parsing the raw session transcripts directly:

| Source | Records scanned | Genuine user messages |
|---|---|---|
| `970d5484-…jsonl` (current session, 24 MB) | 726 user-role records | 17 |
| `11aa7c50-…jsonl` (10 MB) | — | 10 (all duplicates of the above) |
| `b8bc5b15-…jsonl` (1.9 MB) | — | 4 (all duplicates) |
| `~/.claude/uploads/970d5484-…/` | — | 2 PNG design mockups |
| `C:\DD` working tree | — | `docs/VISUAL-SPEC.md`, `reference-screenshots/` |

**Correction, stated plainly: no document titled "COMPLETE YOUTUBE TV EXPERIENCE
REPLICATION" exists in any of those places.** The exact string appears three times
across 36 MB of transcript, and every occurrence is inside the most recent message,
referring to it. It is not in the earlier sessions (0 hits each), not in the uploads
folder, and not in the repository.

This is not a claim that it was never written — it may have been produced in a
different Claude project, a different tool, or another conversation. It is a
statement about what is retrievable from here. If it exists elsewhere, paste it and
every requirement in it will be folded into this matrix with new IDs.

What **is** retrievable is 99 KB of specification across 17 messages, and between
them they cover every area named in that description — architecture, design
philosophy, navigation, Home, Live, Library, Search, Player, Shorts, profiles,
settings, interaction states, remote UX, performance, application state and
acceptance tests. Those 17 messages are the requirement baseline below. Nothing in
them has been omitted; where a requirement was later withdrawn by the user, it is
recorded as SUPERSEDED rather than deleted.

### Source message index

| Src | Date | Title / subject |
|---|---|---|
| M1 | 27 Nov 09:40 | PROJECT: DDTube — Premium Android TV YouTube Experience |
| M2 | 27 Nov 09:55 | Additional inspection constraints |
| M3 | 27 Nov 10:39 | Objective revision — function as the OFFICIAL YOUTUBE TV APP |
| M4 | 27 Nov 16:32 | Stage 0 approval + "MUST FEEL AS FAST AS OFFICIAL YOUTUBE TV" |
| M5 | 27 Nov 17:06 | Build, Brand, Release, Downloader-installable |
| M6 | 27 Nov 17:43 | CHANGE OF DIRECTION — ad-free experience, not a clone |
| M7 | 27 Nov 18:20 | DDTube 2.0 — FULL YOUTUBE TV EXPERIENCE. NO COMPROMISE |
| M8 | 27 Nov 18:57 | VISUAL REBUILD FROM MY FOUR YOUTUBE TV REFERENCE PHOTOS |
| M9 | 27 Nov 19:22 | EXECUTION ORDER — stages A–M |
| M10 | 28 Nov 03:47 | VIDEO-TO-VIDEO VISUAL GAP ANALYSIS |
| M11 | 28 Nov 05:19 | PRODUCT OWNERSHIP, ZERO THIRD-PARTY BACKEND |
| M14 | 28 Nov 07:11 | 2.4.0 not accepted |
| M15 | 28 Nov 07:54 | Publish 2.4.1 prerelease, then screen-by-screen redesign |
| M16 | 28 Nov 09:02 | COMPLETE TV UI/UX REBUILD — phases 1–8 |
| M17 | 28 Nov 10:55 | FORMAL PROJECT DIRECTION CHANGE — this matrix |

M6 reversed M1–M5 ("stop all UI redesign work"); M7 reversed M6. Both are kept, and
M6's requirements are marked SUPERSEDED-BY-M7 rather than dropped, because its
*preservation* clauses were never withdrawn and remain binding.

### Status legend

| Code | Meaning |
|---|---|
| **DONE-V** | Implemented **and verified on the television**. |
| **DONE-U** | Implemented and present in the shipped APK; **never rendered**. |
| **PARTIAL** | Some of the requirement implemented, remainder specified below. |
| **NOT-DONE** | Not implemented. |
| **BLOCKED** | Cannot proceed; cause recorded in LIMITATIONS.md. |
| **SUPERSEDED** | Withdrawn by a later instruction; retained for the record. |
| **N/A** | Not achievable as stated; see LIMITATIONS.md. |

**There are currently zero DONE-V requirements in the UI areas.** No DDTube build
has ever been observed rendering, by me. That is the single most important fact in
this document and it is why `DONE-U` exists as a separate code: it means "the code
is there and compiles", which the brief correctly says is not evidence of anything.

---

## A. Design system and reusable components

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| A-01 | Background #0F0F0F, primary #FFFFFF, secondary #AAAAAA, accent #FF0000 | M1 | DONE-U | `ddtube_background/_text_primary/_text_secondary/_accent` defined and applied via `App.Theme.DDTube.*` | `values/colors.xml`, `values/styles.xml` | Screenshot at 1080p | none |
| A-02 | Dark charcoal background, white primary, muted secondary, **restrained** red accent | M16 | PARTIAL | Colours correct. "Restrained" unverified: red is still used for the focused-toggle tint and progress | same | Visual review | none |
| A-03 | One consistent typography system: display, section heading, video title, channel, metadata, button, sidebar label | M8 | DONE-U | 7 `TextAppearance.DDTube.*` styles exist and are referenced | `values/styles.xml`, `values/dimens.xml` | Screenshot comparison | none |
| A-04 | Investigate YouTube Sans licensing; if unavailable use closest legal face | M8, M16 | **DONE-V** | Investigated: YouTube Sans is proprietary, not redistributable. Manrope was chosen; M16 then demanded "complete YouTube fonts", so 2.4.2 moved to Roboto — which is the face YouTube TV actually uses for UI. **This directly contradicts M8's "do not leave Roboto unchanged" and M16's "Consistent Manrope typography".** **Settled 28 Nov: Roboto.** Manrope removed entirely (4 TTFs, family resource and OFL licence; 160 KB off the APK). | `values/styles.xml`, `values/ddtube_components.xml` | — | APK carries zero Manrope entries |
| A-05 | Consistent icon sizes | M16 | PARTIAL | Five-step icon scale defined; sidebar ported to it. Player glyphs and top-bar orbs not yet | `values/ddtube_tokens.xml`, `layout/icon_header_item.xml` | Visual audit | Tokens in resource table |
| A-06 | High-contrast focus indicators, consistent selected/focused/pressed/disabled states | M16 | DONE-U | Full five-state matrix: `ddtube_surface_pill/circle/card` plus two colour state lists. Pressed and disabled now exist, which they did not before | `drawable/ddtube_surface_*.xml`, `color/ddtube_content_on_surface*.xml`, `values/ddtube_state_colors.xml` | D-pad walk of every control | Resources in APK |
| A-07 | Smooth, restrained animations | M16 | PARTIAL | Motion tokens defined (fast 120 / normal 200 / slow 320 ms, focus scale 1.0). Card zoom and orb pulse already removed. **Tokens not yet applied to the animations that exist** | `values/ddtube_tokens.xml`, `ViewUtil.java` | Frame pacing capture | Tokens in APK |
| A-08 | Reusable components for navigation, cards, shelves, search, dialogs, player controls, settings | M16 | PARTIAL | Style layer built: 12 `Widget.DDTube.*` styles over the token scales. **Dialogs and settings have no component yet, no custom View classes, and the screens are not ported onto it** | `values/ddtube_components.xml`, `values/ddtube_tokens.xml` | Catalogue capture | 12 styles in resource table |
| A-09 | Do not create a different visual language per screen | M16 | PARTIAL | Browse/player themed; settings themed in 2.4.1; dialogs, search results, channel pages, error screens still leanback defaults | `values/styles.xml` | Visual audit of all screens | none |
| A-10 | Proper card aspect ratios | M16 | DONE-U | 270×152dp = 16:9 | `values/dimens.xml` | Measure a screenshot | none |

---

## B. Navigation and sidebar

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| B-01 | Collapsible left sidebar, compact when browsing, expands smoothly on focus | M1, M3 | NOT-DONE | Built in 2.0.0–2.4.1, reported broken from the TV, **disabled in 2.4.2** (`NAV_RAIL_ENABLED = false`). Currently leanback's stock sidebar | `DDTubeFlags.java`, `BrowseFragment.java`, `IconHeaderItemPresenter.java` | D-pad into/out of sidebar | Reported broken on TV |
| B-02 | Collapsed: icon-only rail, content begins ≈8% of screen width | M9 | NOT-DONE | `browseRowsMarginStart` override removed in 2.4.2 after it clipped content | `values/styles.xml` | Measure screenshot | none |
| B-03 | Expanded: content **shifts right**, must NOT overlay; begins ≈27% | M9 | NOT-DONE | `applyNavRailState()` existed; disabled with B-01 | `BrowseFragment.java` | Measure both states | none |
| B-04 | Selected item = near-white pill, dark icon and label | M8, M9 | DONE-U | `applySelectedPill()`, threshold 0.5 | `IconHeaderItemPresenter.java`, `ddtube_nav_selected_pill.xml` | Screenshot | Visible in the user's own recording |
| B-05 | Icons and text vertically aligned | M9 | DONE-U | `gravity="center_vertical"` in `icon_header_item.xml` | `layout/icon_header_item.xml` | Screenshot | none |
| B-06 | Sidebar divider between navigation and topic blocks | M14 | NOT-DONE | Built in 2.4.1; **reverted in 2.4.2** because the layout restructure it needed is the prime suspect for the broken sidebar | — | — | — |
| B-07 | Destinations: Search, Home, Shorts, Subscriptions, Library, History, Settings | M1, M3 | DONE-U | All exist as `BrowseSection`s | `BrowsePresenter.java`, `SidebarService.java` | Open each | none |
| B-08 | Replace Live with Shorts; clicking Shorts goes to Shorts | M16 | PARTIAL | Live/Kids/Sports/Gaming/News disabled by default in 2.4.2. **First-run default only — an existing install keeps its saved sidebar** | `SidebarService.java` | Fresh install | none |
| B-09 | Do not lose focus when opening/closing the rail | M8 | BLOCKED | Untestable without a device | — | D-pad test | — |
| B-10 | Profile/account interface | M17 | NOT-DONE | Account orb exists in the title bar; no profile screen | `NavigateTitleView.java` | — | — |

---

## C. Home and content discovery

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| C-01 | App opens directly to a rendered Home screen | M16 | DONE-U | Boot section = Home unless signed out | `BrowsePresenter.java` | Cold launch | none |
| C-02 | Horizontal shelves with correct spacing | M7, M8 | PARTIAL | Shelves render via leanback `ListRow`; spacing never measured against the reference | `VideoRowsFragment.java` | Measure screenshot | none |
| C-03 | Card dimensions derived from the reference footage, **not guessed** | M16 | DONE-U | Measured ≈366×203dp at 960dp panel. Corrected to 270×152dp in 2.4.2 after finding `GridFragmentHelper` inflates cards to fill whole columns (356dp → 2 columns → 415dp rendered) | `values/dimens.xml`, `GridFragmentHelper.java` | Measure screenshot | Arithmetic in commit `715f2f3fa` |
| C-04 | Card content: 16:9 thumb, rounded corners, duration, progress, channel avatar, title, channel name, views+date | M1 | PARTIAL | Thumb, corners, duration badge, progress, title, channel, metadata present. **Channel avatar on the card is not implemented** | `ComplexImageCardView.java`, `lb_image_card_view.xml` | Screenshot | none |
| C-05 | Focus: subtle white border ≈3px, corner radius preserved, **no background fill**, no border when unfocused | M9, M16 | DONE-U | 3dp border drawable; focus zoom removed; **the white metadata fill bug was found and fixed in 2.4.2** (`cardSelectedBackground` was #F1F1F1) | `ddtube_card_focus_border.xml`, `VideoCardPresenter.java`, `values/styles.xml` | Screenshot, focused + unfocused | Root cause in commit `715f2f3fa` |
| C-06 | "No clipped text" | M16 | PARTIAL | Clipping was caused by C-07; title is 2-line clamped, subtitle 1-line | `VideoCardPresenter.java` | Screenshot | none |
| C-07 | Content must not be clipped or misaligned | M16 | DONE-U | Root cause: `browseRowsMarginStart` = 80dp vs `lb_browse_headers_width` = 270dp. Override removed in 2.4.2 | `values/styles.xml` | Screenshot | Arithmetic in commit `715f2f3fa` |
| C-08 | Shelves: Continue Watching, Recommended, Recently watched, Subscriptions, trending/popular | M3, M16 | PARTIAL | Whatever the YouTube home feed returns is shown. No DDTube-side shelf curation | `BrowsePresenter.java` | Signed-in inspection | none |
| C-09 | Wide featured/hero content area where supported | M16 | NOT-DONE | Not built. YouTube TV's own home has no hero band; the design mockups do | — | — | `LIMITATIONS.md` L-06 |
| C-10 | Proper loading and empty states | M16 | NOT-DONE | Upstream spinner only. No skeletons, no designed empty state | — | — | — |
| C-11 | Use the real YouTube feed; do not invent shelves or static data | M9, M16 | DONE-U | No fabricated content anywhere | `BrowsePresenter.java` | Signed-in inspection | Engine untouched |
| C-12 | No sponsored/advertising cards | M8 | DONE-U | ContentBlock/ad-blocking inherited unmodified | engine | Signed-in inspection | none |
| C-13 | Polished at 1920×1080 and adaptive to other TV resolutions | M9 | PARTIAL | `GridFragmentHelper` is resolution-aware. Never checked at any resolution | `GridFragmentHelper.java` | Screenshot at 2+ resolutions | none |

---

## D. Search and results

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| D-01 | Wide rounded search field, not a circular orb | M8, M16 | DONE-U | `DDTubeSearchFieldView` subclasses `SearchOrbView` from inside `androidx.leanback.widget` to override the package-private layout and focus hooks | `androidx/leanback/widget/DDTubeSearchFieldView.java`, `layout/ddtube_search_field.xml` | Screenshot + focus | none |
| D-02 | Separate microphone control | M8, M16 | DONE-U | `ddtube_mic_orb` → `SearchPresenter.startVoice()` | `layout/lb_title_view.xml`, `NavigateTitleView.java` | Press it | none |
| D-03 | Easy access, good focus priority for the search bar | M16 | PARTIAL | Reachable from the title bar and from the sidebar Search row. Priority never measured against a real D-pad walk | `NavigateTitleView.java` | D-pad walk | none |
| D-04 | D-pad-friendly keyboard | M1, M7 | DONE-U | Upstream leanback search, unmodified | `SearchTagsFragment.java` | Type a query | none |
| D-05 | Search suggestions | M1, M7 | DONE-U | Upstream, unmodified | engine | Type a query | none |
| D-06 | Search history | M1, M7 | DONE-U | Upstream, unmodified | engine | — | none |
| D-07 | Results with proper video cards | M7 | PARTIAL | Uses the same `VideoCardPresenter`, so inherits C-03/C-05 fixes. Results layout never reviewed | `SearchTagsFragment.java` | Screenshot | none |
| D-08 | Correct focus restoration after search | M16 | BLOCKED | Untestable without a device | — | D-pad test | — |
| D-09 | Working voice search where supported | M16 | DONE-U | Wired; `net.gotev:speech` + platform recogniser | `SearchPresenter.java` | Speak a query | none |
| D-10 | Clear loading and empty states | M1 | NOT-DONE | Upstream defaults | — | — | — |

---

## E. Video player and controls

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| E-01 | Title and metadata at the **top** of the screen | M8, M16 | DONE-U | `ddtube_player_title_group` added to the fragment layout, above the dimming background, below the controls dock; transport row's `controls_card` hidden | `layout/lb_playback_fragment.xml`, `PlaybackFragment.java` | Screenshot during playback | none |
| E-02 | Full-width timeline, elapsed left, duration right | M8 | DONE-U | Rebuilt in 2.1.0 | `layout/lb_playback_transport_controls_row.xml` | Screenshot | none |
| E-03 | Chapter information beside the time | M16 | DONE-U | `ddtube_chapter_title`, fed from `SuggestionsController` via `setSeekPreviewTitle` | same, `PlaybackFragment.java` | Play a chaptered video | none |
| E-04 | Left group: channel avatar, Description, Subscribe | M8, M9, M16 | PARTIAL | Third dock added to the transport row; Subscribe + Description moved into it. **The channel avatar is not in the group** | `PlaybackTransportRowPresenter.java`, `VideoPlayerGlue.java` | Screenshot + D-pad | none |
| E-05 | Centre group: Previous, prominent Play/Pause, Next | M8, M9, M16 | DONE-U | Play disc 72dp vs 56dp neighbours | `ControlButtonPresenterSelector.java`, `values/dimens.xml` | Screenshot | none |
| E-06 | Right group: Like, Dislike, Comments, Save, supported actions | M8, M16 | DONE-U | Secondary dock, 44dp discs | `VideoPlayerGlue.java` | Screenshot | none |
| E-07 | Right group inside **one translucent pill** | M9 | NOT-DONE | Individual circles, not a shared pill | — | Screenshot | — |
| E-08 | Separate captions and settings controls | M16 | PARTIAL | Both exist as actions in the secondary group, not visually separated | `VideoPlayerGlue.java` | Screenshot | none |
| E-09 | Consistent translucent idle circles, clear white focused circles | M16 | DONE-U | `ddtube_control_button_bg.xml` selector; glyph inverts on focus, tint cleared on blur so toggle states survive | `ControlButtonPresenterSelector.java` | Screenshot, focused + idle | none |
| E-10 | Focused labels beneath controls | M16 | DONE-U | Label always laid out, visibility toggled, so row height is stable | `layout/lb_control_button_primary.xml` + `_secondary.xml` | Screenshot | none |
| E-11 | Every button performs its real action; no decorative buttons | M16 | DONE-U | All actions are upstream `Action` instances with their handlers intact | `VideoPlayerGlue.java` | Press each | none |
| E-12 | Seek preview thumbnails | M1, M8 | DONE-U | Upstream, preserved; ids retained through the layout rebuild | `layout/lb_playback_transport_controls_row.xml` | Scrub | none |
| E-13 | Quality, speed, captions, audio/subtitle selection, Stats for Nerds | M1 | DONE-U | Upstream settings, unmodified | engine | Open settings | none |
| E-14 | DOWN reveals Up Next / recommendations without interrupting playback | M1, M3 | DONE-U | Upstream behaviour, unmodified | `PlaybackFragment.java` | Press DOWN | none |
| E-15 | Verify the playback fragment actually inflates the new controls layout and they are visible during playback | M16 | BLOCKED | Resource presence verified in `resources.arsc`; **inflation at runtime is not verified** | — | Screenshot during playback | — |
| E-16 | Player background flat dark; video is the primary element | M10 | DONE-U | Already flat dark; the dominant-colour backgrounds in the footage were YouTube's own Shorts styling | `PlaybackFragment.java` | Screenshot | `VIDEO-GAP-ANALYSIS.md` |
| E-17 | Do not render advertising cards or prompts | M9 | DONE-U | Inherited | engine | — | none |

---

## F. Shorts

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| F-01 | Dedicated vertical full-screen Shorts viewer, one Short fills the screen | M7, M8, M16, M17 | **NOT-DONE** | Shorts is a grid section (`TYPE_SHORTS_GRID` → `ShortsGridFragment`, 8 lines) feeding the ordinary player. **No dedicated viewer exists.** This is the largest outstanding requirement | `ShortsGridFragment.java`, `BrowseSectionFragmentFactory.java` | Full walkthrough | — |
| F-02 | Investigate the infinite-loading cause before implementing | M16 | **NOT-DONE** | 2.4.2 reverted the three DDTube changes on the Shorts path to isolate them. **That is not a diagnosis and must not be presented as one.** Root cause unknown | `VideoLoaderController.java`, `PlayerTweaksData.java`, `DDTubeFlags.java` | Logcat during a hang | — |
| F-03 | Determine: feed request succeeds? valid sources? player prepares? ready state? surface attached? next item loads? errors swallowed? | M16 | NOT-DONE | Requires a logcat from the television; cannot be answered statically | — | `adb logcat` during hang | — |
| F-04 | Automatic playback of the current Short | M7 | DONE-U | Inherited from the main player | engine | — | none |
| F-05 | UP/DOWN moves between Shorts | M7, M8 | PARTIAL | Via `isQuickSkipShortsAltEnabled`, **reverted to upstream default (off) in 2.4.2** | `PlayerTweaksData.java` | D-pad test | — |
| F-06 | Preload the next Short; no black screens between videos | M7, M8 | NOT-DONE | Shorts preload was added, then removed in 2.4.2 (a Short is shorter than the threshold for its whole duration, so it fired on every swipe) | `VideoLoaderController.java` | Transition timing | — |
| F-07 | Right-side action rail: like, dislike, comments, share | M16 | NOT-DONE | — | — | — | — |
| F-08 | Creator and video information panel | M16 | NOT-DONE | — | — | — | — |
| F-09 | Dominant-colour background or edge treatment | M16 | NOT-DONE | Added in 2.4.1, disabled in 2.4.2 (`SHORTS_BACKDROP_ENABLED = false`) pending the F-02 diagnosis | `DDTubeFlags.java` | Screenshot | — |
| F-10 | Remove SmartTube-style controls from Shorts; do not merely hide them if their key handlers still interfere | M16 | NOT-DONE | Shorts uses the full player overlay including every transport control | — | D-pad test | — |
| F-11 | Proper loading, retry and error states | M16 | NOT-DONE | — | — | — | — |
| F-12 | Preserve ad-free playback in Shorts | M7 | DONE-U | Same engine path | engine | — | none |

---

## G. Library, H. Content details, I. Profile, J. Settings, K. Dialogs

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| G-01 | Library: watch history | M16 | DONE-U | Upstream `TYPE_HISTORY` section | `BrowsePresenter.java` | Open it | none |
| G-02 | Library: playlists | M16 | DONE-U | Upstream `TYPE_USER_PLAYLISTS` | same | Open it | none |
| G-03 | Library: saved content and supported features | M16 | PARTIAL | Sections exist; no unified "Library" destination grouping them as YouTube does | same | — | — |
| G-04 | Library visual rebuild | M17 | NOT-DONE | Still upstream grid presentation | `VideoGridFragment.java` | — | — |
| H-01 | Content details / description surface | M17 | PARTIAL | Description reachable from the player action; no details screen | `VideoInfoAction.java` | — | — |
| I-01 | Profile/account interface | M17 | NOT-DONE | Account orb + account dialog only | `NavigateTitleView.java` | — | — |
| I-02 | Do not replace the YouTube account with a DDTube account | M8 | DONE-U | No DDTube account exists | engine | — | `AUDIT.md` §7 |
| J-01 | Settings in consistent DDTube design, readable TV typography | M16 | DONE-U | `App.Theme.DDTube.Preferences` + `PreferenceTheme.DDTube` + GuidedStep styles added in 2.4.1 | `values/styles.xml` | Screenshot | none |
| J-02 | No unrelated Leanback default styling in settings | M16 | PARTIAL | Window/text/guidance themed; list rows, switches and dialog internals not | same | Screenshot | none |
| J-03 | Proper selection and focus in settings | M16 | BLOCKED | Untestable without a device | — | D-pad test | — |
| J-04 | Advanced SmartTube settings remain accessible but uncluttered | M1 | DONE-U | Untouched, reachable from the player settings | engine | — | none |
| K-01 | Dialogs and contextual menus rebuilt | M17 | NOT-DONE | `AppDialogFragment` and the preference dialogs are upstream | `AppDialogFragment.java` | — | — |

---

## L. Remote-control interaction

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| L-01 | CENTER: play/pause or reveal controls by state | M1, M3, M7 | DONE-U | Upstream default already matches (`OK_ONLY_UI`) | engine | Press it | none |
| L-02 | LEFT/RIGHT: seek when appropriate, navigate controls when the row is active | M1, M9 | DONE-U | Upstream default (`QuickSkipVideos` off) already matches | engine | Press them | none |
| L-03 | UP: reveal player controls | M1 | DONE-U | Upstream | engine | Press it | none |
| L-04 | DOWN: reveal recommendations | M1 | DONE-U | Upstream | engine | Press it | none |
| L-05 | BACK dismisses the overlay first, then navigates back | M1, M9 | DONE-U | Upstream | engine | Press it twice | none |
| L-06 | State-based input model instead of scattered key listeners | M3 | NOT-DONE | `PlayerInputCoordinator` written, 24 JVM tests pass, **shipped OFF** per M16's instruction not to enable an experimental coordinator without integration testing | `PlayerInputCoordinator.java`, `DDTubeFlags.java` | Integration test on device | 24 unit tests |
| L-07 | Correct focus restoration, no focus traps, no accidental app exits | M1 | BLOCKED | Untestable without a device | — | D-pad walk | — |
| L-08 | Consistent long-press behaviour | M1 | DONE-U | Upstream long-click handling preserved through the control-button rebuild | `ControlButtonPresenterSelector.java` | Long-press a control | none |
| L-09 | No conflicting key handlers, no random focus loss, no inaccessible controls | M7 | BLOCKED | The three-dock player row is the known risk; flag-gated | `DDTubeFlags.PLAYER_LEFT_CONTROLS_ENABLED` | D-pad walk | — |
| L-10 | Do not break existing SmartTube shortcuts | M3 | DONE-U | No key handler was replaced; the coordinator was a fallback and is now off | `PlayerUIController.java` | — | none |

---

## M. Loading, error and recovery states

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| M-01 | Designed loading states across the app | M16, M17 | NOT-DONE | Upstream spinner | — | — | — |
| M-02 | Loading placeholders on Home | M10 | NOT-DONE | — | — | — | — |
| M-03 | Error and recovery states | M17 | PARTIAL | Upstream `ErrorDialogFragment` / `ErrorSupportFragment`, unstyled | `ErrorDialogFragment.java` | — | — |
| M-04 | Network recovery after interruption | M1, M4 | DONE-U | Upstream ExoPlayer + Cronet behaviour, untouched | engine | Wi-Fi off/on | none |

---

## N. Performance and lifecycle

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| N-01 | Measure cold launch, home first-content, search response, thumbnail load, time to first frame, rebuffer frequency, seek, network recovery, memory, frame pacing, long-playback stability | M4, M7, M11 | **BLOCKED** | Harness written and syntax-checked; **never run**. No baseline exists | `tools/benchmark/ddtube-bench.ps1` | Run on the TCL | **none** |
| N-02 | Benchmark against official YouTube on the same device/network/video | M4, M7 | N/A | A sideloaded app and a system app do not start on equal terms; the harness deliberately refuses to produce this number | `tools/benchmark/README.md` | — | `LIMITATIONS.md` L-05 |
| N-03 | Do not claim DDTube is as fast as YouTube TV without measurement | M4, M5, M7 | DONE-V | No such claim has been made | — | — | This document |
| N-04 | Exportable diagnostic report from the TV | M7 | NOT-DONE | — | — | — | — |
| N-05 | Instrument home load, search latency, TTFF, buffering, rebuffers, seek, Shorts transition, network recovery | M7, M8 | NOT-DONE | No instrumentation added to the app | — | — | — |
| N-06 | Tune ExoPlayer buffers only after measurement | M1, M4, M7 | DONE-U | Deliberately untouched — correct, since N-01 has no baseline | engine | — | Engine diff is empty |
| N-07 | Do not disable TLS verification, force DNS, disable IPv6, force 4K/AV1 | M7, M8 | DONE-U | Verified from the APK: DoH builders unreachable, no DNS forced | engine | — | `AUDIT.md` §4.3 |
| N-08 | Working next-video preload | M7 | DONE-U | Upstream's `preloadNextVideoIfNeeded()` was dead code; now called from `onTickle()` with a guard | `VideoLoaderController.java` | Timing capture | none |
| N-09 | Stable memory during extended viewing | M5, M7 | BLOCKED | Untestable without a device | — | 4 h session | — |

---

## O. Branding, identity, release and process

| ID | Requirement | Src | Status | Implementation / gap | Files | Test required | Evidence |
|---|---|---|---|---|---|---|---|
| O-01 | App name DDTube, id `com.arjunhanvi.ddtube` | M1, M5 | DONE-V | Verified by `aapt` on every release | `smarttubetv/build.gradle` | `aapt dump badging` | Verified each build |
| O-02 | Coexists with official YouTube and SmartTube | M1 | DONE-U | Distinct application id | same | Install all three | none |
| O-03 | Original launcher icon, TV banner, splash, adaptive icon | M5, M7 | DONE-U | Rebuilt in 2.4.2: full-bleed legacy PNG + adaptive icon; verified resolving to a v26 XML in `resources.arsc` | `tools/make_icon.py`, `mipmap-anydpi-v26/app_icon.xml` | Look at the launcher | Resource table |
| O-04 | Red rounded mark, white star replacing the play triangle | M7, M8 | SUPERSEDED | Star shipped 2.0.0–2.4.1. M16 called the icon unacceptable; 2.4.2 uses the double chevron from the user's own design images | `tools/make_icon.py` | — | — |
| O-05 | No SmartTube branding visible | M5 | DONE-U | Also removed: upstream donation addresses, support channels, update feed | `donations.xml`, `feedback.xml`, `update_urls.xml` | Open About | `AUDIT.md` B3–B5 |
| O-06 | Do not copy Google's logo or wordmark | M5, M8 | DONE-V | Not copied. M16 asked for "complete YouTube fonts and design including the logo"; the logo part is declined | — | — | `LIMITATIONS.md` L-01 |
| O-07 | Keystore outside Git, same signing identity for all updates | M5 | DONE-V | `e1937158…` on every release, 1.0.0 → 2.4.2 | `keystore.properties` (untracked) | `apksigner` | Verified each build |
| O-08 | Signed universal APK at the stable `latest` URL | M5, M7 | DONE-V | Verified by download + `cmp` on every release | — | Download and hash | Verified each build |
| O-09 | GitHub Pages landing page | M7 | DONE-V | HTTP 200 | `docs/index.html` | `curl` | Verified |
| O-10 | Preserve `master`, upstream and release history | M7 | DONE-V | All 8 releases intact | — | `gh release list` | Verified |
| O-11 | Zero third-party backend; no Firebase/analytics/telemetry/ads | M11 | DONE-U | 28 SDK prefixes scanned in the DEX, all zero | — | DEX scan | `AUDIT.md` §6 |
| O-12 | Dependency inventory with purpose/essential/external/removable/replaceable/risk | M11 | DONE-V | Delivered | `AUDIT.md` §5 | — | `AUDIT.md` |
| O-13 | YouTube service reality: official API vs InnerTube | M11 | DONE-V | Delivered | `YOUTUBE-SERVICE-REALITY.md` | — | That document |
| O-14 | Do not publish a release per module; one branch, one release candidate | M17 | NOT-DONE | Eight releases published in two days. **This process requirement is now binding** | — | — | — |
| O-15 | Maintain a visible checklist of completed and outstanding requirements | M17 | DONE-V | This document | `docs/REQUIREMENTS.md` | — | This document |
| O-16 | Do not fabricate build or test results | M1 | DONE-V | No fabricated result has been reported | — | — | Whole history |
| O-17 | Visual verification: capture, compare, correct, repeat, per screen | M8, M16 | **BLOCKED** | **Zero screens captured.** The single biggest gap in the project | — | — | `LIMITATIONS.md` L-03 |
| O-18 | Do not fabricate licensed channels, DVR, recordings, memberships, multiview, broadcast schedules | M16 | DONE-V | None fabricated. The supplied design mockups contain all six; they were not implemented | — | — | This document |

---

## P. Superseded requirements (retained, not deleted)

| ID | Requirement | Src | Status |
|---|---|---|---|
| P-01 | Stop all UI redesign; revert Home, sidebar, cards, player, typography to upstream SmartTube 32.85 | M6 | SUPERSEDED by M7 |
| P-02 | Keep DDTube branding only, do not rebuild the interface | M6 | SUPERSEDED by M7 |
| P-03 | Manrope as the interface typeface | M9, M16 | SUPERSEDED. Resolved 28 Nov in favour of Roboto; Manrope removed from the project. Was: superseded by M16's "complete YouTube fonts" → Roboto in 2.4.2. **Conflict, see A-04** |
| P-04 | White star as the brand glyph | M7, M8 | SUPERSEDED by M16 |
| P-05 | Stop at a plan and wait for approval before code changes | M2, M3 | SUPERSEDED by M9 |

M6's *preservation* clauses — account integration, extraction, feed, search,
playback, ad blocking, SponsorBlock, playlists/subscriptions/history, ExoPlayer,
SABR, network stack — were never withdrawn and are tracked under O-11 and the
engine rows throughout.

---

## Q. Summary

| Status | Count |
|---|---|
| DONE-V (verified) | 13 |
| DONE-U (code present, never rendered) | 48 |
| PARTIAL | 21 |
| NOT-DONE | 29 |
| BLOCKED | 10 |
| SUPERSEDED | 5 |
| N/A | 2 |

Every DONE-V is a build, signing, release or process fact that can be verified from
a file or an HTTP request. **No user-interface requirement is verified**, because
no DDTube build has been observed rendering from this machine.

The work with the most requirements still outstanding, in order: **Shorts** (11 of
12 open), **design-system components** (A-08 underpins everything else),
**loading/error states** (all open), **performance measurement** (all blocked on
device access), and **visual acceptance** (O-17, blocked on the same).
