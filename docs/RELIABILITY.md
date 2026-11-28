# DDTube — reliability and performance programme

Phase 4 of the ownership review.

**Read this first: no performance number has ever been measured for DDTube.** Not one.
There is no television attached to this environment and no emulator — the Android TV
system image requires an SDK licence that has to be accepted interactively on this
machine. The harness below is written and syntax-checked; it has never been run.

So this document is a method, not a result. Nothing in it should be quoted as a
DDTube measurement, and no comparison with the official YouTube app has been made.

---

## 1. The harness

`tools/benchmark/ddtube-bench.ps1` — 265 lines of PowerShell driving ADB. It collects:

| Metric | How |
|---|---|
| Cold launch time | `am start -W` → `TotalTime`, after `am force-stop` and a cache drop |
| Memory | `dumpsys meminfo <pkg>` → total PSS, split by dalvik/native/graphics |
| Frame pacing | `dumpsys gfxinfo <pkg> framestats` → janky %, p90/p95/p99 frame time |
| CPU | `top -n 1` sampled during the run |
| Time to first frame | logcat codec markers around `MediaCodec` configure/start |

Output is CSV so runs can be diffed across builds. Read
`tools/benchmark/README.md` for the invocation and, more importantly, for its stated
limits.

### What it cannot do

`am start -W` measures DDTube's launch. It cannot measure the official YouTube app's
launch on the same footing, because that app is a system application with a warm,
pre-initialised process, Play Services integration and vendor-level priority that a
sideloaded APK does not get. **Any "DDTube versus YouTube" launch number from this
harness would be meaningless**, and the harness README says so rather than quietly
producing one.

The honest comparison a sideloaded app can make is against **itself**, release over
release, on the same panel, in the same conditions.

---

## 2. What to measure, and the target for each

Targets below are design intents, not achievements. The first run establishes where
DDTube actually sits.

| # | Metric | How to measure | Target |
|---|---|---|---|
| 1 | Cold launch to first frame | `am start -W` TotalTime, 10 runs, median | < 2500 ms |
| 2 | Home screen first content | logcat marker at first row bind | < 1500 ms after launch |
| 3 | Search response | key-up on the last character → first result row | < 800 ms |
| 4 | Thumbnail load | Glide `onResourceReady` timing on a full shelf | 90% < 400 ms |
| 5 | Video time to first frame | OK press → `MediaCodec` first output buffer | < 2000 ms |
| 6 | Rebuffer frequency | ExoPlayer `onLoadingChanged`/stall count over 30 min | < 1 per 30 min on a stable link |
| 7 | Seek responsiveness | seek issued → first frame at target | < 600 ms |
| 8 | Network recovery | Wi-Fi off 10 s, on → playback resumes | < 10 s, no user action |
| 9 | Memory | PSS after 30 min of mixed browse and playback | < 400 MB, and **flat** |
| 10 | Frame pacing | janky % while scrolling a populated home screen | < 5% janky, p95 < 16 ms |
| 11 | Long playback stability | 4 h continuous | no crash, no ANR, no PSS growth trend |

Metric 9's second clause matters more than its first. A number that is high but stable
is a sizing question; a number that climbs is a leak, and on a television that gets left
on, a leak is what eventually makes the app feel broken.

---

## 3. Procedure

Conditions have to be fixed or the numbers mean nothing.

1. **Device:** the TCL Google TV, the actual target. Nothing else.
2. **Network:** same Wi-Fi, same time of day, note the measured throughput. Rebuffer and
   first-frame numbers are mostly a statement about the network, not the app.
3. **Account:** signed in, with a real home feed. An empty feed renders far less.
4. **State:** `adb shell am force-stop` before every cold-launch sample, and never mix
   warm and cold runs in one figure.
5. **Samples:** 10 runs per metric, report the **median and the p95**, never the best.
6. **Content:** one fixed playlist of known videos, so codec and resolution are constant
   across runs.
7. **Record the build:** versionCode, commit hash, and the build's SHA-256, in the CSV.

A run that does not record all seven is not a baseline, it is an anecdote.

---

## 4. Order of work

1. **Baseline 2.3.0 as it stands.** Before tuning anything. Without this, no later change
   can be shown to have helped.
2. **Only then** look at the network and buffer values. They are deliberately untouched
   today: `minBufferMs`, `maxBufferMs`, the Cronet-versus-OkHttp choice and the HTTP/2
   option for media all remain at upstream defaults, because changing a buffer size
   without a before-and-after measurement is guessing.
3. **Re-measure after every change**, and keep the CSVs. Two numbers taken six weeks
   apart on different firmware are not a comparison.
4. **Watch metric 11 across releases.** Stability regressions are the ones users
   actually notice and the ones a single afternoon of testing misses.

---

## 5. Constraints that are already known

These are facts about the engine, established in `AUDIT.md`, that bound what tuning can
achieve:

- **J2V8 is 32 MB per ABI** and must initialise a V8 isolate to produce a PO token
  before the first video can play. That cost is on the playback path and cannot be tuned
  away; it can only be moved (cached, pre-warmed) or traded for a smaller JS engine, at
  a compatibility risk that needs device verification.
- **Cronet is optional at runtime.** Switching between Cronet and OkHttp for media is a
  real, measurable lever — and exactly the kind of change that must not be made
  without metrics 5, 6 and 7 before and after.
- **`minSdkVersion 17`** pins OkHttp to 3.12 and Cronet to 105. Both are years behind.
  Raising the floor is a performance and security lever, and a divergence cost. See
  `ARCHITECTURE.md` §6 item 7.
- **DDTube has no process priority advantage.** The official app is a system app. Some
  gap in cold launch is structural and no amount of tuning closes it. Saying so up front
  is better than chasing it.

---

## 6. Status

| | |
|---|---|
| Harness written | yes |
| Harness syntax-validated | yes, via the PowerShell parser |
| Harness ever run | **no** |
| Baseline taken | **no** |
| Comparison with official YouTube | **no, and the harness cannot do it fairly** |
| Device verification of any release | **no** |

Everything in §2 is empty until somebody runs it on the television.
