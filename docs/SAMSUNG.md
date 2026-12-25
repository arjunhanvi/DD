# DDTube on Samsung TVs

State on 26 December 2026: **in development, not usable yet**. Nothing here has been tested on a real Samsung TV.

## Why the Android app cannot run there

Samsung TVs run Tizen. They have no Android runtime, so none of these parts of DDTube exist on them: the APK and
its installer, Leanback (the TV screens), ExoPlayer and MediaCodec, Glide, the Android WebView used for YouTube's
proof token, and the Java code of MediaServiceCore. Renaming an APK to `.wgt` changes nothing about that.

## The two ways, compared

| | A. Web app at a public address (chosen) | B. Installed Tizen app |
|---|---|---|
| Playback | YouTube's official embedded player. Played in desktop Chromium; Samsung untested | The same embedded player, or Samsung's AVPlay with streams that YouTube only gives to its own players |
| Ads | YouTube may show them | The same with the embedded player |
| Account | Possible later through Google's device sign-in; needs an OAuth client owned by the publisher | The same |
| Remote | Arrows, OK and Back. Media keys are not available to browser pages | All keys, after registering them |
| Speed on weak TVs | One small page without libraries | The same engine, so about the same |
| Installation | Open one address | Developer mode and a certificate made for each single TV, or Samsung's store |
| Upkeep | One page for all model years | A package, certificates and a review for each release |

**A was chosen** because it is the only one that a viewer can open from one link. A page can be wrapped as a Tizen app
later without rewriting it.

A page cannot use the interface that the Android app uses: YouTube answers it with 403 when the request comes from
another website (tried on 25 December 2026). The official Data API does accept web pages, but only with a key.

## What the web app does today

Address: <https://arjunhanvi.github.io/DD/tv/> · source: [docs/tv](tv) · tests: [tools/tv-tests](../tools/tv-tests)

| Part | State |
|---|---|
| Playing, pausing, skipping, Back, error messages | Works in desktop Chromium with real videos |
| History, Watch later, followed channels (this TV only) | Built; history tried with a real video |
| On-screen keyboard, moving between rows, remembered places | Works in desktop Chromium |
| Home, search, Shorts, followed channels' videos | Built, but **switched off: needs a Data API key**. Tried only with made-up test answers |
| Sign-in, real subscriptions, playlists, comments | Not built |
| Ad-free playback, SponsorBlock, quality choice | Not possible in YouTube's embedded player |

## What is needed to finish it

1. A **YouTube Data API key** from the publisher's own Google Cloud project, restricted to `https://arjunhanvi.github.io/*`
   and to that API, placed in `docs/tv/config.js`. The key of another project must not be used. Google limits
   searches per day for each project, for all viewers together; check the current number in the Cloud console.
2. A test on a **real Samsung TV**: open the address in the Internet app, play the test video, try arrows, OK and Back,
   and note the model and year.
3. Only then change the state on the download page.

## Model years

Browser engines according to [Samsung](https://developer.samsung.com/smarttv/develop/specifications/web-engine-specifications.html):
2020 Chromium 69, 2021 76, 2022 85, 2023 94, 2024 108. The code avoids syntax newer than these engines, but
**no model year is confirmed**; whether YouTube's player still accepts the older engines is the main open question.

## Rules the page follows

YouTube's player is never covered while it plays; controls are below a smaller picture. The page tells YouTube which
site embeds it. See [YouTube's required minimum functionality](https://developers.google.com/youtube/terms/required-minimum-functionality).
