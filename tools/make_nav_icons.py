"""
DDTube navigation icons - one family, drawn here so every glyph shares the same
grid, stroke weight, corner rounding and optical size.

Grid: 24 units (the usual TV/Material icon grid). Stroke: 2 units. Round caps and
joins. White on transparent; the rail tints them dark on the selected pill.
Original drawings, not copied from any icon set or from YouTube.

Run from the repository root:  python tools/make_nav_icons.py
"""
import math
import os

from PIL import Image, ImageDraw

OUT = os.path.join('common', 'src', 'main', 'res', 'drawable-nodpi')
SIZE = 192          # px; rail draws them at 24-28dp
SS = 4              # supersampling
U = SIZE * SS / 24  # px per grid unit at supersampled size
STROKE = 2.0        # grid units
WHITE = (255, 255, 255, 255)


def P(x, y):
    return (x * U, y * U)


class Icon:
    def __init__(self):
        self.img = Image.new('RGBA', (SIZE * SS, SIZE * SS), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.img)
        self.w = STROKE * U

    def dot(self, x, y, r):
        cx, cy = P(x, y)
        self.d.ellipse([cx - r * U, cy - r * U, cx + r * U, cy + r * U], fill=WHITE)

    def line(self, pts, closed=False):
        pts = [P(*p) for p in pts]
        if closed:
            pts = pts + [pts[0]]
        for a, b in zip(pts, pts[1:]):
            self.d.line([a, b], fill=WHITE, width=int(self.w))
        for x, y in pts:  # round caps and joins
            r = self.w / 2
            self.d.ellipse([x - r, y - r, x + r, y + r], fill=WHITE)

    def rrect(self, x0, y0, x1, y1, r):
        self.d.rounded_rectangle([*P(x0, y0), *P(x1, y1)], radius=r * U,
                                 outline=WHITE, width=int(self.w))

    def circle(self, x, y, r):
        cx, cy = P(x, y)
        self.d.ellipse([cx - r * U, cy - r * U, cx + r * U, cy + r * U],
                       outline=WHITE, width=int(self.w))

    def arc(self, x, y, r, a0, a1):
        cx, cy = P(x, y)
        self.d.arc([cx - r * U, cy - r * U, cx + r * U, cy + r * U], a0, a1,
                   fill=WHITE, width=int(self.w))
        for a in (a0, a1):  # round the ends
            ex = x + (r - STROKE / 2) * math.cos(math.radians(a)) + 0 * STROKE
            ey = y + (r - STROKE / 2) * math.sin(math.radians(a))
            self.dot(ex, ey, STROKE / 2)

    def fill(self, pts):
        self.d.polygon([P(*p) for p in pts], fill=WHITE)

    def save(self, name):
        out = self.img.resize((SIZE, SIZE), Image.LANCZOS)
        path = os.path.join(OUT, name)
        out.save(path, 'PNG', optimize=True)
        print('  ' + path)


def play(cx, cy, h):
    """Filled play triangle, optically centred on (cx, cy)."""
    w = h * 0.9
    x0 = cx - w * 0.4
    return [(x0, cy - h / 2), (x0, cy + h / 2), (x0 + w, cy)]


def home():
    i = Icon()
    i.line([(3.5, 11), (12, 3.8), (20.5, 11)])
    i.line([(5.5, 9.5), (5.5, 20.5), (18.5, 20.5), (18.5, 9.5)])
    i.line([(10, 20.5), (10, 14.5), (14, 14.5), (14, 20.5)])
    i.save('ddtube_nav_home.png')


def search():
    i = Icon()
    i.circle(10.5, 10.5, 6.5)
    i.line([(15.4, 15.4), (20.5, 20.5)])
    i.save('ddtube_nav_search.png')


def shorts():
    i = Icon()
    i.rrect(6, 2.5, 18, 21.5, 3.5)
    i.fill(play(12.2, 12, 5.6))
    i.save('ddtube_nav_shorts.png')


