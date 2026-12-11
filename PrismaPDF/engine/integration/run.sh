#!/usr/bin/env bash
set -euo pipefail
WORK=${PRISMA_ENGINE_WORK:?Set PRISMA_ENGINE_WORK}
API=${PRISMA_ENGINE_API:?Set PRISMA_ENGINE_API}
PACKAGE=com.arakaki.prismapdf
export PATH="$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_AVD_HOME="$WORK/avd"
export ANDROID_USER_HOME="$WORK/android-user"
mkdir -p "$ANDROID_AVD_HOME" "$ANDROID_USER_HOME"
test -x "$ANDROID_HOME/platform-tools/adb"
mkdir -p "$WORK/evidence"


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
"$EMULATOR" -avd prisma-engine -memory 4096 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -accel on -camera-back none -camera-front none > "$WORK/evidence/emulator.log" 2>&1 &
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
INSTALL_BEFORE=${PRISMA_PREVIOUS_APK:-$WORK/app-test-only.apk}
timeout 180s adb install --no-streaming -r "$INSTALL_BEFORE"
timeout 60s adb install --no-streaming -r "$WORK/instrumentation.apk"
timeout 120s adb shell am instrument -w -e seedUpgrade true com.arakaki.prismapdf.test/.TestInstrumentation > "$WORK/evidence/upgrade-seed.txt" 2>&1
python3 - "$WORK/evidence/upgrade-seed.txt" <<'PY_SEED'
import pathlib,sys,json,re
s=pathlib.Path(sys.argv[1]).read_text();rows=re.findall(r'\{"success":(?:true|false),[^\n]+',s);assert rows and json.loads(rows[-1])['success'],s
PY_SEED
timeout 180s adb install --no-streaming -r "$WORK/app-test-only.apk"
timeout 420s adb shell am instrument -w com.arakaki.prismapdf.test/.TestInstrumentation > "$WORK/evidence/instrumentation.txt" 2>&1
cat "$WORK/evidence/instrumentation.txt"
timeout 20s adb exec-out run-as "$PACKAGE" cat files/integration.json > "$WORK/evidence/integration.json"
python3 - "$WORK/evidence/integration.json" <<'PY_CHECK'
import json,pathlib,sys
r=json.loads(pathlib.Path(sys.argv[1]).read_text());assert r['success'],r;assert all(r['checks'].values()),r;assert r['temporary_jobs_removed'],r
PY_CHECK
timeout 20s adb exec-out run-as "$PACKAGE" cat files/integration.pdf > "$WORK/evidence/integration.pdf"
"$WORK/fixture-python/bin/python" - "$WORK/evidence/integration.pdf" <<'PY_PDF'
import sys
from pypdf import PdfReader
r=PdfReader(sys.argv[1]);assert len(r.pages)==3
for i,p in enumerate(r.pages):assert 'PRISMA_DOCX_PG'+str(i+1) in p.extract_text()
assert r.pages[2].mediabox.width>r.pages[2].mediabox.height
PY_PDF

timeout 20s adb exec-out run-as "$PACKAGE" cat files/excel-integration.pdf > "$WORK/evidence/excel-integration.pdf"
"$WORK/fixture-python/bin/python" - "$WORK/evidence/excel-integration.pdf" <<'PY_EXCEL'
import sys
from pypdf import PdfReader
r=PdfReader(sys.argv[1]);assert len(r.pages)==3
for i,p in enumerate(r.pages):
 t=p.extract_text();assert 'PRISMA_XLSX_PG'+str(i+1) in t,(i,t);assert 'HEADER_XLSX' in t;assert 'FOOTER_XLSX' in t
 assert (p.mediabox.width>p.mediabox.height)==(i==2)
t=r.pages[0].extract_text();assert 'SUM_RESULT' in t and '30' in t and 'CATEGORY_A' in t and 'CATEGORY_B' in t,t
print('Real Calc PDF: three sheets, print areas, formula, table, headers and mixed orientation verified.')
PY_EXCEL
