#!/usr/bin/env bash
# DDTube preview helper for the Android TV emulator.
#
#   tools/preview/tv.sh boot              start the 1080p TV AVD headless and wait
#   tools/preview/tv.sh install [apk]     install the debug APK (x86 by default)
#   tools/preview/tv.sh launch            cold-start DDTube
#   tools/preview/tv.sh shot NAME         save preview/NAME.png at native 1920x1080
#   tools/preview/tv.sh key KEY [n]       send a remote key n times
#                                         (up down left right center back home
#                                          playpause menu)
#   tools/preview/tv.sh log [filter]      dump logcat for the DDTube process
#
# Screenshots are taken from the emulator framebuffer with screencap, so they are
# what the device actually rendered - not layout previews.

set -euo pipefail

SDK="${ANDROID_HOME:-/c/Users/Arjun Hanvi/AppData/Local/Android/Sdk}"
ADB="$SDK/platform-tools/adb.exe"
EMU="$SDK/emulator/emulator.exe"
AVD="DDTube_TV_1080p"
PKG="com.arjunhanvi.ddtube"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
OUT="$ROOT/preview"

keycode() {
  case "$1" in
    up) echo 19 ;; down) echo 20 ;; left) echo 21 ;; right) echo 22 ;;
    center|ok|select) echo 23 ;; back) echo 4 ;; home) echo 3 ;;
    playpause) echo 85 ;; menu) echo 82 ;; search) echo 84 ;;
    ff) echo 90 ;; rew) echo 89 ;;
    *) echo "$1" ;;
  esac
}

case "${1:-}" in
  boot)
    "$EMU" -avd "$AVD" -no-window -no-audio -no-boot-anim -no-snapshot \
           -gpu swiftshader_indirect -accel on >/dev/null 2>&1 &
    "$ADB" wait-for-device
    until [ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 2; done
    "$ADB" shell settings put global window_animation_scale 1
    "$ADB" shell wm size
    "$ADB" shell wm density
    echo "booted"
    ;;
  install)
    APK="${2:-$ROOT/smarttubetv/build/outputs/apk/ststable/debug/DDTube-x86-debug.apk}"
    # adb.exe is a Windows binary: hand it a Windows path. Converting here keeps the
    # rest of the script usable with MSYS_NO_PATHCONV=1, which /sdcard paths need.
    "$ADB" install -r -d "$(cygpath -w "$APK" 2>/dev/null || echo "$APK")"
    ;;
  launch)
    "$ADB" shell am force-stop "$PKG"
    "$ADB" shell monkey -p "$PKG" -c android.intent.category.LEANBACK_LAUNCHER 1 >/dev/null 2>&1
    ;;
  shot)
    mkdir -p "$OUT"
    "$ADB" exec-out screencap -p > "$OUT/$2.png"
    echo "$OUT/$2.png"
    ;;
  key)
    k="$(keycode "$2")"; n="${3:-1}"
    for _ in $(seq 1 "$n"); do "$ADB" shell input keyevent "$k"; done
    ;;
  log)
    pid="$("$ADB" shell pidof "$PKG" | tr -d '\r')"
    if [ -n "${2:-}" ]; then "$ADB" logcat -d --pid="$pid" | grep -iE "$2"; else "$ADB" logcat -d --pid="$pid"; fi
    ;;
  *)
    sed -n '2,16p' "$0"
    ;;
esac
