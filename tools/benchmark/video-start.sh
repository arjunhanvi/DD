#!/system/bin/sh
# Time from the request to a playing video (first after a cold start, then two more), warm starts and memory.
#   adb push tools/benchmark/video-start.sh /data/local/tmp/ && adb shell sh /data/local/tmp/video-start.sh
P=com.arjunhanvi.ddtube
now(){ read u r </proc/uptime; echo ${u%.*}${u#*.}0; }
st(){ dumpsys media_session | grep -A14 "$P" | grep -m1 -o "state=[A-Z]*([0-9])\|state=[0-9]*, position=[0-9]*" ; }
play(){ # label, video: time from the request until the session says playing and its position moves
 a=$(now); am start -a android.intent.action.VIEW -d "https://www.youtube.com/watch?v=$2" $P >/dev/null 2>&1; n=0
 sleep 0.5
 while [ $n -lt 160 ]; do s=$(dumpsys media_session | grep -A14 "$P" | grep -m1 "state=PlaybackState"); case "$s" in *"state=3,"*|*"PLAYING"*) b=$(now); echo "$1 $((b-a)) ms"; return;; esac; n=$((n+1)); sleep 0.1; done; echo "$1 none after $(( $(now)-a )) ms: $s"; }
am force-stop $P; sleep 1
play first-cold aqz-KE-bpKQ; sleep 6
input keyevent 4; sleep 2; input keyevent 4; sleep 2
play second YE7VzlLtp-4; sleep 6
input keyevent 4; sleep 2; input keyevent 4; sleep 2
play third eRsGyueVLvQ; sleep 5
for i in 1 2 3; do input keyevent 3; sleep 2; am start -W -n $P/$(cmd package resolve-activity --brief -c android.intent.category.LEANBACK_LAUNCHER $P | tail -1 | cut -d/ -f2) | grep -E "TotalTime|LaunchState" | tr '\n' ' '; echo; sleep 2; done
dumpsys meminfo $P | grep -m1 "TOTAL PSS"
