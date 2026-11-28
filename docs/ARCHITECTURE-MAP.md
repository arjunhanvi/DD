# DDTube — current architecture map

Deliverable 2 of 5. Verified against the working tree at commit `715f2f3fa`
(DDTube 2.4.2), not from memory.

---

## 1. Module graph

Gradle modules in `settings.gradle`, plus the two submodules and the vendored forks:

```
smarttubetv ................. the Android TV application (ours to rebuild)
 ├── common .................. presenters, player controllers, prefs (ours, shared)
 ├── leanbackassistant ....... Google TV home-screen channels
 ├── chatkit ................. live-chat view (vendored, 3rd party)
 ├── doubletapplayerview ..... double-tap seek overlay (vendored)
 ├── filepicker-lib .......... settings backup file picker (vendored)
 ├── slidableactivity ........ swipe-to-dismiss (vendored)
 ├── leanback-1.0.0 .......... VENDORED FORK of AndroidX Leanback
 ├── fragment-1.1.0 .......... VENDORED FORK of AndroidX Fragment
 ├── exoplayer-amzn-2.10.6 ... VENDORED FORK of ExoPlayer (Amazon, + SABR)
 ├── MediaServiceCore ........ GIT SUBMODULE — YouTube extraction
 │    ├── youtubeapi ......... InnerTube, auth, PO tokens, SABR, Data API
 │    └── mediaserviceinterfaces
 └── SharedModules ........... GIT SUBMODULE — HTTP, prefs, updater, J2V8
      ├── sharedutils ........ OkHttp/Cronet stack, SharedPreferences base
      ├── appupdatechecker2 .. in-app updater
      └── j2v8 ............... embedded V8 (32 MB/ABI, PO tokens + n-sig)
```

**`git diff master..HEAD` touches 115 files, and exactly zero of them are in
MediaServiceCore, SharedModules, the ExoPlayer fork, the Leanback fork or the
Fragment fork.** The engine is byte-identical to upstream SmartTube 32.85. Every
DDTube change lives in `smarttubetv/`, `common/`, `docs/` and `tools/`.

### What that means for the rebuild

The two submodules **cannot be modified from this repository**. A fix that must
happen inside MediaServiceCore or SharedModules requires either vendoring that
module or patching upstream. This is the hard boundary around the rebuild and it is
why some items in `LIMITATIONS.md` cannot simply be "implemented".

---

## 2. Presentation layer — what renders each screen

### Navigation shell

| Concern | Class | Module |
|---|---|---|
| Activity host | `BrowseActivity` | smarttubetv |
| Browse fragment | `BrowseFragment extends CustomBrowseSupportFragment` | smarttubetv |
| Sidebar rows | `ExtendedHeadersSupportFragment` + `IconHeaderItemPresenter` | smarttubetv |
| Sidebar row layout | `layout/icon_header_item.xml` | smarttubetv |
| Sidebar container | `layout/lb_headers_fragment.xml` (app override) | smarttubetv |
| Title bar | `NavigateTitleView extends TitleView`, `layout/lb_title_view.xml` | smarttubetv |
| Search affordance | `DDTubeSearchFieldView extends SearchOrbView` (in `androidx.leanback.widget`) | smarttubetv |
| Section model | `BrowseSection`, `SidebarService`, `BrowsePresenter` | common |
| Section → fragment | `BrowseSectionFragmentFactory` | smarttubetv |

### Content screens

| Screen | Fragment | Presenter | Card layout |
|---|---|---|---|
| Home / shelves | `VideoRowsFragment` | `VideoCardPresenter` → `ComplexImageCardView` | `lb_image_card_view.xml` |
| Grid sections | `VideoGridFragment` | `VideoCardPresenter` | same |
| Shorts | `ShortsGridFragment` (8 lines) | `ShortsCardPresenter` | same |
| Channel | `ChannelFragment`, `ChannelUploadsFragment` | `ChannelCardPresenter` | `channel_card.xml` |
| Settings grid | `SettingsGridFragment` | `SettingsCardPresenter` | `settings_card.xml` |
| Search | `SearchTagsFragment`, `SearchSupportFragment` | `VideoCardPresenter` | same |
| Sign-in | `SignInFragment` (GuidedStep) | — | — |
| Dialogs | `AppDialogFragment` + 5 preference dialog fragments | — | `leanback_*` layouts |

### Player

```
PlaybackActivity
 └── PlaybackFragment extends SeekModePlaybackFragment extends SurfacePlaybackFragment
      ├── layout/lb_playback_fragment.xml      (app override)
      │    ├── AspectRatioFrameLayout + surface
      │    ├── SubtitleView
      │    ├── ddtube_player_title_group       (DDTube: title at top)
      │    └── playback_controls_dock
      ├── VideoPlayerGlue extends MaxControlsVideoPlayerGlue
      │    └── onCreatePrimary/SecondaryActions  + DDTube createLeftActionsAdapter()
      └── PlaybackTransportRowPresenter (SmartTube mod, in tv/ui/mod/leanback/)
           └── layout/lb_playback_transport_controls_row.xml  (app override)
                ├── ddtube_left_controls_dock   (DDTube: third action group)
                ├── controls_dock               (centre transport)
                ├── secondary_controls_dock     (right actions)
                ├── current_time / ddtube_chapter_title / playback_progress / total_time
                └── thumbs_row (seek preview)
```

