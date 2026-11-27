<#
.SYNOPSIS
    DDTube performance benchmark harness for Android TV devices.

.DESCRIPTION
    Measures real, device-side performance metrics over ADB and writes a CSV plus
    a run log. Designed to compare DDTube against the official YouTube TV app on
    the SAME device, network and video.

    Every number this script reports is MEASURED on the device. It never estimates.
    Metrics that cannot be obtained app-agnostically are marked in README.md and
    require DDTube's own log markers, so they are unavailable for the official
    YouTube app. Read README.md before quoting any comparison.

.EXAMPLE
    .\ddtube-bench.ps1 -Serial 192.168.1.50:5555 -Package com.arjunhanvi.ddtube -Label DDTube
    .\ddtube-bench.ps1 -Serial 192.168.1.50:5555 -Package com.google.android.youtube.tv -Label YouTubeTV
#>
[CmdletBinding()]
param(
    [string]   $Serial,
    [string]   $Package    = "com.arjunhanvi.ddtube",
    [string]   $Activity   = "",
    [string]   $Label      = "",
    [int]      $Iterations = 5,
    [int]      $SettleSec  = 8,
    [string]   $OutDir     = "$PSScriptRoot\results",
    [string]   $AdbPath    = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe",
    [ValidateSet("all", "coldstart", "memory", "frames", "cpu", "firstframe", "wifi")]
    [string[]] $Tests      = @("all")
)

$ErrorActionPreference = "Stop"
if (-not $Label) { $Label = $Package }
if (-not (Test-Path $AdbPath)) { throw "adb not found at $AdbPath. Pass -AdbPath." }
if (-not (Test-Path $OutDir)) { New-Item -ItemType Directory -Force $OutDir | Out-Null }

$stamp   = Get-Date -Format "yyyyMMdd-HHmmss"
$csvPath = Join-Path $OutDir "bench-$Label-$stamp.csv"
$logPath = Join-Path $OutDir "bench-$Label-$stamp.log"
$rows    = New-Object System.Collections.Generic.List[object]

function Invoke-Adb {
    param([Parameter(ValueFromRemainingArguments = $true)] [string[]] $AdbArgs)
    $full = @()
    if ($Serial) { $full += @("-s", $Serial) }
    $full += $AdbArgs
    & $AdbPath @full
}

function Write-Log {
    param([string] $Message)
    $line = "[{0}] {1}" -f (Get-Date -Format "HH:mm:ss"), $Message
    Write-Host $line
    Add-Content -Path $logPath -Value $line -Encoding utf8
}

function Add-Row {
    param([string] $Metric, [string] $Unit, $Value, [string] $Method, [string] $Note = "")
    $rows.Add([pscustomobject]@{
        label     = $Label
        package   = $Package
        metric    = $Metric
        unit      = $Unit
        value     = $Value
        method    = $Method
        note      = $Note
        timestamp = (Get-Date -Format "s")
    })
}

function Get-Stats {
    param([double[]] $Values)
    if ($Values.Count -eq 0) { return $null }
    $sorted = $Values | Sort-Object
    $mid = [int][Math]::Floor($sorted.Count / 2)
    if ($sorted.Count % 2 -eq 1) { $median = $sorted[$mid] }
    else { $median = ($sorted[$mid - 1] + $sorted[$mid]) / 2 }
    return [pscustomobject]@{ min = $sorted[0]; median = $median; max = $sorted[-1]; n = $sorted.Count }
}

function Test-Wanted {
    param([string] $Name)
    return (($Tests -contains "all") -or ($Tests -contains $Name))
}

# ------------------------------------------------------------------ environment
Write-Log "=== DDTube benchmark harness ==="
$devices = (Invoke-Adb devices) -join "`n"
Write-Log "adb devices:`n$devices"
if ($devices -notmatch "device(\s|$)") {
    throw "No device connected. Run: adb connect <TV_IP>:5555"
}

$model   = ((Invoke-Adb shell getprop ro.product.model) -join "").Trim()
$release = ((Invoke-Adb shell getprop ro.build.version.release) -join "").Trim()
$sdk     = ((Invoke-Adb shell getprop ro.build.version.sdk) -join "").Trim()
$abi     = ((Invoke-Adb shell getprop ro.product.cpu.abi) -join "").Trim()
$memLine = (Invoke-Adb shell cat /proc/meminfo) | Select-String "MemTotal"
$memKb   = ($memLine -replace "[^0-9]", "")
$ramGb   = if ($memKb) { [Math]::Round([double]$memKb / 1048576, 2) } else { 0 }

