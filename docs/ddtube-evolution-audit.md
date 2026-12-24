# DDTube evolution: baseline audit (before any code change)

Baseline: branch `ddtube`, tag `v2.4.5` = `cefd64eec` (built from `b907d915d`), versionCode 12,
package `com.arjunhanvi.ddtube`, signing certificate SHA-256 `e1937158...f6c4e`, `keystore.properties` git-ignored.
Working tree clean. MediaServiceCore and SharedModules are upstream submodules and stay untouched.

"Root cause" comes from reading the code. "Test" is how each fix is proven; results are in the final report.

| Area | Current behaviour (2.4.5) | Expected | Root cause | Fix | Test |
|---|---|---|---|---|---|
| Audio | On a TV set to English, an English auto-dub is played instead of the original. The 2.4.5 note "automatic dubs are never picked" is wrong by default | Original track unless a language was chosen | `PlayerData` defaults the audio language to the device language, so `filterByLanguage` always sees "user picked" | Default to original, migrate once; pure `AudioTrackPolicy` | Unit |
| Shorts routing | A normal video without a duration in Search opens in the Shorts player | Stream decides | `isShorts` flag is never checked against the real picture size; `looksLikeShort` guesses | `ShortsPolicy`; classify from format info before playback, correct both ways | Unit, emulator |
| Shorts routing | A Short from History shows the long-form timeline first | Shorts player at once | `Video.toString` does not store `isShorts`; detection waits for the first frame | Store the flag; classify from format info | Unit, emulator |
| Search | Old Shorts rows pile up when the query changes | Results replaced | `clearSearch` detaches only `VideoGroupObjectAdapter` rows; the Shorts row is an `ArrayObjectAdapter` | Shorts row as a real `VideoGroup` | Emulator |
| Search | UP/DOWN has no feed for a Short opened from that row | Walks the row | The items were removed from their group | Same | Emulator |
| Search | BACK leaves at once | First BACK closes the keyboard | No keyboard state | BACK steps | Emulator |
| Sidebar | Always-on 72 dp icon column | Disappears in content | `ddtube_nav_rail_collapsed_width`, mask and Search rail | Width 0, mask removed, Search gets a temporary panel | Emulator |
| Sidebar | Gallery sits above the separator | ... Library, separator, Music, Live, Gallery, gap, Settings | Rail order | New order with one-time migration | Emulator |
| BACK | A video returns to its card with the sidebar closed | First BACK opens the sidebar on the current destination, place kept | Only Shorts set the return flag | Set it for every video opened from Browse | Emulator |
| Shorts UI | Horizontal buttons, permanent labels, text beside the video | Vertical action column beside the video, label on focus only | Panel layout; a leftover `|| true` disables the focus label | New layout positioned from the real picture rectangle | Emulator |
| Shorts UI | RIGHT then OK likes the Short | No accidental like or subscribe | Like gets first focus | First focus is Comments | Emulator |
| Player panels | Description panel covers the Short's right edge | Panel beside the picture | 360 dp pane | Pane width fits beside a 9:16 picture | Emulator |
| Seeking | Holding a key runs away: up to 60 s per key repeat, about 20 minutes per second | Controlled rate | `SeekStepper` multiplies the step per repeat | Rate based on elapsed hold time and video length | Unit, emulator |
| Seeking | Only one time is shown while seeking | Current and target | No label | "0:33 -> 0:58 (+0:25)" | Emulator |
| Playback errors | Failing streams are reloaded without limit | Bounded retries, then a clear error with retry | `ErrorFixerController` has no overall limit | `RetryBudget`, error state, OK retries, resumes when the network returns | Unit, emulator |
| Home | Service rows only; no Continue watching; repeats and watched items | Personal shelves from real signals | No local layer | `HomePersonalizer` plus local history, hide, refresh, reset | Unit, emulator |
| Subscriptions | Per-channel rows have no avatar; never tested signed in | Avatar and name | Row header is text only | Avatar in the row header; grouping made testable | Unit |
| Library, Subscriptions | Category resets to the first on return | Kept | Fragment is recreated | Remember the selected index | Emulator |
| Metadata | "SHORTS" in capitals; red "new" badge on channel cards | Quiet, one style | `toUpperCase`, `dark_red` | Title case, DDTube yellow | Emulator |
| Gallery | Empty shell | Real local photos and videos | No provider exists | MediaStore provider, viewer, permission state | Unit, emulator |
| Settings | Focus looks like SmartTube (half white label) | DDTube tile | `SettingsCardPresenter` | Restyle | Emulator |
| Remnants | "SmartTube" announced on the network and used as the backup folder name | DDTube | `DialServer`, backup helpers | Rename; old backups still readable | Emulator |
| Player input | 2.4.5's change to `PlayerInputCoordinator` has no effect | - | `INPUT_STATE_MACHINE_ENABLED` is false; OK-to-pause comes from the older handler | Documented, left off | - |

Known limits before starting: the emulator is signed out, so account data cannot be exercised there, and the TCL TV is not reachable from this machine.

# Results (build of 2026-12-25, commit `01999480c`, not published)

Checked on a signed-out Android TV emulator (1080p, API 34, x86). Unit tests: 103 of 103 passed.
`SuggestionsControllerTest` and `ScreensaverManagerTest` fail in their own setup, as before this work, and are not in that set.
Screenshots: `preview/evolution/`, all taken from this build. The Gallery pictures are test images.

Passed on the emulator, on this or a slightly earlier build of this work: sidebar order and BACK steps, Search (keyboard,
suggestions, Shorts row, return to results), Shorts (actions, comments, next), player controls, Settings and Subtitles
menus over the picture, seeking, resume point, outage and reconnect, Home shelves and "Hide from Home", Gallery
(permission, photos, videos, albums, folders), the updater page, and an upgrade from the published 2.4.5 with history kept.

Not tested: anything that needs a signed-in account (Subscriptions with channels, Liked, Watch later, Playlists), the TCL TV,
a removed or blocked video, SponsorBlock on this build, subtitles drawn on the picture, "Reset" in Home settings.

Open:
- The app froze ("not responding") four times on the emulator during this work; 2.4.3 and 2.4.4 did it there too.
  The two readable traces show normal card layout and key handling, not a lock or network wait. 24 measured cold starts did not repeat it.
  The cause is not proven; a slow, memory-starved PC is likely but unconfirmed. Check on the TV.
- One of three fast-seek runs stalled for 23 s before the player recovered by itself.
- BACK from the second Short opened from Search returns to the first Short's card.
- Without an account, YouTube sometimes sends no recommendations, so Home shows only local shelves.
