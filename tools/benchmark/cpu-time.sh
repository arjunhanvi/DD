#!/system/bin/sh
# Processor time DDTube uses while starting and while paging through five pages (about 40 s).
# Clock time is useless on a busy PC, so this reads the time each thread really ran (schedstat, ns).
#   adb push tools/benchmark/cpu-time.sh /data/local/tmp/ && adb shell sh /data/local/tmp/cpu-time.sh
# Each "T name id ran waited" line is a running total: subtract the block ending in "END cold" from "END browse".
# MAIN is the UI thread. Needs <profileable android:shell="true"> only for the optional "9 rec" profile.
P=com.arjunhanvi.ddtube
s(){ cd /proc/$p/task || return; for t in *; do n=$(cat $t/comm 2>/dev/null | tr ' ' _); [ "$t" = "$p" ] && n=MAIN; echo "T $n $t $(cat $t/schedstat 2>/dev/null)"; done; echo END $1; cd /; }
g(){ dumpsys gfxinfo $P | grep -E '^Total frames|^Janky frames:|^95th percentile' | sed 's/^/G /'; dumpsys gfxinfo $P reset >/dev/null; }
am force-stop $P; sleep 1; am start -W -n $P/com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity | grep TotalTime; sleep ${1:-9}; p=$(pidof $P)
s cold; g >/dev/null
[ "$2" = rec ] && { simpleperf record --app $P -e cpu-clock -f 1000 -g --duration 25 -o /data/local/tmp/browse.data >/dev/null 2>&1 & sleep 1; }
input keyevent 21 21; sleep 0.5; for pg in 1 2 3 4 5; do input keyevent 20; sleep 2; input keyevent 22; sleep 0.4; for i in 1 2; do input keyevent 22 22 22 22; sleep 0.4; input keyevent 20; sleep 0.4; done; input keyevent 21 21 21 21 21 21 21 21 21; sleep 0.5; done
sleep 1; s browse; g; dumpsys meminfo $P | grep -E 'TOTAL PSS'; dumpsys activity exit-info $P | grep -c 'reason=6 (ANR)' | sed 's/^/ANRs /'
[ "$2" = rec ] && sleep 8; true
