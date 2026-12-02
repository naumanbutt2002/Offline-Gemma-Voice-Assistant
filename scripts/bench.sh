#!/usr/bin/env bash
# Helpers for collecting the numbers in BENCHMARKS.md from a connected device.
#
#   scripts/bench.sh device             phone model, chipset, RAM, Android version
#   scripts/bench.sh permissions <apk>  list the APK's permissions (must not include INTERNET)
#   scripts/bench.sh push <model.gguf>  copy a model to the app's adb-push folder
#   scripts/bench.sh mem [seconds]      sample the app's PSS every second, print the peak (MB = 10^6 bytes)
#   scripts/bench.sh cold-start         force-stop, relaunch and print the app's "model ready" log line
#
# Generation speed (TTFT, tok/s) is shown under every reply in the app and logged with tag OfflineLLM.
set -euo pipefail

PKG=io.github.naumanbutt2002.offlineassistant
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"

cmd="${1:-}"
shift || true

case "$cmd" in
  device)
    for p in ro.product.manufacturer ro.product.model ro.soc.manufacturer ro.soc.model \
             ro.board.platform ro.build.version.release ro.build.version.sdk ro.product.cpu.abi; do
      printf '%-28s %s\n' "$p" "$(adb shell getprop "$p" | tr -d '\r')"
    done
    adb shell cat /proc/meminfo | grep -E 'MemTotal|MemAvailable'
    echo "CPU max freqs (kHz):"
    adb shell 'for c in /sys/devices/system/cpu/cpu[0-9]*; do echo "$(basename $c) $(cat $c/cpufreq/cpuinfo_max_freq 2>/dev/null)"; done'
    ;;

  permissions)
    apk="${1:?usage: bench.sh permissions <apk>}"
    aapt="$(ls -d "$SDK"/build-tools/*/ | sort -V | tail -1)aapt"
    "$aapt" dump permissions "$apk"
    if "$aapt" dump permissions "$apk" | grep -q 'android.permission.INTERNET'; then
      echo "FAIL: INTERNET permission present" >&2; exit 1
    fi
    echo "OK: no INTERNET permission"
    ;;

  push)
    model="${1:?usage: bench.sh push <model.gguf>}"
    dir="/sdcard/Android/data/$PKG/files/models"
    adb shell mkdir -p "$dir"
    adb push "$model" "$dir/"
    ;;

  mem)
    secs="${1:-60}"
    peak=0
    echo "Sampling PSS of $PKG for ${secs}s (Ctrl-C to stop early)..."
    trap 'echo "peak PSS: $((peak * 1024 / 1000000)) MB"; exit 0' INT
    for _ in $(seq "$secs"); do
      kb="$(adb shell dumpsys meminfo "$PKG" | awk '/TOTAL PSS:/ {print $3; exit} /^ *TOTAL / {print $2; exit}' | tr -d '\r')"
      kb="${kb:-0}"
      (( kb > peak )) && peak=$kb
      printf '%s  PSS %5d MB  (peak %5d MB)\n' "$(date +%T)" "$((kb * 1024 / 1000000))" "$((peak * 1024 / 1000000))"
      sleep 1
    done
    echo "peak PSS: $((peak * 1024 / 1000000)) MB"
    ;;

  cold-start)
    adb shell am force-stop "$PKG"
    adb logcat -c
    adb shell am start -W -n "$PKG/.MainActivity" | grep -E 'TotalTime|WaitTime' || true
    echo "Waiting for the model to load (logcat tag OfflineLLM)..."
    timeout 120 adb logcat -s OfflineLLM:I | grep -m1 -iE 'loaded|ready' || echo "no load line within 120 s"
    ;;

  *)
    sed -n '2,10p' "$0"
    exit 1
    ;;
esac
