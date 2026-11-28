# DDTube vs YouTube — recording gap analysis

Source: two 60-second phone recordings of the same TCL TV, supplied 28 Nov 2026.
Frames extracted at 1 every 4 s with ffmpeg, rotated upright (the phone was held
portrait against a landscape panel), and compared at equivalent screens.

Frames are in `reference-screenshots/`.

---

## 0. The recordings are labelled the wrong way round

This matters, because building toward the wrong one would make DDTube worse.

| File | Labelled as | **Actually is** | Evidence |
|---|---|---|---|
| `…9.11.30 AM.mp4` | official YouTube | **DDTube** | DDTube red **star** mark top-right; SmartTube clock "1:41 am Sat Nov 28"; sidebar reads Home / Shorts / Kids / Sports / LIVE / Gaming; player shows a "Remaining: 0:16" label and a "2K/30/VP9" codec readout — all SmartTube-only UI |
| `…9.16.01 AM.mp4` | DDTube | **official YouTube** | **YouTube** wordmark top-right; "DD" Google account avatar; shelves "Comedy clubs and more" / "Listen again"; YouTube's vertical Shorts player |

DDTube is built on SmartTube and cannot render Google's YouTube interface, so the
app showing the YouTube wordmark is necessarily the official app.

**Consequence for the brief:** the "distracting purple/green dominant-colour
backgrounds" appear in the **9.16.01** recording — that is **YouTube's own** Shorts
styling, not DDTube's. DDTube's player already uses a flat dark background, which is
what the brief asks for. No change was made there, because making it match YouTube
would mean *adding* dominant-colour backgrounds, and removing something DDTube does
not have is not possible.

The target for parity is therefore **9.16.01**.

---

## 1. Measured differences — home screen

Measurements taken from the YouTube frame at 1280px wide. The TV panel spans
x≈185→1256, so panel width ≈ **1071px in-frame**. Scale to a real 1920px panel:
**×1.793**. At 320 dpi (960 dp across), 1 dp ≈ 2 px.

| Element | YouTube (measured) | DDTube (before) | Verdict |
|---|---|---|---|
| Content left edge | x≈283 → **8.9%** of panel | ~8% | ✅ already correct |
| Icon rail centre | x≈235 → **4.6%** | ~4% | ✅ already correct |
| **Card width** | 408px in-frame → 732px real → **≈366 dp** | **200 dp** | ❌ **~1.8× too small** |
| **Card height** | 227px in-frame → 407px real → **≈203 dp** | **110 dp** | ❌ too small |
| Card aspect | 408/227 = **1.80** (16:9) | 1.82 | ✅ correct |
| Cards per shelf | ≈2.4 visible | ≈4.5 | ❌ consequence of the above |
| Card gap | 18px → ≈16 dp | 15 dp | ✅ |
| Sidebar labels | hidden when unfocused | **always visible** | ❌ rail never looked collapsed |
| Selected nav pill | near-white pill, dark glyph | not visible | ❌ |
| Clock | **none** | "1:41 am Sat Nov 28" shown | ❌ |
| Search affordance | wide rounded **field**, ~33% of panel | red circular **orb** | ❌ not fixed, see §4 |

## 2. Measured differences — player

| Element | YouTube | DDTube (before) | Verdict |
|---|---|---|---|
| Timeline times | elapsed far left, duration far right | same | ✅ fixed in 2.1.0 |
| "Remaining: 0:16" label | absent | shown bottom-left | ❌ |
| Codec/quality readout | absent | "2K/30/VP9" shown | ❌ |
| Play control | **large solid white circle**, clearly bigger than neighbours | small flat icon, same size as all others | ❌ not fixed, see §4 |
| Control grouping | 3 groups: avatar+pills / centre transport / grouped action pills | one flat row of ~12 equal icons | ⚠️ partially fixed |
| Title + metadata | top of screen | mid-screen, over the video | ❌ not fixed, see §4 |
| Player background | dominant colour for Shorts | flat dark | ⚠️ DDTube is already dark |

---

## 3. Fixed in 2.2.0

1. **Card dimensions 200×110 dp → 356×200 dp.** The single largest visual gap.
   Derived from the measurement above, giving ≈2.4 cards per shelf instead of ≈4.5.
2. **Sidebar labels now actually collapse.** They were binding at their inflated
   alpha of 1 before any focus event fired, so the rail never looked collapsed. Rail
   state is now published to the header presenter and applied at bind time as well as
   on focus change.
3. **Selected-item pill threshold lowered** from 0.99 to 0.5; the select level does
   not reliably reach exactly 1.0, so the pill never drew.
4. **Clock off by default** — both the home-screen clock (`GeneralData`) and the
   player clock (`PlayerData`). YouTube shows neither.
5. **"Remaining" label off by default.**
6. **Codec/quality readout off by default.**

All four defaults remain user-toggleable in Settings; only the default changed.

## 4. Known gaps still open

- **Search field.** YouTube uses a wide rounded search field in the top bar; DDTube
  uses Leanback's circular `SearchOrbView`. Replacing it means overriding the browse
  title view, which is a larger change than the rest of this pass.
- **Large white circular play button.** All primary transport buttons share one
  `ControlBar` presenter, so singling out play/pause needs a custom presenter rather
  than a style override.
- **Player title position.** DDTube places title and metadata directly above the
  transport row, which overlays the video; YouTube places them at the top of the
  screen. Moving them means restructuring `PlaybackFragment`'s overlay, not just the
  transport row layout.

## 5. Verification status

Measured against the recordings; **not** verified on a screen. No TV and no emulator
were available — the Android TV system image still requires an SDK licence that must
be accepted interactively. The numbers above are measurements of your recordings, and
the changes follow from them, but nobody has watched 2.2.0 render.
