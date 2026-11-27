# DDTube visual specification

Derived from the reference photographs in [`/reference-screenshots`](../reference-screenshots).
These images are the design specification. Where this document and the images disagree,
the images win.

The references are photographs of a television taken at an angle. **Layout proportions
and structure are reliable; colour values are not** — camera white balance, screen
reflection and room lighting shift them. Structure is measured from the images; colours
are stated as intent and must be checked on the panel.

## Reference inventory

| File | Shows | Status |
|---|---|---|
| `ref2-sidebar-collapsed.webp` | Collapsed icon rail, top bar, Recommended shelf, focused card | present |
| `ref3-sidebar-expanded.webp` | Expanded sidebar with labels, selected Home item | present |
| `ref4-player.jpg` | Player overlay: title, metadata, timeline, controls, Up Next | present |
| *Reference 1 — compact dark home, top search/profile area, horizontal shelves* | — | **MISSING** |

---

## 1. Top bar

Left to right, vertically centred in a band roughly 9% of screen height:

1. **Account avatar** — circular, solid fill, two-letter initials in white, bold.
   Diameter ≈ 2.9% of screen height's parent band; sits at the far left, aligned to the
   rail's icon column.
2. **Microphone button** — circular, dark grey fill (lighter than page background),
   white outline mic glyph, same diameter as the avatar.
3. **Search field** — large pill, fully rounded (radius = half its height), dark grey
   fill distinctly lighter than the page background, placeholder text "Search" in
   near-white at medium-bold weight, generous left padding.
   Spans roughly 45% of the content width.
4. **Brand wordmark** — far right of the top bar. In DDTube this is the DDTube star mark
   plus wordmark, replacing the YouTube lockup in the reference.

## 2. Sidebar

### Collapsed (`ref2`)

- Icon-only column, no separate panel background — it sits on the page background.
- Icons are **outline style**, uniform stroke weight, uniform optical size, centred in
  the column.
- Order: Search, Home, Shorts, Subscriptions, Library, then a gap, then Music, Podcasts,
  News, Live, and **Settings pinned at the bottom** of the column.
- No labels, no highlight pill visible when unfocused.

### Expanded (`ref3`)

- Account avatar + account name appear at the top, name in bold white.
- Same icon column, now with **text labels** to the right of each icon, bold, near-white.
- The **selected item** (Home) is drawn as a **light, near-white rounded pill** spanning
  the sidebar width, with the icon and label rendered **dark** on it. This is an
  inversion, not a tint — it is the single strongest focus signal in the UI.
- A **horizontal divider** separates the primary group (Search → Library) from the
  secondary group (Music, Podcasts, News, Live, Gaming, Sport).
- Row rhythm is even; label baseline aligns with icon centre.

### Measured behaviour — content reflows

Comparing the two references against their own screen widths:

| State | "Recommended" heading starts at |
|---|---|
| Collapsed (`ref2`) | ≈ 8% from the screen's left edge |
| Expanded (`ref3`) | ≈ 27% from the screen's left edge |

**The content shifts right when the sidebar expands; it is not an overlay.** This
contradicts the overlay approach previously implemented in DDTube and must be corrected:
the reference reflows the rows rather than drawing labels on top of them.

## 3. Home content

- Section heading ("Recommended", "Listen again") — bold, near-white, noticeably smaller
  than a video title. Some headings carry a small leading icon.
- **Cards are thumbnail-first.** Thumbnail on top with **rounded corners**, text beneath.
- **Duration badge** sits bottom-right *inside* the thumbnail, dark translucent pill,
  white text.
- Below the thumbnail, in order: **video title** (bold, near-white, up to 2 lines), then
  **metadata** (channel name / views / age) in grey at a lighter weight, with `·`
  separators.
- **Focus treatment is a white border drawn around the thumbnail**, roughly 3px, with the
  thumbnail's rounded corners preserved. It is *not* a scale-up and *not* a background
  fill. Unfocused cards have no border at all.
- Shelves scroll horizontally; the next card is partially visible at the right edge,
  which signals scrollability.

> **DDTube must not render sponsored/ad placements.** The reference happens to show a
> "Sponsored · Google Gemini" card and a "Press and hold for ad options" line. Those are
> exactly what DDTube exists to remove and must never appear.

## 4. Player (`ref4`)

Layout top to bottom:

**Top block** — over the video, left aligned:
- Video title, bold, near-white, wrapping to 2 lines.
- Metadata line beneath, smaller and lighter: `Channel · N views · age`.

**Middle** — full-screen video. Subtitles centred low, white text on a dark translucent
band. No other clutter.

**Timeline** — near the bottom, **full width** edge to edge:
- Thin track, filled portion in the accent colour, a small round scrubber knob at the
  playhead.
- **Current time at the far left, total duration at the far right**, both small, on the
  same line as the track.

**Control row** — three distinct groups on one baseline:

| Group | Contents |
|---|---|
| **Left** | Circular channel avatar · `Description` pill · `Subscribe` pill |
| **Centre** | Previous · **large filled white circular play/pause** · Next |
| **Right** | A rounded pill grouping like, dislike, comments, star, save — then a second pill holding `CC` and settings gear |

Details that matter:
- `Description` and `Subscribe` are **rounded pills with a translucent light fill** and
  bold white labels — not bare icons.
- The **centre play/pause is a solid white filled circle** with a dark glyph, clearly
  larger than every neighbouring control. It is the visual anchor of the row.
- Previous/Next are plain outline glyphs, no fill, smaller than the play button.
- The right-hand icons are grouped inside a shared translucent rounded container, with
  CC and settings visually separated into their own container.
- **Up Next / recommendations sit below the control row** as a partially visible
  horizontal shelf of thumbnails.

## 5. Typography

The reference type is **YouTube Sans** — bold, geometric-humanist, tight spacing.

**Licensing: YouTube Sans is proprietary to Google and is not licensed for third-party
redistribution. It cannot be shipped in DDTube.** A substitute must be chosen on visual
match.

Roboto (currently used) is more neutral and narrower than the reference and is not the
closest available match. Candidates to compare against the references, all
open-licensed (SIL OFL):

| Face | Character | Notes |
|---|---|---|
| **Inter** | neutral, large x-height | very legible on screen, slightly less geometric |
| **Manrope** | geometric, semi-rounded | closest overall feel to the reference |
| **Figtree** | geometric, friendly | close, slightly softer |

Scale to define once a face is chosen (values are starting points for a 1080p TV):

| Role | Weight | Size |
|---|---|---|
| Player title | Bold | 40sp |
| Section heading | Bold | 26sp |
| Video card title | Bold | 24sp |
| Sidebar label | Bold | 24sp |
| Channel name | Medium | 20sp |
| Metadata | Regular | 20sp |
| Button label | Bold | 20sp |

One face across every screen. No mixing.

## 6. Palette (intent — verify on the panel)

| Token | Value | Use |
|---|---|---|
| Background | `#0F0F0F` | page, rail, shelves |
| Surface | `#272727` | search field, mic button, control pills |
| Text primary | `#FFFFFF` | titles, labels |
| Text secondary | `#AAAAAA` | metadata |
| Accent | `#FF0000` | timeline fill, brand |
| Focus border | `#FFFFFF` | card outline |
| Selected pill | `#F1F1F1` | expanded sidebar selected row, dark glyph on top |