def subscriptions():
    i = Icon()
    i.rrect(3, 8.5, 21, 21, 2.5)
    i.line([(5.5, 5.5), (18.5, 5.5)])
    i.line([(8, 2.5), (16, 2.5)])
    i.fill(play(12.2, 14.75, 5.2))
    i.save('ddtube_nav_subscriptions.png')


def library():
    i = Icon()
    i.rrect(7, 3, 21, 17, 2.5)
    i.line([(3, 7.5), (3, 21), (16.5, 21)])
    i.fill(play(14.2, 10, 5.2))
    i.save('ddtube_nav_library.png')


def music():
    i = Icon()
    i.line([(9.5, 17), (9.5, 5.2)])
    i.line([(19, 15), (19, 3.2)])
    i.fill([(8.5, 4.4), (20, 2.2), (20, 5.4), (8.5, 7.6)])  # beam
    for x, y in ((6.7, 17.2), (16.2, 15.2)):  # note heads
        cx, cy = P(x, y)
        i.d.ellipse([cx - 3.1 * U, cy - 2.4 * U, cx + 3.1 * U, cy + 2.4 * U], fill=WHITE)
    i.save('ddtube_nav_music.png')


def live():
    i = Icon()
    i.dot(12, 12, 2.2)
    i.arc(12, 12, 6, 140, 220)
    i.arc(12, 12, 6, -40, 40)
    i.arc(12, 12, 10.5, 140, 220)
    i.arc(12, 12, 10.5, -40, 40)
    i.save('ddtube_nav_live.png')


def settings():
    i = Icon()
    teeth = 8
    pts = []
    for k in range(teeth):
        base = k * 360 / teeth
        for da, r in ((-13, 7.0), (-8, 9.6), (8, 9.6), (13, 7.0)):
            a = math.radians(base + da)
            pts.append((12 + r * math.cos(a), 12 + r * math.sin(a)))
    i.line(pts, closed=True)
    i.circle(12, 12, 3.2)
    i.save('ddtube_nav_settings.png')


def avatar():
    i = Icon()
    i.circle(12, 12, 10)
    i.dot(12, 9.6, 3.4)
    # Shoulders, clipped to the inside of the ring so they never cross it.
    body = Image.new('L', i.img.size, 0)
    bd = ImageDraw.Draw(body)
    cx, cy = P(12, 20.6)
    bd.pieslice([cx - 6.4 * U, cy - 6.4 * U, cx + 6.4 * U, cy + 6.4 * U], 180, 360, fill=255)
    clip = Image.new('L', i.img.size, 0)
    ox, oy = P(12, 12)
    r = (10 - STROKE / 2) * U
    ImageDraw.Draw(clip).ellipse([ox - r, oy - r, ox + r, oy + r], fill=255)
    from PIL import ImageChops
    i.img.paste(WHITE, (0, 0), ImageChops.multiply(body, clip))
    i.save('ddtube_nav_avatar.png')


def history():
    i = Icon()
    i.arc(12, 12, 9, 200, 520 - 30)  # open circle, gap at upper-left
    i.fill([(2.6, 5.6), (7.4, 6.4), (3.4, 10.0)])  # arrow head on the open end
    i.line([(12, 7.5), (12, 12), (15.2, 14.2)])
    i.save('ddtube_nav_history.png')


def watch_later():
    i = Icon()
    i.circle(12, 12, 9)
    i.line([(12, 6.8), (12, 12), (15.6, 14.4)])
    i.save('ddtube_nav_watch_later.png')


def liked():
    i = Icon()
    i.rrect(2.5, 10, 6.5, 21, 1)  # cuff
    i.line([(6.5, 11), (10.5, 3.5), (12.6, 4.5), (12, 9), (19.2, 9), (20.6, 10.6),
            (18.6, 19.6), (17, 21), (6.5, 21)], closed=False)
    i.save('ddtube_nav_liked.png')


def playlists():
    i = Icon()
    i.line([(3, 6), (15, 6)])
    i.line([(3, 11), (15, 11)])
    i.line([(3, 16), (10, 16)])
    i.fill(play(17.5, 16, 6))
    i.save('ddtube_nav_playlists.png')


