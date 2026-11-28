# DDTube — implementation roadmap

Deliverable 4 of 5. Built from [REQUIREMENTS.md](REQUIREMENTS.md); every work item
names the requirement IDs it closes.

---

## Working rules for this phase

Taken from M17 and binding from here:

1. **One branch, one release candidate.** All work on `ddtube`. No release per
   module. The next published build is a release candidate, not another patch.
2. **No "fix three bugs and publish" cycles.** Modules are completed, not sampled.
3. **A screen is complete only when it renders correctly on the television, its
   spacing has been checked, its focus states work, every remote interaction works,
   and it reads as part of one application.** Code existing is not completion; a
   green build is not completion; a unit test is not visual acceptance.
4. **Every module ends with captured evidence**, or it ends marked BLOCKED with the
   reason. Nothing is marked done on the strength of a build.

### The hard dependency

Rules 3 and 4 need rendered output. Today there is none, and that blocks final
acceptance of every UI module. Stage 0 exists to break that, and until it does the
roadmap runs in **implement-blind, verify-later** mode: work proceeds, but modules
park at *implemented, unverified* and only close after Stage 0 lands.

---

## Stage 0 — make verification possible (blocks final acceptance of A–N)

| # | Task | Owner | Closes |
|---|---|---|---|
| 0.1 | Accept the Android TV SDK licence once: `& "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\bin\sdkmanager.bat" --licenses` | **you** | unblocks 0.2 |
| 0.2 | Install `system-images;android-30;android-tv;x86`, create a 1920×1080 AVD | me | O-17 |
| 0.3 | Screenshot harness: boot, navigate, capture each screen at 1080p | me | O-17 |
| 0.4 | ADB over network to the TCL (`adb connect <ip>:5555`) for logcat and real capture | you + me | F-02, N-01 |

0.1 is a legal agreement between you and Google; I will not accept it for you. 0.4
needs developer options and network ADB enabled on the TV.

**Without 0.1 or 0.4, everything below still gets built — but nothing below gets
verified, and I will keep saying so.**

---

## Stage 1 — design system (A-01…A-10)

The prerequisite for every other stage; A-08's absence is why each screen has
drifted into its own look.

| # | Task | Closes |
|---|---|---|
| 1.1 | **Settle the typeface conflict** (A-04). M8 said "do not leave Roboto unchanged"; M16 said "complete YouTube fonts"; M16 also said "consistent Manrope". 2.4.2 ships Roboto because that is what YouTube TV actually uses for UI. **One decision needed from you.** | A-04, P-03 |
| 1.2 | Spacing scale (4dp base) and icon scale (16/20/24/32/40dp); replace ad-hoc dimens | A-05 |
| 1.3 | State matrix: idle, focused, selected, pressed, disabled — one drawable set, applied everywhere | A-06 |
| 1.4 | Motion spec: durations, easing, what animates and what must not | A-07 |
| 1.5 | **Component library** — `DDTubeCard`, `DDTubeShelf`, `DDTubeNavRow`, `DDTubeButton`, `DDTubeDialog`, `DDTubeField`, `DDTubeControl` | A-08, A-09 |
| 1.6 | Catalogue screen (debug-only) rendering every component in every state, so the whole system can be screenshotted at once | O-17 |

1.6 is the highest-leverage item in the roadmap: it makes the entire design system
verifiable in a single capture instead of screen by screen.

---

## Stage 2 — navigation and sidebar (B-01…B-10)

| # | Task | Closes |
|---|---|---|
| 2.1 | Delete the `NAV_RAIL_ENABLED` mechanism; one owner of rail state | B-01 |
| 2.2 | `DDTubeNavRowPresenter` + new row layout, collapsed and expanded, root geometry fixed | B-01, B-05 |
| 2.3 | Content offset derived from the **real** headers width, not a theme constant: collapsed ≈8%, expanded ≈27%, content shifts rather than being overlaid | B-02, B-03, C-07 |
| 2.4 | Selected pill on the new presenter | B-04 |
| 2.5 | Divider, reinstated on a layout that does not change root geometry | B-06 |
| 2.6 | Rail expand/collapse transition | B-01 |
| 2.7 | Sidebar defaults applied to **existing** installs (B-08 is first-run only today) | B-08 |
| 2.8 | Profile/account entry in the rail | B-10, I-01 |

---

## Stage 3 — Home and cards (C-01…C-13)

| # | Task | Closes |
|---|---|---|
| 3.1 | Port shelves and cards onto `DDTubeShelf`/`DDTubeCard` | A-08, C-02 |
| 3.2 | Channel avatar on the card | C-04 |
| 3.3 | Shelf heading typography and spacing, measured from the reference frames | C-02 |
| 3.4 | Loading skeletons and designed empty states | C-10, M-01, M-02 |
| 3.5 | Re-measure card dimensions **from a rendered screenshot**, not arithmetic | C-03, C-13 |
| 3.6 | Decide the hero band: YouTube TV has none, the mockups do. Recommend **not** building it | C-09 |

---

## Stage 4 — Search and results (D-01…D-10)

| # | Task | Closes |
|---|---|---|
| 4.1 | Replace `lb_search_bar.xml` so the search screen's field matches the top-bar field | D-01, A-09 |
| 4.2 | Restyle the D-pad keyboard, suggestions and history to the design system | D-04, D-05, D-06 |
| 4.3 | Results on `DDTubeShelf`/`DDTubeCard` | D-07 |
| 4.4 | Focus priority: measure the D-pad path from first card to search field | D-03 |
| 4.5 | Loading and empty states | D-10 |

