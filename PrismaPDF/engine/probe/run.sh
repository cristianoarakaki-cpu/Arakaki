#!/usr/bin/env bash
set -euo pipefail
WORK=${PRISMA_ENGINE_WORK:?Set PRISMA_ENGINE_WORK}
API=${PRISMA_ENGINE_API:?Set PRISMA_ENGINE_API}
PACKAGE=com.arakaki.prismapdf.engineprobe
export PATH="$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_AVD_HOME="$WORK/avd"
export ANDROID_USER_HOME="$WORK/android-user"
mkdir -p "$ANDROID_AVD_HOME" "$ANDROID_USER_HOME"
test -x "$ANDROID_HOME/platform-tools/adb"
mkdir -p "$WORK/evidence"
cp "$WORK/engine-inventory.json" "$WORK/evidence/engine-inventory.json"
cp "$WORK/permissions.txt" "$WORK/evidence/permissions.txt"
echo "Starting emulator API $API"
EMULATOR="$ANDROID_HOME/emulator/emulator"
AVDMANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager"
echo no | "$AVDMANAGER" create avd --force -n prisma-engine -k "system-images;android-$API;google_apis;x86_64" -d pixel_2 --path "$ANDROID_AVD_HOME/prisma-engine.avd"
python3 - "$ANDROID_AVD_HOME" "$API" <<'PY_AVD'
import pathlib,sys
root=pathlib.Path(sys.argv[1]);folder=root/'prisma-engine.avd';assert(folder/'config.ini').is_file()
(root/'prisma-engine.ini').write_text('avd.ini.encoding=UTF-8\npath='+str(folder)+'\ntarget=android-'+sys.argv[2]+'\n')
PY_AVD
"$EMULATOR" -list-avds > "$WORK/evidence/avds.txt"
python3 - "$WORK/evidence/avds.txt" <<'PY_AVD_CHECK'
import pathlib,sys
assert 'prisma-engine' in pathlib.Path(sys.argv[1]).read_text().splitlines(),'Emulator cannot see AVD'
PY_AVD_CHECK
"$EMULATOR" -avd prisma-engine -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -accel on -camera-back none -camera-front none > "$WORK/evidence/emulator.log" 2>&1 &
EMULATOR_PID=$!
trap 'timeout 20s adb logcat -d > "$WORK/evidence/logcat.txt" 2>&1 || true; kill "$EMULATOR_PID" 2>/dev/null || true' EXIT
timeout 90s adb wait-for-device
echo "Android device connected"
READY=0
for ((i=0;i<180;i++)); do
 if [ "$(timeout 8s adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = '1' ]; then READY=1; break; fi
 if ! kill -0 "$EMULATOR_PID" 2>/dev/null; then echo "Emulator exited during boot" >&2; exit 1; fi
 sleep 2
done
if [ "$READY" != '1' ]; then echo 'Android emulator did not boot' >&2; exit 1; fi
echo "Android boot complete"
timeout 15s adb shell input keyevent 82
timeout 15s adb shell settings put global verifier_verify_adb_installs 0
timeout 15s adb shell settings put global package_verifier_enable 0
echo "Installing pinned native probe"
timeout 180s adb install --no-streaming -r "$WORK/engine-probe.apk"
echo "Starting native DOCX conversion"
timeout 60s adb shell am start -W -n "$PACKAGE/.EngineProbeActivity"
REPORTED=0
for ((i=0;i<120;i++)); do
 if timeout 8s adb exec-out run-as "$PACKAGE" cat files/result.json > "$WORK/evidence/result.json.part" 2>/dev/null; then
  if python3 - "$WORK/evidence/result.json.part" <<'PY_REPORT'
import json,pathlib,sys
try:
 value=json.loads(pathlib.Path(sys.argv[1]).read_text())
 assert isinstance(value,dict) and isinstance(value.get('success'),bool)
except Exception:raise SystemExit(1)
PY_REPORT
  then
   mv "$WORK/evidence/result.json.part" "$WORK/evidence/result.json"
   REPORTED=1
   break
  fi
 fi
 if [ "$i" -ge 5 ] && [ -z "$(timeout 8s adb shell pidof "$PACKAGE" 2>/dev/null | tr -d '\r')" ]; then
  echo 'Native probe process exited before producing its report' >&2
  exit 1
 fi
 sleep 2
done
if [ "$REPORTED" != '1' ]; then echo 'Native engine crashed or exceeded the test timeout' >&2; exit 1; fi
cat "$WORK/evidence/result.json"
"$WORK/fixture-python/bin/python" - "$WORK/evidence/result.json" <<'PY'
import json,pathlib,sys
r=json.loads(pathlib.Path(sys.argv[1]).read_text());assert r['success'],r;assert r['internetPermission'] is False and r['originalUnchanged'] is True
PY
timeout 30s adb exec-out run-as "$PACKAGE" cat files/result.pdf > "$WORK/evidence/result.pdf"
"$WORK/fixture-python/bin/python" "$(dirname "$0")/verify_pdf.py" "$WORK/evidence"
cp "$WORK/engine-inventory.json" "$WORK/evidence/engine-inventory.json"
