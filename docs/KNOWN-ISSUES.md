# Known issues

26 December 2026

## Android TV and Google TV

- **The first video after a cold start is slow.** YouTube asks for a proof token and a solved challenge first. DDTube
  prepares both once a card has been selected for 2 seconds. Opening a video sooner, or from another app, means waiting.
- **Endless loading on a TV that cannot play 4K at 60 frames.** DDTube starts with 4K if the TV's decoder accepts 4K, without
  checking the frame rate. On the emulator, whose decoder promises 4K at 30 frames only, a resumed 4K 60 video kept
  loading; version 2.6.0 does the same. Choosing 1080p in the player's quality menu should avoid it. The default was not changed, because
  many TVs report less than they can do; it needs a check on real TVs.
- **The numbers come from an emulator.** Speed on a TCL or another real TV has not been measured.
- **Signed-in pages were not checked in this round.** The test TV has no account: Subscriptions, Liked, Watch later and
  Playlists with real content still need a look on a real TV.
- Since 2.6.1 the rows of a Library or Subscriptions page share their cards. Only a page with one row could be tried, because
  several rows need an account: check these pages first on a real TV.
- An update in the app stops at Android's own question whether DDTube may install apps. That is intended.

## Samsung

- The web app is not usable yet: no lists or search without a key, no sign-in, and no test on a real TV.
  See [SAMSUNG.md](SAMSUNG.md).
- YouTube's player may show ads, and videos whose owner forbids embedding do not play.
- Browser pages do not receive the coloured keys or the media keys of the remote.
- Some TVs may open the page with a pointer instead of arrow keys. Not tried.

## Download page

- If GitHub does not answer, the page shows the version written in it, which can be older than the file it downloads.
