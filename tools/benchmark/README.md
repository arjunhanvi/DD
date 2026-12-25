# DDTube performance benchmarking

Performance is a first-class engineering objective for DDTube, not a final-pass
optimisation. This directory holds the measurement harness used to decide whether a
change actually helped.

**Rule for this project: no performance claim is made without a measurement from
`ddtube-bench.ps1` on the real target device.** Estimates are always labelled as
estimates.

---

## 1. Why there is no local baseline yet

> Written at Stage 0. Since December 2026 there is an emulator; see [PERFORMANCE.md](../../docs/PERFORMANCE.md)
> and `cpu-time.sh` / `video-start.sh` in this folder. The harness below still waits for a real TV.

As of the Stage 0 commit, **no runtime metric has been measured.** The development
machine has:

- no Android device connected (`adb devices` returns empty),
- no AVD configured,
- no emulator system images installed.

An Android TV emulator would not fix this. An x86-64 emulator on a desktop CPU tells
you nothing useful about frame pacing, decoder behaviour or startup latency on a TCL
Google TV's ARM SoC. Publishing emulator numbers as a performance baseline would be
actively misleading, so the harness targets the real device only.

**Every runtime number in this project therefore comes from the TCL TV.**

---

## 2. Setup

On the TV: Settings → System → About → click *Build* 7 times to enable developer
options, then Settings → System → Developer options → enable **USB debugging** and
**Network debugging** (sometimes "Wireless debugging"/"ADB over network").

From the development machine:

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb connect <TV_IP>:5555
& $adb devices
```

## 3. Running

Measure DDTube:

```powershell
.\ddtube-bench.ps1 -Serial <TV_IP>:5555 -Package com.arjunhanvi.ddtube -Label DDTube
```

Measure the official YouTube app on the same device for comparison:

```powershell
.\ddtube-bench.ps1 -Serial <TV_IP>:5555 -Package com.google.android.youtube.tv -Label YouTubeTV
```

Single test, more iterations:

```powershell
.\ddtube-bench.ps1 -Serial <TV_IP>:5555 -Tests coldstart -Iterations 10
```

Results are written to `results\bench-<label>-<timestamp>.csv` plus a matching `.log`.

---

## 4. What is measured, and how

| Metric | Method | Fair to compare vs YouTube TV? |
|---|---|---|
| Cold start | `am start -W` → `TotalTime` | **Yes** — identical method, same device |
| Memory (PSS) | `dumpsys meminfo` → `TOTAL` | **Yes**, with the caveat in §5.3 |
| UI frame pacing | `dumpsys gfxinfo` → janky %, p90/p95/p99 | **Partly** — see §5.2 |
| CPU (idle) | `top -n 1` | **Rough** — single sample |
| Time to first frame | platform `ACodec`/`MediaCodec` logcat timestamps | **Partly** — see §5.1 |
| Wi-Fi recovery | `svc wifi disable/enable`, observed | **Yes**, but manual |

The frame-pacing test drives a fixed 14-keystroke D-pad sequence (3× DOWN, 5× RIGHT,
3× UP, 3× LEFT) at 350 ms intervals so the same work is done in both apps.

**60 FPS means a 16.7 ms frame budget.** A p95 frame time above that is visible
stutter, and that is the number to watch for the sidebar-expansion and card-focus
animations.

---

## 5. Comparison limitations — read before quoting any number

### 5.1 Time-to-first-frame is not cleanly comparable
There is no public, app-agnostic Android API for "video started playing". The harness
falls back to platform codec log timestamps, which both apps produce because both use
`MediaCodec`. But:

- Vendor builds often silence or re-tag these logs, so capture is not guaranteed.
- The two apps do different work before decode (DDTube extracts stream URLs itself;
  the official app uses Google's internal player stack), so the *interval* measured
  may not start at the same logical point.
- Correlation with the "video selected" moment is manual.

DDTube will carry its own instrumented markers for this, which gives a precise
DDTube-over-time number but **no** valid cross-app figure. Treat first-frame
comparisons as indicative, never as a verdict.

### 5.2 `gfxinfo` measures different view hierarchies
Janky-frame percentage is a sound within-app regression signal and the primary gate
for UI work. Across apps it is weaker: the official app renders a different hierarchy,
and a fixed keystroke sequence does not traverse identical content. Use it to detect
*DDTube getting worse*, and only as a sanity check against the official app.

### 5.3 Memory is not like-for-like
The official YouTube app shares significant memory with Play Services and the system
WebView; DDTube does not. PSS accounting will therefore differ for reasons unrelated
to efficiency. The useful comparison is DDTube against its own earlier builds.

### 5.4 "Cold start" means process-death start
The harness uses `am force-stop` then `am start -W`. This is *not* a
first-install/first-ever launch, and caches on disk are retained. It is reproducible
and fair between apps, which is what matters, but it is not the worst case.

### 5.5 Network conditions are uncontrolled
Home Wi-Fi throughput, congestion and YouTube CDN edge selection all vary minute to
minute. Rules for any playback or network comparison:

- run both apps back-to-back in the same session, never on different days;
- use the **same video** and the **same quality setting**;
- repeat at least 5 times and report the median, not the best run;
- record the time of day in the run log.

### 5.6 Quality settings must be pinned
The official app and DDTube pick quality adaptively with different algorithms. A
comparison where one app chose 1080p and the other 4K is meaningless. Pin both to the
same resolution before comparing startup or rebuffering.

---

## 6. Engineering targets

These are **targets to design against, not achieved results**:

- 60 FPS UI where the hardware permits (p95 frame time under 16.7 ms)
- player controls responding within 100 ms
- home-screen first content within 2 s under warm-cache conditions
- video startup within 2–3 s on a healthy network at comparable quality
- no unnecessary rebuffering during sustained playback

## 7. Per-stage discipline

After every implementation stage:

1. compile (debug and release),
2. run available unit tests,
3. re-run the relevant benchmark subset,
4. record before/after in `results/`,
5. commit, so the stage is a rollback point.

A stage that regresses `frames.janky.pct` or `coldstart.total.median` is reverted or
fixed before the next stage begins.
