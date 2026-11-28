"""
DDTube brand asset generator.

Identity: one yellow star on pitch black. Nothing else - no gradient, no ring, no
second shape. The wordmark "DDTube" is set in League Gothic, the SIL Open Font
Licence revival of Alternate Gothic No. 1 (tools/brand/fonts, licence alongside).
The interface itself uses Roboto; League Gothic is used only to render this
artwork, so no font file ships in the APK.

Original artwork. Not YouTube's logo, wordmark or colours.

Run from the repository root:  python tools/make_brand.py
"""
import math
import os

from PIL import Image, ImageDraw, ImageFont

SS = 4  # supersampling factor; everything is drawn large and downsampled

BLACK = (0, 0, 0, 255)
WHITE = (255, 255, 255, 255)
# "Normal" yellow, deliberately not lemon: warm enough not to read green on a TV.
YELLOW = (255, 204, 0, 255)          # #FFCC00
YELLOW_DIM = (178, 143, 0, 255)
GREY = (150, 150, 150, 255)

FONT = os.path.join('tools', 'brand', 'fonts', 'LeagueGothic-Regular.ttf')
MAIN = os.path.join('smarttubetv', 'src', 'main', 'res', 'mipmap-nodpi')
FLAVOR = os.path.join('smarttubetv', 'src', 'ststable', 'res', 'mipmap-nodpi')
FLAVOR_V30 = os.path.join('smarttubetv', 'src', 'ststable', 'res', 'mipmap-nodpi-v30')


def star_points(cx, cy, outer, inner_ratio=0.382, rotation=-90.0):
    """A regular five-point star. inner_ratio 0.382 is the classic proportion."""
    pts = []
    inner = outer * inner_ratio
    for i in range(10):
        r = outer if i % 2 == 0 else inner
        a = math.radians(rotation + i * 36)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def draw_star(img, cx, cy, outer, fill):
    # A star's visual centre sits below its geometric centre (two points down,
    # one up); nudge it so it looks centred in a square or circle.
    cy += outer * 0.05
    ImageDraw.Draw(img).polygon(star_points(cx * SS, cy * SS, outer * SS), fill=fill)


def canvas(w, h, bg):
    return Image.new('RGBA', (w * SS, h * SS), bg)


def finish(img, w, h):
    return img.resize((w, h), Image.LANCZOS)


def mark(size, star_ratio=0.34, fill=YELLOW, bg=BLACK):
    """Full-bleed square: the launcher's own mask cuts the shape."""
    img = canvas(size, size, bg)
    draw_star(img, size / 2, size / 2, size * star_ratio, fill)
    return finish(img, size, size)


def wordmark_font(px):
    return ImageFont.truetype(FONT, px * SS)


def lockup(w, h, bg, star_fill=YELLOW, text_fill=WHITE, text='DDTube'):
    """Star followed by the wordmark, vertically centred, sized to the height."""
    img = canvas(w, h, bg)
    d = ImageDraw.Draw(img)
    # Size to the height, then shrink until the whole lockup fits 82 % of the width.
    unit = h
    while True:
        cap = int(unit * 0.62)
        f = wordmark_font(cap)
        tb = d.textbbox((0, 0), text, font=f)
        tw, th = tb[2] - tb[0], tb[3] - tb[1]
        star_r = unit * 0.30
        gap = unit * 0.16
        total = star_r * 2 + gap + tw / SS
        if total <= w * 0.82 or unit < 8:
            break
        unit *= 0.95
    x0 = (w - total) / 2
    draw_star(img, x0 + star_r, h / 2, star_r, star_fill)
    tx = (x0 + star_r * 2 + gap) * SS - tb[0]
    ty = (h * SS - th) / 2 - tb[1]
    d.text((tx, ty), text, font=f, fill=text_fill)
    return finish(img, w, h)


def save(img, folder, name):
    os.makedirs(folder, exist_ok=True)
    path = os.path.join(folder, name)
    img.save(path, 'PNG', optimize=True)
    print('  %-48s %dx%d' % (path, img.size[0], img.size[1]))


def adaptive_foreground():
    # 432x432 canvas; launchers crop to roughly the inner 72% and may parallax,
    # so the star stays well inside the inner 66% safe zone.
    img = canvas(432, 432, (0, 0, 0, 0))
    draw_star(img, 216, 216, 432 * 0.22, YELLOW)
    return finish(img, 432, 432)


print('DDTube brand assets')

# main/ - also the fallback for every flavour
save(mark(320), MAIN, 'app_icon.png')
save(mark(320), MAIN, 'app_icon_alt.png')
save(lockup(320, 180, BLACK), MAIN, 'app_banner.png')
save(lockup(480, 120, (0, 0, 0, 0)), MAIN, 'app_logo.png')
save(lockup(480, 120, (0, 0, 0, 0), YELLOW_DIM), MAIN, 'app_logo_semi_red.png')
save(lockup(480, 120, (0, 0, 0, 0), GREY, GREY), MAIN, 'app_logo_semi_grey.png')
save(Image.new('RGBA', (480, 120), (0, 0, 0, 0)), MAIN, 'app_logo_none.png')
save(adaptive_foreground(), MAIN, 'ic_launcher_foreground.png')
save(Image.new('RGBA', (432, 432), BLACK), MAIN, 'ic_launcher_background.png')
save(lockup(960, 240, (0, 0, 0, 0)), MAIN, 'ddtube_splash_logo.png')

# ststable flavour - overrides main/, so it must carry the same identity
save(mark(320), FLAVOR, 'app_icon.png')
save(adaptive_foreground(), FLAVOR, 'app_icon_foreground.png')
save(Image.new('RGBA', (432, 432), BLACK), FLAVOR, 'app_icon_background.png')
save(lockup(640, 360, BLACK).convert('RGB'), FLAVOR, 'app_banner.png')
save(lockup(480, 120, (0, 0, 0, 0)), FLAVOR, 'app_logo.png')
save(lockup(480, 120, (0, 0, 0, 0), YELLOW_DIM), FLAVOR, 'app_logo_semi_red.png')
save(lockup(480, 120, (0, 0, 0, 0), GREY, GREY), FLAVOR, 'app_logo_semi_grey.png')
save(mark(320), FLAVOR_V30, 'app_icon.png')

# Review sheet (not shipped)
sheet = Image.new('RGBA', (1400, 520), (40, 40, 40, 255))
sheet.paste(mark(320), (40, 40))
circle = Image.new('L', (320, 320), 0)
ImageDraw.Draw(circle).ellipse([0, 0, 319, 319], fill=255)
masked = Image.new('RGBA', (320, 320), (0, 0, 0, 0))
masked.paste(mark(320), (0, 0), circle)
sheet.alpha_composite(masked, (400, 40))
sheet.paste(lockup(640, 360, BLACK), (740, 40))
sheet.alpha_composite(lockup(480, 120, (0, 0, 0, 0)), (40, 400))
sheet.save(os.path.join('tools', 'brand', 'review-sheet.png'))
print('  tools/brand/review-sheet.png (review only)')
