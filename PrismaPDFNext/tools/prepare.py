"""Stage the validated Prisma source for a separate installation; never edit stable files."""
import argparse,json,pathlib,shutil,xml.etree.ElementTree as ET
p=argparse.ArgumentParser();p.add_argument('--output',type=pathlib.Path,required=True);args=p.parse_args()
repo=pathlib.Path(__file__).resolve().parents[2];config=json.loads((repo/'PrismaPDFNext/config.json').read_text());out=args.output.resolve();assert out!=repo and repo not in out.parents,'Stage outside the checkout'
out.mkdir(parents=True,exist_ok=True);target=out/'PrismaPDF';assert not target.exists(),'Use a fresh staging directory'
shutil.copytree(repo/'PrismaPDF',target,ignore=shutil.ignore_patterns('build','distribution','recovery','test-output','__pycache__','*.pyc'))
ns='{http://schemas.android.com/apk/res/android}';manifest=target/'AndroidManifest.xml';ET.register_namespace('android',ns[1:-1]);tree=ET.parse(manifest);root=tree.getroot();old=root.attrib['package'];root.set('package',config['packageName']);app=root.find('application');app.set(ns+'label',config['applicationLabel'])
for element in app:
 name=element.get(ns+'name')
 if name and name.startswith('.'):element.set(ns+'name',old+name)
 if element.tag=='provider':element.set(ns+'authorities',config['packageName']+'.files')
manifest.write_text(ET.tostring(root,encoding='unicode')+'\n')
version=dict(versionCode=config['versionCode'],versionName=config['versionName'],notes=config['notes']);(target/'version.json').write_text(json.dumps(version,ensure_ascii=False,indent=2)+'\n')
updater=target/'src/com/arakaki/prismapdf/UpdateManager.java';text=updater.read_text().replace('main/PrismaPDF/update.json','main/'+config['channelPath']).replace('releases/download/prisma-v','releases/download/'+config['tagPrefix']);updater.write_text(text)
# Runtime Java/JNI namespace remains unchanged; Android application ID is independent.
verify=target/'docs/docx-v1.15.0/verify_candidate.py';text=verify.read_text().replace("m['package']=='com.arakaki.prismapdf'","m['package']=='"+config['packageName']+"'").replace("a['name']=='.DocxActivity'","a['name']=='com.arakaki.prismapdf.DocxActivity'");text=text.replace("m['versionCode']==18", "m['versionCode']=="+str(config['versionCode'])).replace("m['versionName']=='1.15.0'", "m['versionName']=="+repr(config['versionName']));text=text.replace("assert parsed['application'].get('debuggable',0)==0", "assert parsed['application'].get('debuggable',0)==0 and parsed['application']['label']=="+repr(config['applicationLabel'])).replace("private_docx_process=True", "applicationLabel="+repr(config['applicationLabel'])+",private_docx_process=True");verify.write_text(text)
run=target/'engine/integration/run.sh';run.write_text(run.read_text().replace('PACKAGE=com.arakaki.prismapdf\n','PACKAGE='+config['packageName']+'\n'))
testmanifest=target/'engine/integration/AndroidManifest.xml';testmanifest.write_text(testmanifest.read_text().replace('android:targetPackage="com.arakaki.prismapdf"','android:targetPackage="'+config['packageName']+'"'))
shutil.copyfile(repo/'PrismaPDFNext/signing/certificate.sha256',target/'signing/certificate.sha256')
print('Staged independent package '+config['packageName']+' at '+str(out))
