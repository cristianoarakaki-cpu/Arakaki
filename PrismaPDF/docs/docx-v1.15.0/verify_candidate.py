"""Inspect the actual unsigned Android artifact without an Android SDK."""
import hashlib,json,pathlib,struct,sys,zipfile
apk=pathlib.Path(sys.argv[1]);data=apk.read_bytes()
def manifest(xml):
 strings=[];p=8;result={}
 while p<len(xml):
  kind,head,size=struct.unpack_from('<HHI',xml,p)
  if size<8 or p+size>len(xml):raise ValueError('AXML chunk invalid')
  if kind==1:
   count=struct.unpack_from('<I',xml,p+8)[0];flags,start=struct.unpack_from('<II',xml,p+16)
   for i in range(count):
    pos=p+start+struct.unpack_from('<I',xml,p+head+4*i)[0]
    if flags&0x100:
     for _ in range(2):
      length=xml[pos];pos+=1
      if length&0x80:length=((length&0x7f)<<8)|xml[pos];pos+=1
     strings.append(xml[pos:pos+length].decode('utf-8'))
    else:
     length=struct.unpack_from('<H',xml,pos)[0];pos+=2
     if length&0x8000:length=((length&0x7fff)<<16)|struct.unpack_from('<H',xml,pos)[0];pos+=2
     strings.append(xml[pos:pos+length*2].decode('utf-16le'))
  elif kind==0x102:
   name=struct.unpack_from('<I',xml,p+20)[0];attr_start,attr_size,count=struct.unpack_from('<HHH',xml,p+24)
   tag=strings[name];attrs={}
   for i in range(count):
    a=p+16+attr_start+i*attr_size;_,key,raw=struct.unpack_from('<III',xml,a);typ=xml[a+15];value=struct.unpack_from('<I',xml,a+16)[0];attrs[strings[key]]=strings[raw] if raw!=0xffffffff else strings[value] if typ==3 else value
   if tag in ['manifest','uses-sdk','application']:result[tag]=attrs
   if tag=='activity':result.setdefault('activities',[]).append(attrs)
  p+=size
 return result
with zipfile.ZipFile(apk) as z:
 assert z.testzip() is None
 parsed=manifest(z.read('AndroidManifest.xml'));m=parsed['manifest'];assert m['package']=='com.arakaki.prismapdf' and m['versionCode']==18 and m['versionName']=='1.15.0'
 assert parsed['uses-sdk']['minSdkVersion']==26
 for name in ['app.js','index.html','flow.js','style.css','docx-core.js','word-pages.js','docx-native.js']:
  assert z.read('assets/'+name)==pathlib.Path('PrismaPDF/assets',name).read_bytes(),name
 assert 'assets/THIRD-PARTY-NOTICES.txt' in z.namelist()
 assert parsed['application'].get('debuggable',0)==0
 activity=next(a for a in parsed['activities'] if a['name']=='.DocxActivity')
 assert activity['process']==':docx' and activity['exported']==0
 assert len(data)<=150*1024*1024
 inventory=json.loads(pathlib.Path('PrismaPDF/build/engine/engine-inventory.json').read_text())
 assert inventory['abi']=='arm64-v8a'
 for item in inventory['files']:
  assert hashlib.sha256(z.read(item['path'])).hexdigest()==item['sha256'],item['path']
 assert z.read('lib/arm64-v8a/libprisma-offline.so')==pathlib.Path('PrismaPDF/build/engine/libprisma-offline.so').read_bytes()
 for name in ['COPYING.MPL','COPYING.LGPL','COPYING','NOTICE','license.xml','PRISMA-NOTICE.txt']:
  assert z.getinfo('assets/legal/libreoffice/'+name).file_size>100

 assert not any(n.startswith('META-INF/') and n.endswith(('.RSA','.DSA','.EC','.SF')) for n in z.namelist())
 assert b'APK Sig Block 42' not in data
report=dict(packageName=m['package'],versionCode=m['versionCode'],versionName=m['versionName'],minSdk=26,sha256=hashlib.sha256(data).hexdigest(),size=len(data),zip_integrity=True,modified_assets_match=True,unsigned=True,installable_update=False,abi=inventory['abi'],engine_files_verified=len(inventory['files']),private_docx_process=True,debuggable=False,updater_size_limit_satisfied=True,engine_licenses_included=True)
print(json.dumps(report,indent=2))
