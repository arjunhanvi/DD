# What YouTube actually offers, and what DDTube actually uses

Phase 3 of the ownership review. The question behind it: how much of DDTube could be
rebuilt on officially supported Google interfaces, and what would be lost.

The short answer is that **the officially supported interfaces cannot deliver DDTube's
core feature.** There is no official way for a third-party application to obtain a raw
YouTube video stream, and therefore no official way to play YouTube content without
ads. That is not a gap in DDTube's engineering — it is the deliberate shape of the
platform. Any claim to the contrary would be wrong, and the rest of this document
exists so the trade is on the record rather than implied.

---

## 1. YouTube Data API v3 — official, and real

This is a genuine, documented, key-authenticated REST API. It can do a surprising
amount:

| Capability | Endpoint family | Usable for DDTube? |
|---|---|---|
| Video, channel, playlist metadata | `videos`, `channels`, `playlists`, `playlistItems` | yes |
| Search | `search.list` | yes, but see quota |
| Subscriptions — list, add, remove | `subscriptions` | yes, and DDTube already uses this |
| Playlists — create, edit | `playlists`, `playlistItems` | yes |
| Rating a video (like/dislike) | `videos.rate` | yes |
| Captions | `captions` | yes, with ownership restrictions |
| Comments | `commentThreads`, `comments` | yes |
| **A personalised home feed** | — | **no such endpoint exists** |
| **Watch history** | — | **removed from the API in 2016** |
| **Watch Later** | — | **removed from the API in 2016** |
| **Recommendations ("up next")** | — | **no such endpoint exists** |
| **Any stream, media or download URL** | — | **does not exist, by design** |

Two hard limits shape what could be built on it:

**Quota.** A new Google Cloud project gets a documented default of 10,000 quota units
per day. A `videos.list` read costs 1 unit; a `search.list` costs **100**. A television
home screen that fills a dozen shelves, each of which needs a search or a playlist
expansion, plus the user actually searching for things, burns through a daily quota in
an afternoon of normal viewing. Quota increases are requested through an audit process
intended for commercial applications. (These figures are Google's documented defaults
and can change; treat them as the order of magnitude, not a contract.)

**No personalisation.** The things that make a YouTube home screen feel like *yours* —
the recommendation feed, "continue watching", the up-next queue, watch history — have
no Data API representation at all. They are not quota-limited; they are absent. An app
built purely on the Data API cannot show a home feed, only lists the user explicitly
constructed.

## 2. Official authentication — official, and used

**OAuth 2.0 with the "TV and Limited Input Device" flow** is fully supported and is the
right way for a television app to sign a user in: the device shows a short code, the
user enters it on a phone, the device polls for a token. DDTube already uses this
exact flow against `oauth2.googleapis.com/device/code` and `/token`.

This part of DDTube needs no unofficial mechanism whatsoever. The only problem with it
today is ownership, not legitimacy: the client id and secret are fetched at runtime from
upstream SmartTube's GitHub release rather than belonging to DDTube. That is finding
**B6** in `AUDIT.md`, and it is fixable by registering a DDTube OAuth client.

## 3. Official playback interfaces — official, and unusable for this purpose

There are exactly three sanctioned ways to play YouTube content:

1. **The YouTube IFrame Player API** — an embedded web player. It renders YouTube's own
   player UI, and it serves YouTube's ads. It is a web view, not a video stream: it
   cannot be driven by ExoPlayer, cannot be given a custom television UI, and cannot be
   made ad-free.
2. **The YouTube Android Player API** — a native embed that was the official answer for
   Android apps. Google deprecated it and it is no longer a supported path for new work.
3. **Sending the user to the official YouTube app**, by intent. Which is not an app.

What none of them provide is a media URL. The Terms of Service are explicit that
separating, caching, or independently streaming the audio and video components is not
permitted. **A YouTube Premium subscription does not change this** — Premium removes ads
in Google's own clients; it does not grant third-party applications ad-free streams or
any stream at all.

