"""Fetch a pinned F-Droid engine for CI-only testing; no production distribution."""
import argparse,hashlib,json,pathlib,shutil,urllib.request,zipfile
HERE=pathlib.Path(__file__).resolve().parent
PACKS={
 'x86_64':dict(code=133,size=94637807,sha256='4c1162398ce8d96ff9dad91165945892f7f57428f3a59a08085d9dd39c125469'),
 'arm64-v8a':dict(code=135,size=87531289,sha256='e921bfb14170824572eb1e33643538803681226427948c245084f5e6356c3775')}
def main():
 p=argparse.ArgumentParser();p.add_argument('--abi',choices=PACKS,default='x86_64');p.add_argument('--work',type=pathlib.Path,required=True);p.add_argument('--apk',type=pathlib.Path);args=p.parse_args();args.work.mkdir(parents=True,exist_ok=True);meta=PACKS[args.abi];apk=args.apk or args.work/'upstream.apk'
 if not apk.exists():
  with urllib.request.urlopen('https://f-droid.org/repo/org.documentfoundation.libreoffice_'+str(meta['code'])+'.apk',timeout=120) as response,apk.open('wb') as out:shutil.copyfileobj(response,out)
 data=apk.read_bytes();assert len(data)==meta['size'] and hashlib.sha256(data).hexdigest()==meta['sha256'],'Upstream APK integrity mismatch'
 with zipfile.ZipFile(apk) as z:
  assert z.testzip() is None
  selected=[i for i in z.infolist() if (i.filename.startswith('assets/') and not i.filename.startswith('assets/dexopt/')) or i.filename.startswith('lib/'+args.abi+'/')]
  assert any(i.filename.endswith('/liblo-native-code.so') for i in selected)
  names={i.filename for i in selected};assert 'assets/program/bootstraprc' in names and 'assets/unpack/program/offapi.rdb' in names
  inventory=[dict(path=i.filename,size=i.file_size,sha256=hashlib.sha256(z.read(i)).hexdigest(),compression=i.compress_type) for i in selected]
 (args.work/'engine-inventory.json').write_text(json.dumps(dict(source='F-Droid LibreOffice Viewer 26.2.7.3',abi=args.abi,apk_sha256=meta['sha256'],version_code=meta['code'],internal_test_only=True,files=inventory),indent=2)+'\n')
 print(json.dumps(dict(abi=args.abi,verified=True,files=len(selected),uncompressedBytes=sum(i.file_size for i in selected))))
if __name__=='__main__':main()