Write-Log "device     : $model (Android $release / API $sdk / $abi)"
Write-Log "total RAM  : $ramGb GB"
Write-Log "package    : $Package"
Write-Log "iterations : $Iterations"

Add-Row "device.model" "text"  $model "getprop ro.product.model"
Add-Row "device.api"   "level" $sdk   "getprop ro.build.version.sdk"
Add-Row "device.abi"   "text"  $abi   "getprop ro.product.cpu.abi"
Add-Row "device.ram"   "GB"    $ramGb "/proc/meminfo MemTotal"

if (-not $Activity) {
    $esc = [regex]::Escape($Package)
    $resolved = (Invoke-Adb shell "cmd package resolve-activity --brief -c android.intent.category.LEANBACK_LAUNCHER $Package") -join "`n"
    $match = [regex]::Match($resolved, "$esc/\S+")
    if (-not $match.Success) {
        $resolved = (Invoke-Adb shell "cmd package resolve-activity --brief $Package") -join "`n"
        $match = [regex]::Match($resolved, "$esc/\S+")
    }
    if ($match.Success) { $Activity = $match.Value }
}
if (-not $Activity) { throw "Could not resolve a launcher activity for $Package. Pass -Activity <pkg>/<cls>." }
Write-Log "activity   : $Activity"

# ------------------------------------------------------------------ cold start
if (Test-Wanted "coldstart") {
    Write-Log "--- cold start (process-death start, NOT first-install start) ---"
    $totals = @()
    $waits  = @()
    for ($i = 1; $i -le $Iterations; $i++) {
        Invoke-Adb shell am force-stop $Package | Out-Null
        Start-Sleep -Seconds 3
        $out = (Invoke-Adb shell am start -W -n $Activity) -join "`n"
        $t = [regex]::Match($out, "TotalTime:\s*(\d+)")
        $w = [regex]::Match($out, "WaitTime:\s*(\d+)")
        if ($t.Success) {
            $totals += [double]$t.Groups[1].Value
            if ($w.Success) { $waits += [double]$w.Groups[1].Value }
            Write-Log ("  iter {0}: TotalTime = {1} ms" -f $i, $t.Groups[1].Value)
        }
        else {
            Write-Log ("  iter {0}: could not parse am start output" -f $i)
        }
        Start-Sleep -Seconds 2
    }
    $s = Get-Stats $totals
    if ($s) {
        Write-Log ("  TotalTime  min={0}  median={1}  max={2}  (n={3})" -f $s.min, $s.median, $s.max, $s.n)
        Add-Row "coldstart.total.median" "ms" $s.median "am start -W TotalTime" "n=$($s.n)"
        Add-Row "coldstart.total.min"    "ms" $s.min    "am start -W TotalTime" "n=$($s.n)"
        Add-Row "coldstart.total.max"    "ms" $s.max    "am start -W TotalTime" "n=$($s.n)"
    }
    $sw = Get-Stats $waits
    if ($sw) { Add-Row "coldstart.wait.median" "ms" $sw.median "am start -W WaitTime" "n=$($sw.n)" }
}

# ---------------------------------------------------------------------- memory
if (Test-Wanted "memory") {
    Write-Log "--- memory (TOTAL PSS after $SettleSec s settle on home screen) ---"
    Invoke-Adb shell am force-stop $Package | Out-Null
    Start-Sleep -Seconds 2
    Invoke-Adb shell am start -W -n $Activity | Out-Null
    Start-Sleep -Seconds $SettleSec
    $mem = (Invoke-Adb shell dumpsys meminfo $Package) -join "`n"
    $pss = [regex]::Match($mem, "TOTAL(?:\s+PSS)?:?\s+(\d+)")
    if (-not $pss.Success) { $pss = [regex]::Match($mem, "TOTAL\s+(\d+)") }
    if ($pss.Success) {
        $mb = [Math]::Round([double]$pss.Groups[1].Value / 1024, 1)
        Write-Log "  TOTAL PSS = $mb MB"
        Add-Row "memory.pss.home" "MB" $mb "dumpsys meminfo TOTAL" "after ${SettleSec}s settle"
    }
    else {
        Write-Log "  could not parse meminfo output"
    }
}

