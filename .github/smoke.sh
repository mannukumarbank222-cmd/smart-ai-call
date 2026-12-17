#!/bin/bash
# SmartAI emulator test: screens open without a crash, then a simulated incoming call (adb emu gsm call) with
# "AI answers" on while the app is closed. Results in smoke-out/ (screenshots, events.txt, call_states.txt, logcat).
set -x
OUT=smoke-out; mkdir -p $OUT
PKG=com.smartai.call
T() { timeout "$@"; }
shot() { T 20 adb exec-out screencap -p > $OUT/$1.png; }
FAIL=0
T 120 adb wait-for-device
SDK=$(adb shell getprop ro.build.version.sdk | tr -d '\r'); echo "API $SDK" | tee $OUT/api.txt
T 300 adb install -r -g app/build/outputs/apk/debug/app-debug.apk || { echo "### INSTALL FAILED"; exit 1; }
adb logcat -c; (adb logcat -v time > $OUT/logcat.txt 2>&1 &)
alive() { adb shell pidof $PKG >/dev/null 2>&1; }
crashed() { grep -q "FATAL EXCEPTION" $OUT/logcat.txt && grep -A3 "FATAL EXCEPTION" $OUT/logcat.txt | grep -q "$PKG"; }

# ---- UI walk ----
T 30 adb shell am start -W -n $PKG/.MainActivity; sleep 5; shot 01_home
python3 .github/tap.py "आप" exact || FAIL=1; sleep 3; shot 02_you
python3 .github/tap.py "AI से कॉल उठवाएँ" exact || FAIL=1; sleep 3; shot 03_ai_answer
adb shell input keyevent 4; sleep 2
python3 .github/tap.py "व्यक्तिगत जानकारी" exact || FAIL=1; sleep 3; shot 04_personal
adb shell input keyevent 4; sleep 2
python3 .github/tap.py "साइलेंट मोड" exact || FAIL=1; sleep 3; shot 05_silent
adb shell input keyevent 4; sleep 2
T 30 adb shell am start -W -n $PKG/.MainActivity; sleep 3
python3 .github/tap.py "सहायक" exact || FAIL=1; sleep 3; shot 06_quick_sheet
adb shell input keyevent 4; sleep 2
adb shell input swipe 300 200 30 200 300; sleep 2; shot 07_carousel_swipe
T 10 adb shell input keyevent 4; sleep 1
if crashed; then echo "### APP CRASHED DURING UI WALK"; FAIL=1; fi

# ---- AI answers a call while the app is closed ----
T 10 adb shell am force-stop $PKG
cat > /tmp/p.xml <<'X'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="aiAnswer" value="true" />
    <int name="aiDelay" value="3" />
    <boolean name="aiOnlyUnknown" value="true" />
    <boolean name="aiHangUp" value="true" />
    <string name="aiMode">sms</string>
    <boolean name="hi" value="true" />
    <string name="userName">Mannu Kumar</string>
</map>
X
adb push /tmp/p.xml /data/local/tmp/p.xml; adb shell chmod 644 /data/local/tmp/p.xml
adb shell "run-as $PKG mkdir -p shared_prefs"; adb shell "run-as $PKG cp /data/local/tmp/p.xml shared_prefs/MainActivity.xml"
adb shell "run-as $PKG cat shared_prefs/MainActivity.xml" | tee $OUT/prefs_before.xml
# open the app once (a force-stopped app gets no broadcasts until it is opened), then leave it in the background
T 30 adb shell am start -W -n $PKG/.MainActivity; sleep 4; shot 07b_home_ai_on
adb shell input keyevent 3; sleep 2
T 10 adb shell am kill $PKG; sleep 2   # like Android freeing memory: process gone, app not "stopped"
echo "process alive after kill: $(adb shell pidof $PKG)" | tee $OUT/process.txt
state() { adb shell dumpsys telephony.registry | grep -m1 "mCallState" | tr -d '\r '; }
NUM=9876500011
T 10 adb emu gsm call $NUM
for s in $(seq 1 20); do
  echo "t=${s}s $(state)" >> $OUT/call_states.txt; [ $s = 7 ] && shot 08_during_call; sleep 1
done
cat $OUT/call_states.txt
T 10 adb emu gsm cancel $NUM || true
sleep 3
adb shell "run-as $PKG cat shared_prefs/MainActivity.xml" > $OUT/prefs_after.xml
python3 - $OUT <<'PY'
import re,sys,html
x=open(sys.argv[1]+"/prefs_after.xml",encoding="utf-8",errors="ignore").read()
m=re.search(r'name="answerEventsV9">(.*?)</string>',x,re.S)
ev=html.unescape(m.group(1)) if m else "NO EVENTS"
open(sys.argv[1]+"/events.txt","w").write(ev); print(ev)
PY
grep -q "AI: end call requested" $OUT/events.txt && echo "RESULT: call declined by AI" || { echo "### AI DID NOT DECLINE THE CALL"; FAIL=1; }
grep -q "AI: SMS sent" $OUT/events.txt && echo "RESULT: SMS sent" || { echo "### SMS NOT SENT"; FAIL=1; }
grep -q "mCallState=2" $OUT/call_states.txt && echo "NOTE: call was answered (should not be in SMS mode)"
tail -1 $OUT/call_states.txt | grep -q "mCallState=0" && echo "RESULT: line free again" || echo "NOTE: call still active at end"
adb shell content query --uri content://sms/sent --projection address:body > $OUT/sms_sent.txt 2>&1; cat $OUT/sms_sent.txt | head -5
tail -5 $OUT/call_states.txt
if crashed; then echo "### APP CRASHED"; grep -A15 "FATAL EXCEPTION" $OUT/logcat.txt | head -40; FAIL=1; fi
grep -E "smartai|AndroidRuntime" $OUT/logcat.txt | tail -40
exit $FAIL
