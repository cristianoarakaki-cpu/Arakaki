#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../../.." && pwd)
cd "$ROOT"
WORK=${PRISMA_ENGINE_WORK:?}
BT="$ANDROID_HOME/build-tools/35.0.0"
PLATFORM="$ANDROID_HOME/platforms/android-35/android.jar"
PRISMA_INTEGRATION_TEST=1 PRISMA_DOCX_ABI=x86_64 bash PrismaPDF/build.sh verify
mkdir -p "$WORK/test-classes" "$WORK/test-dex" "$WORK/test-assets" "$WORK/evidence"
python3 -m venv "$WORK/fixture-python"
"$WORK/fixture-python/bin/pip" -q install python-docx==1.2.0 Pillow==12.0.0 pypdf==6.1.1 openpyxl==3.1.5
PRISMA_DOCX_FIXTURE_DIR="$WORK/fixture" "$WORK/fixture-python/bin/python" PrismaPDF/tools/docx/desktop_probe.py --fixture-only
cp "$WORK/fixture/fixture.docx" "$WORK/test-assets/fixture.docx"
"$WORK/fixture-python/bin/python" PrismaPDF/tools/docx/excel_fixture.py "$WORK/test-assets/fixture.xlsx"
python3 - "$WORK/test-assets" <<'PY_FONT'
import pathlib,sys,zipfile
p=pathlib.Path(sys.argv[1])
with zipfile.ZipFile(p/'fixture.docx') as source,zipfile.ZipFile(p/'missing-font.docx','w',zipfile.ZIP_DEFLATED) as out:
 for name in source.namelist():
  data=source.read(name)
  if name.endswith('.xml'):data=data.replace(b'Liberation Serif',b'PRISMA_MISSING_FONT_2026')
  out.writestr(name,data)
PY_FONT
cp PrismaPDF/engine/integration/test.js "$WORK/test-assets/test.js"
cp PrismaPDF/engine/integration/large-fixtures.js "$WORK/test-assets/large-fixtures.js"
javac --release 8 -classpath "$PLATFORM" -d "$WORK/test-classes" PrismaPDF/engine/integration/TestInstrumentation.java
"$BT/d8" --lib "$PLATFORM" --min-api 26 --output "$WORK/test-dex" "$WORK/test-classes/com/arakaki/prismapdf/test/TestInstrumentation.class"
"$BT/aapt2" link --manifest PrismaPDF/engine/integration/AndroidManifest.xml -I "$PLATFORM" -A "$WORK/test-assets" -o "$WORK/test-raw.apk"
python3 - "$WORK" <<'PY'
import pathlib,zipfile,sys
w=pathlib.Path(sys.argv[1])
with zipfile.ZipFile(w/'test-raw.apk','a') as z:
 for p in (w/'test-dex').glob('*.dex'):z.write(p,p.name)
PY
keytool -genkeypair -keystore "$WORK/test-only.p12" -storepass android -keypass android -alias test-only -keyalg RSA -keysize 2048 -validity 2 -dname 'CN=Disposable Prisma emulator integration' -noprompt
"$BT/zipalign" -p -f 4 "$WORK/test-raw.apk" "$WORK/test-aligned.apk"
"$BT/apksigner" sign --ks "$WORK/test-only.p12" --ks-pass pass:android --key-pass pass:android --out "$WORK/instrumentation.apk" "$WORK/test-aligned.apk"
"$BT/apksigner" sign --ks "$WORK/test-only.p12" --ks-pass pass:android --key-pass pass:android --out "$WORK/app-test-only.apk" PrismaPDF/build/Prisma-PDF-VALIDACAO.apk.unsigned
cp PrismaPDF/build/engine/engine-inventory.json "$WORK/evidence/engine-inventory.json"
