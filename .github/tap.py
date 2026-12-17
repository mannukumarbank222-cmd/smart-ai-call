# Tap the first UI node whose text or content-desc equals / contains the given label (uiautomator dump on host).
import re, subprocess, sys, time
label, exact = sys.argv[1], len(sys.argv) > 2
for attempt in range(6):
    subprocess.run("timeout 20 adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1", shell=True)
    xml = subprocess.run("timeout 20 adb exec-out cat /sdcard/u.xml", shell=True, capture_output=True).stdout.decode("utf-8", "ignore")
    for node in re.findall(r"<node [^>]*>", xml):
        t = (re.search(r' text="([^"]*)"', node) or [None, ""])[1]
        d = (re.search(r' content-desc="([^"]*)"', node) or [None, ""])[1]
        ok = (t == label or d == label) if exact else (label in t or label in d)
        if ok:
            x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node).groups())
            subprocess.run(f"adb shell input tap {(x1+x2)//2} {(y1+y2)//2}", shell=True)
            print("tapped", label); sys.exit(0)
    subprocess.run('adb shell input swipe 540 1700 540 700 400', shell=True) if attempt>=1 else None
    time.sleep(2)
print("NOT FOUND", label); sys.exit(1)