---

## Stage 5 — Player (E-01…E-17)

| # | Task | Closes |
|---|---|---|
| 5.1 | Channel avatar into the left dock | E-04 |
| 5.2 | Right group as one translucent pill; captions and settings split out | E-07, E-08 |
| 5.3 | Controls onto `DDTubeControl` | A-08 |
| 5.4 | **Verify the transport layout actually inflates during playback** — screenshot, not resource-table proof | E-15 |
| 5.5 | D-pad walk across all three docks; this is the known risk of the three-dock row | L-09 |
| 5.6 | Decide `PLAYER_LEFT_CONTROLS_ENABLED` on the evidence from 5.5 | E-04 |
| 5.7 | Back-priority and overlay dismissal verified on device | L-05, E-15 |

---

## Stage 6 — Shorts (F-01…F-12) — largest single module

**Diagnosis before construction. 2.4.2 reverted the Shorts path to upstream to
isolate variables; that is not a diagnosis and will not be presented as one.**

| # | Task | Closes |
|---|---|---|
| 6.1 | Reproduce the hang on 2.4.2 and capture `adb logcat -v time` through it | F-02 |
| 6.2 | Answer each of M16's seven questions from the log: feed request result, source validity, player prepare, ready state, surface attach, next-item load, swallowed errors | F-03 |
| 6.3 | Fix the actual cause. If it is inside MediaServiceCore, see `LIMITATIONS.md` L-04 for the two routes | F-02 |
| 6.4 | `DDTubeShortsFragment`: vertical surface, correct aspect, its own key handling | F-01, F-05, F-10 |
| 6.5 | Right-side action rail: like, dislike, comments, share | F-07 |
| 6.6 | Creator and video information panel | F-08 |
| 6.7 | Background/edge treatment | F-09 |
| 6.8 | Preload sized to Shorts durations, informed by 6.2 | F-06 |
| 6.9 | Loading, retry and error states | F-11 |

---

## Stage 7 — Library, Settings, dialogs, profile (G, H, I, J, K)

| # | Task | Closes |
|---|---|---|
| 7.1 | Library destination grouping history, playlists, saved | G-03, G-04 |
| 7.2 | Content details surface | H-01 |
| 7.3 | Profile/account screen | I-01 |
| 7.4 | Settings internals: rows, switches, dialog bodies | J-02 |
| 7.5 | Replace `AppDialogFragment` and the 5 preference dialogs with `DDTubeDialog` | K-01 |
| 7.6 | Error and recovery states | M-03 |

---

## Stage 8 — Remote interaction (L-01…L-10)

| # | Task | Closes |
|---|---|---|
| 8.1 | Full D-pad walk of every screen and transition, recorded | L-07, L-09, D-08, J-03, B-09 |
| 8.2 | Integration-test `PlayerInputCoordinator` on device, then decide its flag | L-06 |
| 8.3 | Focus restoration across every screen transition | L-07 |
| 8.4 | Long-press audit | L-08 |

---

## Stage 9 — Performance (N-01…N-09)

| # | Task | Closes |
|---|---|---|
| 9.1 | Run the harness on the TCL. Record build, commit, network, account state | N-01 |
| 9.2 | In-app instrumentation for the eight timings M7 lists | N-05 |
| 9.3 | Exportable diagnostic report | N-04 |
| 9.4 | Only now consider buffer/network tuning, one variable at a time | N-06 |
| 9.5 | 4-hour playback for memory and stability | N-09 |

---

## Stage 10 — visual acceptance and release candidate

| # | Task | Closes |
|---|---|---|
| 10.1 | Capture every screen; compare against the reference frames; correct; recapture | O-17 |
| 10.2 | Complete the Evidence column in REQUIREMENTS.md for every row | O-15 |
| 10.3 | Single release candidate | O-14 |
| 10.4 | Clear the C3/A2 dead weight | — |

---

## Sequencing

```
Stage 0  ──────────────────────────────────────────────►  (blocks acceptance, not work)
Stage 1 (design system)
   ├──► Stage 2 (nav)      ──┐
   ├──► Stage 3 (home)      ─┤
   ├──► Stage 4 (search)    ─┼──► Stage 8 (remote) ──► Stage 10 (acceptance + RC)
   ├──► Stage 5 (player)    ─┤
   ├──► Stage 7 (lib/set)   ─┘
   └──► Stage 6 (Shorts) ─── 6.1–6.3 can start immediately, in parallel, once 0.4 exists
Stage 9 (performance) ───────► after Stage 0.4, independent of the UI stages
```

Stage 1 gates 2–7: porting screens onto components that do not exist yet would mean
building each screen twice. Stage 6's diagnosis is the exception and should start the
moment ADB reaches the television.

## What I need from you, in priority order

1. **The SDK licence command** (0.1) — one command, unblocks all screenshot evidence.
2. **ADB access to the TCL** (0.4) — unblocks the Shorts diagnosis and every
   performance number.
3. **The typeface decision** (1.1) — Roboto or Manrope. One word.
4. **The "COMPLETE YOUTUBE TV EXPERIENCE REPLICATION" document**, if it exists
   anywhere — it is not in this project, and if it has requirements beyond the 17
   messages, they are not yet in the matrix.
