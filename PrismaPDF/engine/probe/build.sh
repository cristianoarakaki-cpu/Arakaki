#!/usr/bin/env bash
set -euo pipefail
BASE=$(cd "$(dirname "$0")" && pwd)
WORK=${PRISMA_ENGINE_WORK:?Set PRISMA_ENGINE_WORK outside the repository}
SDK=${ANDROID_HOME:?Android SDK required}
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
mkdir -p "$WORK/classes" "$WORK/dex"
python3 "$BASE/prepare.py" --work "$WORK"
python3 -m venv "$WORK/fixture-python"
"$WORK/fixture-python/bin/pip" -q install 'python-docx==1.2.0' 'Pillow==12.0.0' 'pypdf==6.1.1'
PRISMA_DOCX_FIXTURE_DIR="$WORK/fixture" "$WORK/fixture-python/bin/python" "$BASE/../../tools/docx/desktop_probe.py" --fixture-only
find "$BASE/src" -name '*.java' -print > "$WORK/sources.txt"
javac --release 8 -encoding UTF-8 -classpath "$PLATFORM" -d "$WORK/classes" @"$WORK/sources.txt"
find "$WORK/classes" -name '*.class' -print > "$WORK/classes-list.txt"
mapfile -t CLASSES < "$WORK/classes-list.txt"
"$BT/d8" --lib "$PLATFORM" --min-api 26 --output "$WORK/dex" "${CLASSES[@]}"
"$BT/aapt2" link --manifest "$BASE/AndroidManifest.xml" -I "$PLATFORM" --min-sdk-version 26 --target-sdk-version 35 -o "$WORK/probe-raw.apk"
python3 - "$WORK" <<'PY'
import pathlib,sys,zipfile
w=pathlib.Path(sys.argv[1]);inventory=__import__('json').loads((w/'engine-inventory.json').read_text())
with zipfile.ZipFile(w/'upstream.apk') as source,zipfile.ZipFile(w/'probe-raw.apk','a') as out:
 for item in inventory['files']:
  info=source.getinfo(item['path']);out.writestr(info,source.read(item['path']))
 out.write(w/'dex/classes.dex','classes.dex',compress_type=zipfile.ZIP_DEFLATED)
 out.write(w/'fixture/fixture.docx','assets/fixture.docx',compress_type=zipfile.ZIP_STORED)
PY
"$BT/zipalign" -p -f 4 "$WORK/probe-raw.apk" "$WORK/probe-aligned.apk"
# Ephemeral CI-only certificate for a DIFFERENT package. Never used for Prisma's production APK.
keytool -genkeypair -keystore "$WORK/probe-test.p12" -storetype PKCS12 -alias probe -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 2 -dname 'CN=Prisma temporary engine test' -noprompt
"$BT/apksigner" sign --ks "$WORK/probe-test.p12" --ks-key-alias probe --ks-pass pass:android --key-pass pass:android --out "$WORK/engine-probe.apk" "$WORK/probe-aligned.apk"
"$BT/apksigner" verify "$WORK/engine-probe.apk"
"$BT/aapt" dump permissions "$WORK/engine-probe.apk" > "$WORK/permissions.txt"
python3 - "$WORK/permissions.txt" <<'PY_CHECK'
import pathlib,sys
assert 'android.permission.INTERNET' not in pathlib.Path(sys.argv[1]).read_text(),'Engine probe must not have INTERNET permission'
print('Manifest check: no INTERNET permission')
PY_CHECK
