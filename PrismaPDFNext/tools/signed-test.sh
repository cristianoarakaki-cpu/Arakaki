#!/usr/bin/env bash
set -euo pipefail
WORK="$RUNNER_TEMP/prisma-next-publish"
STAGE="$RUNNER_TEMP/prisma-next-test"
python3 PrismaPDFNext/tools/prepare.py --output "$STAGE"
BT="$ANDROID_HOME/build-tools/35.0.0"
PLATFORM="$ANDROID_HOME/platforms/android-35/android.jar"
mkdir -p "$WORK/test-assets" "$WORK/test-classes" "$WORK/test-dex" "$WORK/fixture"
python3 -m venv "$WORK/test-python"
"$WORK/test-python/bin/pip" -q install python-docx==1.2.0 Pillow==12.0.0 pypdf==6.1.1 openpyxl==3.1.5
PRISMA_DOCX_FIXTURE_DIR="$WORK/fixture" "$WORK/test-python/bin/python" "$STAGE/PrismaPDF/tools/docx/desktop_probe.py" --fixture-only
cp "$WORK/fixture/fixture.docx" "$WORK/test-assets/fixture.docx"
"$WORK/test-python/bin/python" "$STAGE/PrismaPDF/tools/docx/excel_fixture.py" "$WORK/test-assets/fixture.xlsx"
cp "$STAGE/PrismaPDF/engine/integration/test.js" "$WORK/test-assets/test.js"
cp "$STAGE/PrismaPDF/engine/integration/large-fixtures.js" "$WORK/test-assets/large-fixtures.js"
python3 - "$WORK/test-assets" <<'PY'
import pathlib,sys,zipfile
p=pathlib.Path(sys.argv[1])
with zipfile.ZipFile(p/'fixture.docx') as source,zipfile.ZipFile(p/'missing-font.docx','w',zipfile.ZIP_DEFLATED) as out:
 for name in source.namelist():
  body=source.read(name)
  if name.endswith('.xml'):body=body.replace(b'Liberation Serif',b'PRISMA_MISSING_FONT_2026')
  out.writestr(name,body)
PY
javac --release 8 -classpath "$PLATFORM" -d "$WORK/test-classes" "$STAGE/PrismaPDF/engine/integration/TestInstrumentation.java"
"$BT/d8" --lib "$PLATFORM" --min-api 26 --output "$WORK/test-dex" "$WORK/test-classes/com/arakaki/prismapdf/test/TestInstrumentation.class"
"$BT/aapt2" link --manifest "$STAGE/PrismaPDF/engine/integration/AndroidManifest.xml" -I "$PLATFORM" -A "$WORK/test-assets" -o "$WORK/test-raw.apk"
python3 - "$WORK" <<'PY'
import pathlib,sys,zipfile,os,subprocess,json
w=pathlib.Path(sys.argv[1])
with zipfile.ZipFile(w/'test-raw.apk','a') as z:
 for p in (w/'test-dex').glob('*.dex'):z.write(p,p.name)
bt=pathlib.Path(os.environ['ANDROID_HOME'])/'build-tools/35.0.0';subprocess.run([str(bt/'zipalign'),'-p','-f','4',str(w/'test-raw.apk'),str(w/'test-aligned.apk')],check=True,capture_output=True);state=json.loads((w/'signing-state.json').read_text());env=os.environ.copy();env['PRISMA_NEXT_PASSWORD']=state['password'];r=subprocess.run([str(bt/'apksigner'),'sign','--ks',str(w/'signing.p12'),'--ks-key-alias',state['alias'],'--ks-pass','env:PRISMA_NEXT_PASSWORD','--key-pass','env:PRISMA_NEXT_PASSWORD','--out',str(w/'instrumentation.apk'),str(w/'test-aligned.apk')],env=env,capture_output=True);assert r.returncode==0
# Use the ACTUAL non-debuggable release APK, not a rebuilt test app.
import shutil;shutil.copyfile(w/'Prisma-PDF.apk',w/'app-test-only.apk')
run=pathlib.Path(os.environ['RUNNER_TEMP'])/'prisma-next-test/PrismaPDF/engine/integration/run.sh';text=run.read_text();text=text[:text.index('timeout 20s adb exec-out run-as')];(w/'run-signed.sh').write_text(text)
PY
python3 - "$WORK" <<'PY_PREVIOUS'
import pathlib,sys,json,subprocess,re,os
w=pathlib.Path(sys.argv[1]);proof=json.loads((w/'previous-release.json').read_text());bt=pathlib.Path(os.environ['ANDROID_HOME'])/'build-tools/35.0.0';apk=w/'previous/Prisma-PDF.apk';signature=subprocess.check_output([str(bt/'apksigner'),'verify','--print-certs',str(apk)],text=True);assert set(re.findall(r'certificate SHA-256 digest:\s*([a-f0-9]+)',signature))=={proof['certificateSha256']};(w/'evidence').mkdir(exist_ok=True);(w/'evidence/upgrade-source.json').write_text(json.dumps(proof,indent=2)+'\n')
PY_PREVIOUS
export PRISMA_PREVIOUS_APK="$WORK/previous/Prisma-PDF.apk"
export PRISMA_ENGINE_WORK="$WORK"
export PRISMA_ENGINE_API=35
bash "$WORK/run-signed.sh"
python3 - "$WORK" <<'PY'
import json,pathlib,re,sys
w=pathlib.Path(sys.argv[1]);text=(w/'evidence/instrumentation.txt').read_text();matches=re.findall(r'\{"success":(?:true|false),[^\n]+',text);assert matches,'Instrumentation did not report a result';report=json.loads(matches[-1]);assert report['success'] and all(report['checks'].values()) and report['temporary_jobs_removed'],report;(w/'evidence/signed-apk-functional-tests.json').write_text(json.dumps(report,indent=2)+'\n');print('Signed release APK passed native DOCX UI, missing fonts, cancellation, recovery and library tests.')
PY
