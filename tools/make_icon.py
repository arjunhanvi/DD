"""
DDTube launcher artwork.

Why this exists
---------------
The 2.4.1 icon was a red squircle with an inset glyph, drawn inside a square PNG
and nothing else. Google TV masks launcher icons into a circle, so the squircle's
own corners were clipped and its padding showed as a ring of dead space: a square
trying to fit inside a circle, exactly as reported.

Two things fix that:

  * the legacy icon is FULL BLEED. No inset, no rounded corners of its own. The
    launcher's mask - circle, squircle, rounded square, whatever the firmware
    uses - then cuts a clean shape out of solid colour instead of cutting the
    corners off a shape that already had its own.

  * an ADAPTIVE icon is supplied for API 26+, which is every Google TV. The
    background is a flat red layer and the foreground carries the glyph alone,
    so the launcher composes and masks them itself. The foreground keeps the
    glyph inside the inner 66% safe zone, because adaptive icons are cropped to
    roughly 72% and may be parallaxed within that.

The mark is DDTube's own: a double chevron, taken from the project's design
reference images. It is not YouTube's logo, which is Google's trademark and is
not ours to ship.

Run from the repository root:  python tools/make_icon.py
"""

import math
import os

from PIL import Image, ImageDraw, ImageFont

OUT_STSTABLE = os.path.join('smarttubetv', 'src', 'ststable', 'res')
SS = 4  # supersampling factor

RED = (255, 0, 0, 255)
RED_DEEP = (204, 0, 0, 255)
WHITE = (255, 255, 255, 255)
GREY = (170, 170, 170, 255)
NEAR_BLACK = (15, 15, 15, 255)


def _chevrons(d, cx, cy, size, fill):
    """
    Two solid right-pointing triangles, the DDTube mark.

    `size` is the full width the pair occupies. Proportions are fixed relative to
    it so the mark is identical at every output size.
    """
    h = size * 0.74           # triangle height
    w = size * 0.46           # width of one triangle
    gap = size * 0.08         # space between the two

    total = w * 2 + gap
    left = cx - total / 2.0
    top = cy - h / 2.0

    for i in range(2):
        x0 = left + i * (w + gap)
        d.polygon(
            [(x0, top), (x0, top + h), (x0 + w, cy)],
            fill=fill,
        )


def _rounded_rect(d, box, radius, fill):
    x0, y0, x1, y1 = box
    d.rounded_rectangle([x0, y0, x1, y1], radius=radius, fill=fill)


def legacy_icon(size):
    """Full-bleed square. The launcher's own mask shapes it."""
    img = Image.new('RGBA', (size * SS, size * SS), RED)
    d = ImageDraw.Draw(img)
    c = size * SS / 2.0
    # Inside the circular safe area: a circle inscribed in the square has radius
    # size/2, so a mark 50% of the width always clears the mask.
    _chevrons(d, c, c, size * SS * 0.46, WHITE)
    return img.resize((size, size), Image.LANCZOS)


def adaptive_background(size):
    img = Image.new('RGBA', (size * SS, size * SS), RED)
    return img.resize((size, size), Image.LANCZOS)


def adaptive_foreground(size):
    """Glyph only, on transparency, inside the inner 66% safe zone."""
    img = Image.new('RGBA', (size * SS, size * SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = size * SS / 2.0
    _chevrons(d, c, c, size * SS * 0.34, WHITE)
    return img.resize((size, size), Image.LANCZOS)


def logo(size, glyph_fill=WHITE, tile_fill=RED):
    """
    Square tile with rounded corners, used inside the app rather than by the
    launcher, so it keeps its own corner radius.
    """
    img = Image.new('RGBA', (size * SS, size * SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    n = size * SS
    _rounded_rect(d, (0, 0, n - 1, n - 1), radius=n * 0.22, fill=tile_fill)
    _chevrons(d, n / 2.0, n / 2.0, n * 0.46, glyph_fill)
    return img.resize((size, size), Image.LANCZOS)


def _font(px):
    for name in ('Roboto-Bold.ttf', 'arialbd.ttf', 'DejaVuSans-Bold.ttf'):
        for root in (os.path.join('smarttubetv', 'src', 'main', 'assets', 'fonts'),
                     r'C:\Windows\Fonts', '/usr/share/fonts/truetype/dejavu'):
            p = os.path.join(root, name)
            if os.path.exists(p):
                try:
                    return ImageFont.truetype(p, px)
                except Exception:
                    pass
    return ImageFont.load_default()


def banner(w, h):
    """TV launcher banner: mark plus wordmark on near-black."""
    img = Image.new('RGBA', (w * SS, h * SS), NEAR_BLACK)
    d = ImageDraw.Draw(img)

    tile = h * SS * 0.46
    tx, ty = w * SS * 0.09, (h * SS - tile) / 2.0
    _rounded_rect(d, (tx, ty, tx + tile, ty + tile), radius=tile * 0.22, fill=RED)
    _chevrons(d, tx + tile / 2.0, ty + tile / 2.0, tile * 0.46, WHITE)

    text = 'DDTube'
    px = int(h * SS * 0.30)
    font = _font(px)
    while px > 8:
        font = _font(px)
        bbox = d.textbbox((0, 0), text, font=font)
        if tx + tile + h * SS * 0.14 + (bbox[2] - bbox[0]) < w * SS * 0.95:
            break
        px -= 2

    bbox = d.textbbox((0, 0), text, font=font)
    d.text((tx + tile + h * SS * 0.14,
            (h * SS - (bbox[3] - bbox[1])) / 2.0 - bbox[1]),
           text, font=font, fill=WHITE)

    return img.resize((w, h), Image.LANCZOS).convert('RGB')


def save(img, *parts):
    path = os.path.join(*parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print('wrote', path, img.size)


def main():
    nod = os.path.join(OUT_STSTABLE, 'mipmap-nodpi')

    save(legacy_icon(320), nod, 'app_icon.png')
    save(logo(180), nod, 'app_logo.png')
    save(logo(180, glyph_fill=GREY, tile_fill=(40, 40, 40, 255)), nod, 'app_logo_semi_grey.png')
    save(logo(180, glyph_fill=WHITE, tile_fill=RED_DEEP), nod, 'app_logo_semi_red.png')
    save(banner(640, 360), nod, 'app_banner.png')

    save(adaptive_background(432), nod, 'app_icon_background.png')
    save(adaptive_foreground(432), nod, 'app_icon_foreground.png')

    xml = (
        '<?xml version="1.0" encoding="utf-8"?>\r\n'
        '<!--\r\n'
        '    DDTube adaptive launcher icon.\r\n'
        '\r\n'
        '    Google TV masks launcher icons into a circle. Supplying the background\r\n'
        '    and the glyph as separate layers lets the launcher do that masking\r\n'
        '    itself, so the shape is always the one the firmware intends instead of a\r\n'
        '    square tile being cropped.\r\n'
        '-->\r\n'
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\r\n'
        '    <background android:drawable="@mipmap/app_icon_background" />\r\n'
        '    <foreground android:drawable="@mipmap/app_icon_foreground" />\r\n'
        '</adaptive-icon>\r\n'
    )
    path = os.path.join(OUT_STSTABLE, 'mipmap-anydpi-v26', 'app_icon.xml')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='') as f:
        f.write(xml)
    print('wrote', path)


if __name__ == '__main__':
    main()
