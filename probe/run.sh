#!/usr/bin/env bash
set -x
adb install -r probe/app/build/outputs/apk/debug/app-debug.apk
run() {
  mode="$1"; df="$2"
  adb logcat -c
  adb shell am force-stop probe.webview
  adb shell am start -n probe.webview/.MainActivity --es mode "$mode" --ez debugfirst "$df"
  sleep 30
  adb logcat -d -v threadtime -s PROBE:* AndroidRuntime:* libc:* DEBUG:* crash_dump:* tombstoned:* chromium:* WebViewFactory:* ActivityManager:* > "log_${mode}_${df}.txt" 2>&1 || true
  echo "PID $(adb shell pidof probe.webview)" >> "log_${mode}_${df}.txt"
  adb logcat -d -b crash -v threadtime > "log_${mode}_${df}_crash.txt" 2>&1 || true
  adb shell ls -l /data/tombstones > "log_${mode}_${df}_tombstones.txt" 2>&1 || true
  adb shell am force-stop probe.webview
}
run plain false
run initonly false
run native false
run forname false
run webview false
run all false
run plain true
run all true
run preinit_all false
run preinit_native false
run preinit_forname false