def update():
    i = Icon()
    i.line([(12, 3.5), (12, 14.5)])               # arrow shaft
    i.line([(7.5, 10.2), (12, 14.7), (16.5, 10.2)])  # arrow head
    i.line([(4, 15.5), (4, 20), (20, 20), (20, 15.5)])  # tray
    i.save('ddtube_nav_update.png')


def comments():
    i = Icon()
    i.rrect(3, 4, 21, 17, 3)
    i.line([(8, 17), (8, 21), (12.5, 17)])  # tail
    i.dot(8, 10.5, 1.3)
    i.dot(12, 10.5, 1.3)
    i.dot(16, 10.5, 1.3)
    i.save('ddtube_action_comments.png')


def save():
    i = Icon()
    i.line([(3, 6), (15, 6)])
    i.line([(3, 11), (15, 11)])
    i.line([(3, 16), (10, 16)])
    i.line([(18, 12.5), (18, 20.5)])
    i.line([(14, 16.5), (22, 16.5)])
    i.save('ddtube_action_save.png')


def more():
    i = Icon()
    for y in (5, 12, 19):
        i.dot(12, y, 1.9)
    i.save('ddtube_action_more.png')


def gallery():
    i = Icon()
    i.rrect(3, 4, 21, 20, 2.5)
    i.line([(5.5, 17), (10, 11.5), (13.5, 15), (15.5, 13), (18.5, 17)])
    i.circle(15.5, 8.5, 1.6)
    i.save('ddtube_nav_gallery.png')


def gallery_videos():
    i = Icon()
    i.rrect(3, 5, 21, 19, 2.5)
    i.fill(play(12.4, 12, 6))
    i.save('ddtube_gallery_videos.png')


def gallery_albums():
    i = Icon()
    i.rrect(6, 3, 21, 18, 2)
    i.line([(3, 7), (3, 21), (17, 21)])
    i.line([(8.5, 15), (12, 10.5), (14.5, 13.5), (16, 12), (18.5, 15)])
    i.save('ddtube_gallery_albums.png')


def gallery_folders():
    i = Icon()
    i.line([(3, 6.5), (3, 19), (21, 19), (21, 8.5), (11.5, 8.5), (9.5, 5.5), (3, 5.5), (3, 6.5)])
    i.save('ddtube_gallery_folders.png')


def settings_tiles():
    """The Settings page, in the same family."""
    i = Icon()  # cast: a screen and waves
    i.line([(3, 8), (3, 5), (21, 5), (21, 19), (14, 19)])
    i.arc(3, 20, 5, 270, 360)
    i.arc(3, 20, 9, 270, 360)
    i.dot(3.6, 19.4, 1.2)
    i.save('ddtube_set_cast.png')
    i = Icon()  # globe
    i.circle(12, 12, 9.5)
    i.line([(3, 12), (21, 12)])
    i.d.ellipse([*P(7.5, 2.5), *P(16.5, 21.5)], outline=WHITE, width=int(i.w))
    i.save('ddtube_set_language.png')
    i = Icon()  # sliders
    for y, x in ((6, 15), (12, 8), (18, 16)):
        i.line([(3, y), (21, y)])
        i.dot(x, y, 2.8)
    i.save('ddtube_set_general.png')
    i = Icon()  # layout
    i.rrect(3, 4, 21, 20, 2.5)
    i.line([(9, 5), (9, 19)])
    i.line([(9, 11), (20, 11)])
    i.save('ddtube_set_interface.png')
    i = Icon()  # player
    i.rrect(2.5, 5, 21.5, 19, 2.5)
    i.fill(play(12, 12, 7))
    i.save('ddtube_set_player.png')
    i = Icon()  # frame rate: a screen and a refresh arrow
    i.arc(12, 12, 9, 300, 570)
    i.fill([(15.4, 2.2), (15.4, 8.0), (20.2, 5.1)])
    i.line([(9, 9), (9, 15)])
    i.line([(12, 9), (12, 15)])
    i.line([(15, 9), (15, 15)])
    i.save('ddtube_set_framerate.png')
    i = Icon()  # subtitles
    i.rrect(2.5, 5, 21.5, 19, 2.5)
    i.line([(6.5, 11.5), (10, 11.5)])
    i.line([(13.5, 11.5), (17.5, 11.5)])
    i.line([(6.5, 15.2), (14, 15.2)])
    i.save('ddtube_set_subtitles.png')
    i = Icon()  # shield
    i.line([(12, 2.5), (20, 5.5), (20, 11), (17.5, 17), (12, 21.5), (6.5, 17), (4, 11), (4, 5.5)], closed=True)
    i.fill(play(12, 11.5, 6))
    i.save('ddtube_set_shield.png')
    i = Icon()  # titles and thumbnails
    i.rrect(3, 4, 21, 14, 2)
    i.line([(3, 18), (15, 18)])
    i.line([(3, 21.5), (10, 21.5)])
    i.save('ddtube_set_titles.png')
    i = Icon()  # backup
    i.line([(12, 4), (12, 15)])
    i.line([(8, 8), (12, 4), (16, 8)])
    i.line([(4, 14), (4, 20), (20, 20), (20, 14)])
    i.save('ddtube_set_backup.png')
    i = Icon()  # about
    i.circle(12, 12, 9.5)
    i.dot(12, 7.6, 1.4)
    i.line([(12, 11.5), (12, 16.5)])
    i.save('ddtube_set_about.png')


