"""
DDTube brand asset generator.

Produces an original DDTube identity: a red squircle mark carrying a double
play-triangle motif (the "DD" double + video play), plus a Roboto Bold wordmark.
Deliberately NOT a copy of Google's logo: no single-triangle-in-rounded-rectangle,
no Google wordmark, no proprietary assets.

Palette (as specified for DDTube):
    accent / red    #FF0000
    charcoal bg     #0F0F0F
    surface         #212121
    text primary    #FFFFFF
    text secondary  #AAAAAA

Everything is drawn at 4x and downsampled for clean antialiased edges.
"""
import math
import os
import sys
from PIL import Image, ImageDraw, ImageFont

SS = 4  # supersample factor

RED = (255, 0, 0, 255)
RED_DIM = (178, 0, 0, 255)
CHARCOAL = (15, 15, 15, 255)
WHITE = (255, 255, 255, 255)
GREY = (170, 170, 170, 255)

OUT = sys.argv[1]
FONT_PATH = sys.argv[2]


def font(px):
    return ImageFont.truetype(FONT_PATH, px * SS)


def draw_mark(size, fill=RED, glyph=WHITE, bg=None, inset_ratio=0.06):
    """The DDTube mark: squircle + double play triangles."""
    s = size * SS
    img = Image.new("RGBA", (s, s), bg if bg else (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    inset = int(s * inset_ratio)
    radius = int((s - 2 * inset) * 0.26)
    d.rounded_rectangle([inset, inset, s - inset, s - inset], radius=radius, fill=fill)

    # Double play motif. Two right-pointing triangles, the trailing one smaller,
    # reading as "double play" / motion rather than a single YouTube triangle.
    # DDTube mark: a white five-pointed star in place of the conventional play
    # triangle. Distinct from Google's mark while keeping the familiar red
    # rounded-video silhouette.
    cx, cy = s / 2, s / 2
    outer_r = (s - 2 * inset) * 0.30
    inner_r = outer_r * 0.400  # classic 5-point star ratio, reads cleanly at distance

    points = []
    for i in range(10):
        r = outer_r if i % 2 == 0 else inner_r
        # start at -90deg so a point faces straight up
        theta = math.radians(-90 + i * 36)
        points.append((cx + r * math.cos(theta), cy + r * math.sin(theta)))

    # Optical centring: a 5-point star's visual centre sits slightly below its
    # geometric centre, so nudge it up a touch.
    points = [(px, py - outer_r * 0.04) for px, py in points]

    d.polygon(points, fill=glyph)

    return img.resize((size, size), Image.LANCZOS)


def wordmark(width, height, bg, dd_colour, tube_colour, mark_fill=RED,
             mark_glyph=WHITE, show_mark=True):
    """Horizontal lockup: mark + 'DDTube' wordmark, auto-fitted and centred.

    The lockup is measured first and shrunk until it fits the canvas with a
    margin, so the wordmark can never clip at any output size.
    """
    w, h = width * SS, height * SS
    img = Image.new("RGBA", (w, h), bg)
    d = ImageDraw.Draw(img)

    pad = int(w * 0.05)
    available = w - 2 * pad

    mark_px = int(height * 0.52)
    gap = int(w * 0.030)

    # Shrink the type until mark + gap + wordmark fits the available width.
    size_px = int(height * 0.40)
    while size_px > 6:
        f = font(size_px)
        dd_w = d.textlength("DD", font=f)
        tube_w = d.textlength("Tube", font=f)
        total = (mark_px * SS + gap if show_mark else 0) + dd_w + tube_w
        if total <= available:
            break
        size_px -= 1

    f = font(size_px)
    dd_w = d.textlength("DD", font=f)
    tube_w = d.textlength("Tube", font=f)
    total = (mark_px * SS + gap if show_mark else 0) + dd_w + tube_w

    # Centre the whole lockup horizontally.
    x = (w - total) / 2

    if show_mark:
        mark = draw_mark(mark_px, fill=mark_fill, glyph=mark_glyph)
        mark_ss = mark.resize((mark_px * SS, mark_px * SS), Image.LANCZOS)
        my = (h - mark_px * SS) // 2
        img.alpha_composite(mark_ss, (int(x), int(my)))
        x += mark_px * SS + gap

    # Optical centring: use the cap-height box so the type sits on one baseline.
    box = d.textbbox((0, 0), "DDTube", font=f)
    ty = (h - (box[3] - box[1])) // 2 - box[1]

    d.text((x, ty), "DD", font=f, fill=dd_colour)
    d.text((x + dd_w, ty), "Tube", font=f, fill=tube_colour)

    return img.resize((width, height), Image.LANCZOS)


def save(img, name):
    path = os.path.join(OUT, name)
    img.save(path, "PNG", optimize=True)
    print(f"  {name:28s} {img.size[0]}x{img.size[1]} {img.mode}")


os.makedirs(OUT, exist_ok=True)
print("DDTube brand assets ->", OUT)

# --- launcher icon: full-bleed red squircle mark, transparent corners -------
save(draw_mark(320, inset_ratio=0.04), "app_icon.png")

# --- alternate icon: charcoal tile carrying the red mark -------------------
alt = Image.new("RGBA", (320 * SS, 320 * SS), (0, 0, 0, 0))
ad = ImageDraw.Draw(alt)
ad.rounded_rectangle(
    [12 * SS, 12 * SS, 308 * SS, 308 * SS], radius=80 * SS, fill=CHARCOAL
)
inner = draw_mark(208, inset_ratio=0.0)
alt.alpha_composite(inner.resize((208 * SS, 208 * SS), Image.LANCZOS), (56 * SS, 56 * SS))
save(alt.resize((320, 320), Image.LANCZOS), "app_icon_alt.png")

# --- TV banner (Leanback launcher tile), opaque charcoal ------------------
save(wordmark(320, 180, CHARCOAL, RED, WHITE), "app_banner.png")

# --- in-app logos, transparent background ---------------------------------
save(wordmark(320, 180, (0, 0, 0, 0), RED, WHITE), "app_logo.png")
save(wordmark(320, 180, (0, 0, 0, 0), RED_DIM, WHITE,
              mark_fill=RED_DIM), "app_logo_semi_red.png")
save(wordmark(320, 180, (0, 0, 0, 0), GREY, WHITE,
              mark_fill=GREY, mark_glyph=CHARCOAL), "app_logo_semi_grey.png")
save(Image.new("RGBA", (320, 180), (0, 0, 0, 0)), "app_logo_none.png")

# --- adaptive icon layers (API 26+, Google TV launcher) -------------------
# Foreground must sit inside the inner 66% safe zone of a 432x432 canvas.
fg = Image.new("RGBA", (432 * SS, 432 * SS), (0, 0, 0, 0))
mark = draw_mark(248, inset_ratio=0.0)
fg.alpha_composite(mark.resize((248 * SS, 248 * SS), Image.LANCZOS), (92 * SS, 92 * SS))
save(fg.resize((432, 432), Image.LANCZOS), "ic_launcher_foreground.png")

bg = Image.new("RGBA", (432, 432), CHARCOAL)
save(bg, "ic_launcher_background.png")

# --- splash artwork -------------------------------------------------------
save(wordmark(960, 300, (0, 0, 0, 0), RED, WHITE), "ddtube_splash_logo.png")

# --------------------------------------------------------------------------
# Flavor source set. These OVERRIDE main/, so they must be regenerated too or
# the upstream SmartTube artwork keeps winning at build time.
# Dimensions are matched to the assets being replaced.
# --------------------------------------------------------------------------
if len(sys.argv) > 3:
    FLAVOR = sys.argv[3]
    OUT = FLAVOR
    os.makedirs(OUT, exist_ok=True)
    print("flavor assets ->", OUT)

    # Square logos sit in the browse title bar at ~50dp; the bare mark stays
    # legible there, while the wordmark is carried by the banner and title text.
    save(draw_mark(320, inset_ratio=0.04), "app_icon.png")
    save(wordmark(640, 360, CHARCOAL, RED, WHITE).convert("RGB"), "app_banner.png")
    save(draw_mark(180, inset_ratio=0.04), "app_logo.png")
    save(draw_mark(180, fill=RED_DIM, inset_ratio=0.04), "app_logo_semi_red.png")
    save(draw_mark(180, fill=GREY, glyph=CHARCOAL, inset_ratio=0.04),
         "app_logo_semi_grey.png")

    v30 = os.path.join(os.path.dirname(FLAVOR), "mipmap-nodpi-v30")
    if os.path.isdir(v30):
        OUT = v30
        print("flavor v30 assets ->", OUT)
        save(draw_mark(320, inset_ratio=0.04), "app_icon.png")

print("done")
