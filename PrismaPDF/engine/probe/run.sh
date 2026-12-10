#!/usr/bin/env bash
set -euo pipefail
WORK=${PRISMA_ENGINE_WORK:?Set PRISMA_ENGINE_WORK}
API=${PRISMA_ENGINE_API:?Set PRISMA_ENGINE_API}
PACKAGE=com.arakaki.prismapdf.engineprobe
export PATH="$ANDROID_HOME/platform-tools:$PATH"
test -x "$ANDROID_HOME/platform-tools/adb"
mkdir -p "$WORK/evidence"
EMULATOR="$ANDROID_HOME/emulator/emulator"
AVDMANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager"
echo no | "$AVDMANAGER" create avd --force -n prisma-engine -k "system-images;android-$API;google_apis;x86_64" -d pixel_2
"$EMULATOR" -avd prisma-engine -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -accel on -camera-back none -camera-front none > "$WORK/evidence/emulator.log" 2>&1 &
EMULATOR_PID=$!
trap 'adb logcat -d > "$WORK/evidence/logcat.txt" 2>&1 || true; kill "$EMULATOR_PID" 2>/dev/null || true' EXIT
timeout 90s adb wait-for-device
READY=0
for ((i=0;i<180;i++)); do
 if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = '1' ]; then READY=1; break; fi
 sleep 2
done
if [ "$READY" != '1' ]; then echo 'Android emulator did not boot' >&2; exit 1; fi
adb shell input keyevent 82
adb install -r "$WORK/engine-probe.apk"
adb shell am start -W -n "$PACKAGE/.EngineProbeActivity"
REPORTED=0
for ((i=0;i<120;i++)); do
 if adb exec-out run-as "$PACKAGE" cat files/result.json > "$WORK/evidence/result.json.part" 2>/dev/null; then
  mv "$WORK/evidence/result.json.part" "$WORK/evidence/result.json"
  REPORTED=1
  break
 fi
 sleep 2
done
if [ "$REPORTED" != '1' ]; then echo 'Native engine crashed or exceeded the test timeout' >&2; exit 1; fi
cat "$WORK/evidence/result.json"
"$WORK/fixture-python/bin/python" - "$WORK/evidence/result.json" <<'PY'
import json,pathlib,sys
r=json.loads(pathlib.Path(sys.argv[1]).read_text());assert r['success'],r;assert r['internetPermission'] is False and r['originalUnchanged'] is True
PY
adb exec-out run-as "$PACKAGE" cat files/result.pdf > "$WORK/evidence/result.pdf"
"$WORK/fixture-python/bin/python" "$(dirname "$0")/verify_pdf.py" "$WORK/evidence"
cp "$WORK/engine-inventory.json" "$WORK/evidence/engine-inventory.json"