def dislike():
    i = Icon()
    i.rrect(2.5, 3, 6.5, 14, 1)
    i.line([(6.5, 13), (10.5, 20.5), (12.6, 19.5), (12, 15), (19.2, 15), (20.6, 13.4),
            (18.6, 4.4), (17, 3), (6.5, 3)], closed=False)
    i.save('ddtube_action_dislike.png')


def subscribe():
    i = Icon()  # a person and a plus
    i.circle(9.5, 8, 4)
    i.line([(2.5, 20), (3.5, 16.5), (6.5, 15), (12.5, 15), (15.5, 16.5), (16.5, 20)])
    i.line([(19, 6), (19, 12)])
    i.line([(16, 9), (22, 9)])
    i.save('ddtube_action_subscribe.png')


def subscribed():
    i = Icon()  # a person and a check
    i.circle(9.5, 8, 4)
    i.line([(2.5, 20), (3.5, 16.5), (6.5, 15), (12.5, 15), (15.5, 16.5), (16.5, 20)])
    i.line([(16, 9), (18.2, 11.2), (22, 6.5)])
    i.save('ddtube_action_subscribed.png')


def key_backspace():
    i = Icon()
    i.line([(8, 5), (21, 5), (21, 19), (8, 19), (2.5, 12)], closed=True)
    i.line([(11, 9), (17, 15)])
    i.line([(17, 9), (11, 15)])
    i.save('ddtube_key_backspace.png')


print('DDTube navigation icons')
for f in (key_backspace, settings_tiles, dislike, subscribe, subscribed, home, search, shorts, subscriptions, library, music, live, settings, avatar, history, watch_later, liked, playlists, update, comments, save, more, gallery, gallery_videos, gallery_albums, gallery_folders):
    f()

# Review sheet (not shipped): every icon on black and on the white selected pill.
names = ['home', 'search', 'shorts', 'subscriptions', 'library', 'music', 'live', 'settings', 'avatar', 'history', 'watch_later', 'liked', 'playlists', 'update']
sheet = Image.new('RGBA', (len(names) * 120 + 20, 260), (0, 0, 0, 255))
for n, name in enumerate(names):
    ic = Image.open(os.path.join(OUT, 'ddtube_nav_%s.png' % name)).resize((72, 72), Image.LANCZOS)
    sheet.alpha_composite(ic, (20 + n * 120, 20))
    pill = Image.new('RGBA', (100, 100), (255, 255, 255, 255))
    dark = Image.new('RGBA', ic.size, (0, 0, 0, 255))
    dark.putalpha(ic.getchannel('A'))
    pill.alpha_composite(dark, (14, 14))
    sheet.alpha_composite(pill, (10 + n * 120, 140))
sheet.save(os.path.join('tools', 'brand', 'nav-icons-review.png'))
print('  tools/brand/nav-icons-review.png (review only)')