Control buttons are built by `ControlButtonPresenterSelector` (SmartTube's copy in
`tv/ui/mod/leanback/playerglue/tooltips/`) from `layout/lb_control_button_primary.xml`
and `_secondary.xml`, both app overrides.

### How the DDTube UI work was done so far

Three mechanisms, all of which are *overrides*, not a design system:

1. **Resource shadowing.** An app-module resource with the same name as a library
   resource wins at merge time. This is how `lb_image_card_view.xml`,
   `lb_playback_transport_controls_row.xml`, `lb_control_button_primary.xml`,
   `lb_title_view.xml` and `icon_header_item.xml` were replaced without touching the
   Leanback fork.
2. **Package-private subclassing.** `DDTubeSearchFieldView` lives in
   `androidx.leanback.widget` so it can override `getLayoutResourceId()` and
   `animateOnFocus()`, which are package-private.
3. **SmartTube's existing mod layer.** `tv/ui/mod/leanback/` (32 files) already
   subclasses Leanback widgets and reaches into them by reflection
   (`Helpers.setField`). The player work extends this.

**None of this is a component system.** There is no `DDTubeCard`, no `DDTubeShelf`,
no `DDTubeDialog`. That absence is requirement A-08 and it is the root cause of the
"different visual language per screen" complaint: every screen is styled by patching
whatever Leanback happens to inflate there.

---

## 3. Data and service layer (not ours, do not rebuild)

| Concern | Where |
|---|---|
| InnerTube calls, feeds, search, metadata | `MediaServiceCore/youtubeapi` |
| Authentication (InnerTube TV device flow + OAuth 2.0) | `youtubeapi/auth/V1,V2`, `googleapi/oauth2` |
| PO token / BotGuard, n-sig solving | `youtubeapi/app/potokennp2` + J2V8 |
| SABR / UMP streaming | `youtubeapi` + `sabr/*.proto` |
| HTTP stack (OkHttp 3.12 + Cronet 105) | `SharedModules/sharedutils/okhttp` |
| Preferences persistence | `SharedPreferencesBase`, `GlobalPreferences` |
| Playback | `exoplayer-amzn-2.10.6` + `ExoMediaSourceFactory` (common) |
| Player orchestration | `common/.../playback/controllers/*` (14 controllers) |
| SponsorBlock / ContentBlock | `common/.../playback/controllers/ContentBlockController` + engine |

`common/.../playback/controllers/` **is** ours and is where DDTube's two behavioural
changes live (`VideoLoaderController` preload, `PlayerUIController` input fallback).

---

## 4. Application state

| State | Mechanism | Scope |
|---|---|---|
| UI preferences | `MainUIData` (positional serialisation into one string) | app |
| Player preferences | `PlayerData`, `PlayerTweaksData` | app |
| General | `GeneralData` | app |
| Sidebar sections and order | `SidebarService` | app |
| Watch positions, pinned rows | `VideoStateService` | app |
| Auth tokens | `GlobalPreferences` (plain `SharedPreferences`) | app |
| Build-time feature flags | `DDTubeFlags` (4 constants) | compile |

`MainUIData`/`PlayerData` use **positional** serialisation — a new preference must
append at the next free index or every later value shifts. This is a real constraint
on adding settings and is why DDTube behaviour changes went into `DDTubeFlags`
instead.

---

## 5. Build, signing and release

| | |
|---|---|
| Gradle / AGP / JDK | 7.5 / 7.4.2 / **17** (21 and 26 rejected) |
| Flavours | `ststable` (ships), `stbeta`, `stfdroid` |
| ABIs | arm64-v8a, armeabi-v7a (+ x86 artefact) |
| Signing | one RSA-4096 identity, `e1937158…`, v1+v2+v3 |
| Release URL | `…/releases/latest/download/DDTube-universal.apk` |
| Required env | `JAVA_HOME`, `ANDROID_HOME`, `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=…` |

The last one is not optional: Gradle 7.5 on this JDK cannot open its worker loopback
socket in the default temp directory.

---

## 6. Where the current UI actually stands

| Area | Honest state |
|---|---|
| Sidebar | Leanback stock. DDTube rail built, then disabled after the TV report. |
| Home shelves | Leanback `ListRow`, DDTube card sizing and focus treatment. |
| Cards | DDTube focus border, duration badge, progress, corrected dimensions. |
| Top bar | DDTube search field + mic; account orb upstream. |
| Player | DDTube title block, timeline, three control docks, focus labels. **Never rendered.** |
| Shorts | Upstream grid + upstream player. No dedicated experience. |
| Search | Upstream, with the DDTube field as the entry point. |
| Library | Upstream. |
| Settings | DDTube colours on the window and guidance; internals upstream. |
| Dialogs | Upstream. |
| Profile | None. |
| Loading / error | Upstream. |