# ------------------------------------------------------- UI frame performance
if (Test-Wanted "frames") {
    Write-Log "--- UI frame performance during scripted D-pad navigation ---"
    Invoke-Adb shell dumpsys gfxinfo $Package reset | Out-Null
    Start-Sleep -Seconds 1
    # 20=DPAD_DOWN 19=DPAD_UP 21=DPAD_LEFT 22=DPAD_RIGHT
    $keys = @(20, 20, 20, 22, 22, 22, 22, 22, 19, 19, 19, 21, 21, 21)
    foreach ($k in $keys) {
        Invoke-Adb shell input keyevent $k | Out-Null
        Start-Sleep -Milliseconds 350
    }
    Start-Sleep -Seconds 2
    $gfx   = (Invoke-Adb shell dumpsys gfxinfo $Package) -join "`n"
    $total = [regex]::Match($gfx, "Total frames rendered:\s*(\d+)")
    $janky = [regex]::Match($gfx, "Janky frames:\s*(\d+)\s*\(([\d.]+)%\)")
    if ($total.Success) {
        Write-Log "  frames rendered : $($total.Groups[1].Value)"
        Add-Row "frames.total" "count" $total.Groups[1].Value "dumpsys gfxinfo" "scripted 14-key nav"
    }
    if ($janky.Success) {
        Write-Log "  janky frames    : $($janky.Groups[1].Value) ($($janky.Groups[2].Value) %)"
        Add-Row "frames.janky.pct" "%" $janky.Groups[2].Value "dumpsys gfxinfo" "scripted 14-key nav"
    }
    foreach ($pct in @("90", "95", "99")) {
        $m = [regex]::Match($gfx, "$($pct)th percentile:\s*(\d+)ms")
        if ($m.Success) {
            Write-Log "  ${pct}th pct frame : $($m.Groups[1].Value) ms"
            Add-Row "frames.p$pct" "ms" $m.Groups[1].Value "dumpsys gfxinfo" "scripted 14-key nav"
        }
    }
    Write-Log "  NOTE: 60 FPS = 16.7 ms budget. p95 above that means visible stutter."
}

# ------------------------------------------------------------------------- CPU
if (Test-Wanted "cpu") {
    Write-Log "--- CPU sample (idle on home screen) ---"
    $top  = (Invoke-Adb shell "top -n 1 -b -o %CPU,ARGS") -join "`n"
    $line = ($top -split "`n" | Select-String ([regex]::Escape($Package)) | Select-Object -First 1)
    if ($line) {
        $cpu = [regex]::Match($line.ToString().Trim(), "^([\d.]+)")
        if ($cpu.Success) {
            Write-Log "  CPU = $($cpu.Groups[1].Value) %"
            Add-Row "cpu.idle.home" "%" $cpu.Groups[1].Value "top -n 1" "single sample, idle"
        }
    }
    else {
        Write-Log "  process not present in top output"
    }
}

# ------------------------------------------- time to first decoded video frame
if (Test-Wanted "firstframe") {
    Write-Log "--- time to first decoded video frame (platform codec markers) ---"
    Write-Log "  THIS TEST NEEDS A HUMAN AT THE TV."
    Invoke-Adb logcat -c | Out-Null
    $t0 = Get-Date
    Write-Log "  logcat cleared at $($t0.ToString('HH:mm:ss.fff')) -- SELECT A VIDEO NOW"
    Write-Log "  sampling for 30 s ..."
    Start-Sleep -Seconds 30
    $lg    = (Invoke-Adb logcat -d -v time) -join "`n"
    $codec = ($lg -split "`n" | Select-String -Pattern "ACodec|MediaCodec|OMXClient|CCodec" | Select-Object -First 5)
    if ($codec) {
        Write-Log "  first codec log lines (correlate timestamps against the clear time above):"
        foreach ($c in $codec) { Write-Log "    $($c.ToString().Trim())" }
        Add-Row "firstframe.codec.marker" "text" ($codec[0].ToString().Trim()) "logcat ACodec/MediaCodec" "manual correlation required"
    }
    else {
        Write-Log "  no codec markers captured (no playback, or vendor codec logging is silenced)"
        Add-Row "firstframe.codec.marker" "text" "not captured" "logcat ACodec/MediaCodec" "see README limitations"
    }
}

# --------------------------------------------------------- Wi-Fi interruption
if (Test-Wanted "wifi") {
    Write-Log "--- Wi-Fi interruption and recovery ---"
    Write-Log "  NOT AUTOMATED ON PURPOSE. Dropping Wi-Fi kills wireless ADB and"
    Write-Log "  would abort this script mid-run. Run manually, ideally over USB ADB:"
    Write-Log "    adb shell svc wifi disable"
    Write-Log "    (wait 10 s, watch the TV for the stall and recovery)"
    Write-Log "    adb shell svc wifi enable"
    Add-Row "wifi.recovery" "text" "manual" "svc wifi disable/enable" "not automated: breaks wireless adb"
}

# ---------------------------------------------------------------------- output
$rows | Export-Csv -Path $csvPath -NoTypeInformation -Encoding utf8
Write-Log "=== done ==="
Write-Log "CSV : $csvPath"
Write-Log "Log : $logPath"
