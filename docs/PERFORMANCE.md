# Speed of the Android app

26 December 2026. Version 2.6.0 compared with the changes made after it (not released yet).

## How far these numbers can be trusted

They come from an Android 14 TV emulator with 1.5 GB of memory and two processor cores, on a PC that was busy with other
programs. **No real TV was measured.** The same version varied by up to ten times between runs, so whole seconds are not
proof of anything here. What can be compared is how much of the processor's work a function takes, and that was used to
choose the changes.

**Result: the unnecessary work listed below is gone or cut, but an overall speed-up in seconds is not proven.** It needs
a before-and-after run on a TV with [cpu-time.sh](../tools/benchmark/cpu-time.sh) and
[video-start.sh](../tools/benchmark/video-start.sh).

## What was found, and what was changed

| Found by profiling 2.6.0 | Change | Checked |
|---|---|---|
| A second encryption library was loaded on every start: 11.6% of the main thread's start | Loaded only if its setting is on (off by default since Android 5) | Gone from the start profile |
| Card pictures were read and decoded again each time a card came back | Kept in memory, in a size that Glide fits to the device | Scrolling back showed them at once |
| Only 10 MB of pictures were kept on disk | 50 MB | Not measured |
| Views and dates of a card were worked out again on each showing, with three new date parsers each time | Remembered for the day; parsers reused | Unit tests; share not measured after the last step |
| Each row of a Library or Subscriptions page built all its cards anew | Rows share cards | One row tried; several rows need a signed-in account |
| Each title and subtitle was measured twice for a scrolling effect that mostly does not run | Second measuring only while it may scroll | 0.47% to 0.30% of the start |
| Preparing the first video starts a web engine on the main thread while the viewer is still moving | Waits until a card has been selected for 2 seconds (1 second for later videos; it was 0.7) | Unit test |

Rejected: compiling the app in advance. Main-thread work while paging was about the same with and without it.

## Measurements

Processor time of the main thread, in milliseconds.

| | 2.6.0 | With the changes |
|---|---|---|
| Cold start, 9 s window, alternating versions | 193, 266, 647, 1263, 1461, 1982 | 228, 595, 755, 1066 (two runs unusable) |
| Paging through five pages, first series | 1364, 1489, 1578 | 1807, 2296, 3568 |
| Late frames while paging, first series | 27%, 25%, 21% | 9%, 17%, 19% |
| Late frames while paging, alternating series | 55%, 18%, 45% | 23%, 58%, 65% |

In the first series the PC was busier during the 2.6.0 runs. In the alternating series 2.6.0 always ran first.
Taken together they show no reliable difference in either direction.

| Time until a video plays | 2.6.0 | With the changes |
|---|---|---|
| First after a cold start | 23.6 s, 29.9 s, once not within 46 s | twice not within 50 s |
| Second and third | 5.8 to 10.7 s | 5.3, 6.7, 15.0, 29.2 s |

The first video needs YouTube's proof token (about 5 s here), the video's details (1 s) and a solved challenge (almost 5 s).
The cold failures of both versions are the 4K 60 problem in [KNOWN-ISSUES.md](KNOWN-ISSUES.md).

Memory after paging: 184 to 208 MB before, 143 to 213 MB after. "App not responding": none in the runs with the changes; up to
three older entries were on record for 2.6.0. They happened while the main thread was waiting for the processor, not for a lock or the network.

## Not measured

A real TV, a signed-in account, response to a single key press, search response, seek time, graphics memory, and leaks over long use.