So: if DDTube is to show YouTube video inside its own ExoPlayer, with its own television
interface, with no ads, there is no officially supported interface that can do it. Full
stop.

## 4. What DDTube actually uses — InnerTube, and it is unofficial

DDTube inherits SmartTube's extraction layer wholesale. It works by speaking
**InnerTube**, the private JSON API that Google's own YouTube clients use. Concretely,
and these are the pieces verified present in the APK:

| Mechanism | What it is | Official? |
|---|---|---|
| InnerTube `/youtubei/v1/*` calls | the private API behind youtube.com and the YouTube TV app | **no** — undocumented, no public contract |
| Client impersonation | presenting as a specific YouTube client and version (`AppClient`) | **no** |
| `n`-parameter solving | running YouTube's own obfuscated JavaScript to derive a required URL parameter | **no** — needs a JS engine, hence the 32 MB V8 |
| Signature deobfuscation | same idea, for the stream signature | **no** |
| PO token / BotGuard attestation | executing Google's bot-detection challenge locally to produce a proof-of-origin token | **no** |
| SABR / UMP streaming protocol | YouTube's newer segment protocol, reimplemented from its protobuf shapes | **no** |
| InnerTube TV device auth | the pairing flow a television uses, driven directly rather than through OAuth | **no** |

Three consequences worth being blunt about:

**It breaks without warning.** There is no versioned contract. When Google changes the
challenge format, the client version allow-list, or the streaming protocol, playback
stops working until the extraction layer is updated — typically upstream, then merged
here. This is the single largest reliability risk in the product, and it is not a risk
DDTube's own code can reduce.

**It is contrary to YouTube's Terms of Service.** Accessing the service through a
non-sanctioned client, and stripping ads, both are. This is a personal, sideloaded
application on hardware you own, not something distributed on Google Play, and that is
the context in which it exists — but calling it "ad-free YouTube" without saying this
would be misleading, so it is said here.

**It cannot be replaced by the official API.** Not partially-and-then-gradually: the
official API has no stream access at all, so there is no incremental migration path for
playback. Either DDTube extracts streams, or it is a remote control for Google's player.

## 5. So what *could* move to official interfaces

Being precise about this, since it is the actual Phase 3 question:

| DDTube feature | Could it run on official Google interfaces? |
|---|---|
| Sign-in | **yes — already does.** OAuth 2.0 device flow |
| Settings backup to Drive | **yes — already does.** Drive API v3, `drive.file` scope |
| Subscribe / unsubscribe | **yes — already does** via Data API v3 |
| Playlist read and edit | yes, Data API v3 |
| Like / dislike | yes, `videos.rate` |
| Channel and video metadata | yes, Data API v3, within quota |
| Search | yes in principle; the 100-unit cost makes it impractical as the only path |
| Home feed, recommendations, up-next, history, Watch Later | **no.** No endpoint exists |
| **Playback of any kind** | **no.** No stream access exists |
| **Ad-free playback** | **no.** Explicitly not offered to third parties, Premium included |
| SponsorBlock, DeArrow | not a Google capability at all; community services |

The honest summary: DDTube is already using the official interfaces for everything the
official interfaces can do. What remains unofficial is unofficial because Google
provides no alternative, not because nobody looked.

## 6. What this means for the roadmap

- **Do not plan a migration of playback to an official API.** There is nothing to
  migrate to. Any plan that implies otherwise is wrong.
- **Do close B6.** Registering a DDTube OAuth client is real, achievable independence on
  the one path where official support exists.
- **Treat extraction as a dependency to track, not to own.** The practical defence is a
  known-good APK you can roll back to, plus the ability to pull an upstream extraction
  fix quickly. Both are process, not code.
- **Preserve the working playback implementation** until any replacement has been
  verified on the actual television. Nothing in this document justifies touching it.
