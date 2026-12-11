"""CI-only signing through an ephemeral RSA/AES handoff; no plaintext key in Git."""
import base64,hashlib,json,os,pathlib,re,subprocess,sys,time,zipfile
from cryptography.hazmat.primitives import hashes,serialization
from cryptography.hazmat.primitives.asymmetric import rsa,padding
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
REPO='cristianoarakaki-cpu/Arakaki';ROOT=pathlib.Path('PrismaPDFNext');WORK=pathlib.Path(os.environ['RUNNER_TEMP'])/'prisma-next-publish';WORK.mkdir(exist_ok=True);WORK.chmod(0o700)
def gh(*args):
 r=subprocess.run(['gh',*args],capture_output=True)
 if r.returncode:raise RuntimeError('GitHub operation failed: '+args[0])
 return r.stdout
def api(path):return json.loads(gh('api','repos/'+REPO+'/'+path))
def info():return json.loads((ROOT/'config.json').read_text()),json.loads((ROOT/'release-request.json').read_text())
def prepare():
 config,request=info();run=api('actions/runs/'+str(request['buildRun']));assert run['conclusion']=='success' and run['head_sha']==request['sourceCommit'] and run['name']=='Prisma PDF Novo - compilar e testar'
 for i in range(4):gh('run','download',str(request['buildRun']),'--repo',REPO,'--name',f'Prisma-Next-Part-{i}','--dir',str(WORK/'parts'))
 gh('run','download',str(request['buildRun']),'--repo',REPO,'--name','Prisma-Next-Build-Evidence','--dir',str(WORK/'parts'))
 parts=json.loads(next((WORK/'parts').rglob('parts.json')).read_text());data=bytearray()
 for i,item in enumerate(parts):
  assert item['name']==f'candidate.part{i:03d}';body=(WORK/'parts'/item['name']).read_bytes();assert len(body)==item['size'] and hashlib.sha256(body).hexdigest()==item['sha256'];data.extend(body)
 proof=json.loads(next((WORK/'parts').rglob('candidate-evidence.json')).read_text());assert hashlib.sha256(data).hexdigest()==proof['sha256'] and proof['packageName']==config['packageName'] and proof['unsigned'] and not proof['debuggable'];(WORK/'unsigned.apk').write_bytes(data)
 # Download the currently installed-channel release for a real in-place upgrade test.
 previous_file=api('contents/'+config['channelPath']+'?ref=main');previous=json.loads(base64.b64decode(previous_file['content']));assert previous['packageName']==config['packageName'] and previous['versionCode']<config['versionCode'] and previous['certificateSha256']==(ROOT/'signing/certificate.sha256').read_text().strip()
 gh('release','download',config['tagPrefix']+previous['versionName'],'--repo',REPO,'--pattern','Prisma-PDF.apk','--dir',str(WORK/'previous'));assert hashlib.sha256((WORK/'previous/Prisma-PDF.apk').read_bytes()).hexdigest()==previous['sha256'];(WORK/'previous-release.json').write_text(json.dumps(previous))
 key=rsa.generate_private_key(public_exponent=65537,key_size=3072);private=WORK/'ephemeral-private.pem';private.write_bytes(key.private_bytes(serialization.Encoding.PEM,serialization.PrivateFormat.PKCS8,serialization.NoEncryption()));private.chmod(0o600)
 public=key.public_key().public_bytes(serialization.Encoding.PEM,serialization.PublicFormat.SubjectPublicKeyInfo).decode();handshake=dict(runId=int(os.environ['GITHUB_RUN_ID']),packageName=config['packageName'],certificateSha256=(ROOT/'signing/certificate.sha256').read_text().strip(),sourceCommit=request['sourceCommit'],unsignedSha256=proof['sha256'],publicKey=public)
 (WORK/'handshake.json').write_text(json.dumps(handshake,indent=2)+'\n');print('Candidate verified; ephemeral public handshake ready.')
def receive():
 config,request=info();runId=os.environ['GITHUB_RUN_ID'];path='PrismaPDFNext/signing/handoff/'+runId+'.json';payload=None
 for i in range(90):
  r=subprocess.run(['gh','api','repos/'+REPO+'/contents/'+path+'?ref='+config['sourceBranch']],capture_output=True)
  if r.returncode==0:payload=json.loads(base64.b64decode(json.loads(r.stdout)['content']));break
  time.sleep(10)
 if payload is None:raise RuntimeError('No encrypted signing handoff received; no release was published.')
 handshake=json.loads((WORK/'handshake.json').read_text());assert payload['runId']==int(runId) and payload['publicKeySha256']==hashlib.sha256(handshake['publicKey'].encode()).hexdigest()
 private=serialization.load_pem_private_key((WORK/'ephemeral-private.pem').read_bytes(),password=None);aes=private.decrypt(base64.b64decode(payload['wrappedKey']),padding.OAEP(mgf=padding.MGF1(hashes.SHA256()),algorithm=hashes.SHA256(),label=None));plain=AESGCM(aes).decrypt(base64.b64decode(payload['nonce']),base64.b64decode(payload['ciphertext']),str(runId).encode());state=json.loads(plain);assert state['runId']==int(runId) and state['packageName']==config['packageName'] and state['unsignedSha256']==handshake['unsignedSha256'];p12=WORK/'signing.p12';p12.write_bytes(base64.b64decode(state['keystore']));p12.chmod(0o600)
 env=os.environ.copy();env['PRISMA_NEXT_PASSWORD']=state['password'];bt=pathlib.Path(os.environ['ANDROID_HOME'])/'build-tools/35.0.0';apk=WORK/'Prisma-PDF.apk'
 result=subprocess.run(['keytool','-exportcert','-keystore',str(p12),'-alias',state['alias'],'-storepass:env','PRISMA_NEXT_PASSWORD'],env=env,capture_output=True);assert result.returncode==0 and hashlib.sha256(result.stdout).hexdigest()==handshake['certificateSha256'],'Wrong new-edition signing key'
 for cmd in [[str(bt/'apksigner'),'sign','--ks',str(p12),'--ks-key-alias',state['alias'],'--ks-pass','env:PRISMA_NEXT_PASSWORD','--key-pass','env:PRISMA_NEXT_PASSWORD','--out',str(apk),str(WORK/'unsigned.apk')],[str(bt/'zipalign'),'-c','4',str(apk)]]:
  r=subprocess.run(cmd,env=env,capture_output=True);assert r.returncode==0,'Signing or alignment failed'
 signature=subprocess.check_output([str(bt/'apksigner'),'verify','--verbose','--print-certs',str(apk)],text=True);certs=set(re.findall(r'certificate SHA-256 digest:\s*([a-f0-9]+)',signature));assert certs=={handshake['certificateSha256']}
 badging=subprocess.check_output([str(bt/'aapt'),'dump','badging',str(apk)],text=True);match=re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'",badging);assert match and match[1]==config['packageName'] and int(match[2])==config['versionCode'] and match[3]==config['versionName'];assert "application-debuggable" not in badging
 (WORK/'signing-state.json').write_text(json.dumps(dict(alias=state['alias'],password=state['password'])));(WORK/'signing-state.json').chmod(0o600)
 tag=config['tagPrefix']+config['versionName'];release=dict(packageName=config['packageName'],versionName=config['versionName'],versionCode=config['versionCode'],downloadAvailable=True,downloadUrl=f'https://github.com/{REPO}/releases/download/{tag}/Prisma-PDF.apk',sha256=hashlib.sha256(apk.read_bytes()).hexdigest(),certificateSha256=handshake['certificateSha256'],notes=config['notes']);(WORK/'update.json').write_text(json.dumps(release,ensure_ascii=False,indent=2)+'\n');(WORK/'SHA256SUMS.txt').write_text(release['sha256']+'  Prisma-PDF.apk\n');(WORK/'notes.txt').write_text(config['notes']+'\n\nEsta versão mantém o pacote e a assinatura da edição 1.15.0, preservando biblioteca e configurações ao atualizar. A instalação pede confirmação no Android.\n')
 (WORK/'signing-evidence.json').write_text(json.dumps(dict(**release,bytes=apk.stat().st_size,signature_verified=True,alignment_verified=True,source_build=request['buildRun']),indent=2)+'\n');print('New identity and signed APK verified; key values are not logged.')
def publish():
 config,request=info();release=json.loads((WORK/'update.json').read_text());tag=config['tagPrefix']+config['versionName'];apk=WORK/'Prisma-PDF.apk'
 existing=subprocess.run(['gh','release','view',tag,'--repo',REPO,'--json','isDraft'],capture_output=True)
 if existing.returncode==0:raise RuntimeError('Release tag already exists; refusing to replace assets')
 gh('release','create',tag,str(apk),str(WORK/'update.json'),str(WORK/'SHA256SUMS.txt'),'--repo',REPO,'--target',os.environ['GITHUB_SHA'],'--title',config['applicationLabel']+' '+config['versionName'],'--notes-file',str(WORK/'notes.txt'),'--latest=false','--draft')
 gh('release','download',tag,'--repo',REPO,'--pattern','Prisma-PDF.apk','--dir',str(WORK/'remote-draft'));assert hashlib.sha256((WORK/'remote-draft/Prisma-PDF.apk').read_bytes()).hexdigest()==release['sha256']
 gh('release','edit',tag,'--repo',REPO,'--draft=false','--latest=false');gh('release','download',tag,'--repo',REPO,'--pattern','Prisma-PDF.apk','--dir',str(WORK/'remote-public'));assert hashlib.sha256((WORK/'remote-public/Prisma-PDF.apk').read_bytes()).hexdigest()==release['sha256']
 # Activate ONLY the independent channel AFTER the published asset is downloaded/verified.
 path=config['channelPath'];r=subprocess.run(['gh','api','repos/'+REPO+'/contents/'+path+'?ref=main'],capture_output=True);body=dict(message='Atualizar canal Prisma PDF '+config['versionName'],branch='main',content=base64.b64encode((WORK/'update.json').read_bytes()).decode())
 if r.returncode and b'HTTP 404' not in r.stderr:raise RuntimeError('Could not inspect independent channel')
 if r.returncode==0:
  current=json.loads(r.stdout);old=json.loads(base64.b64decode(current['content']));assert old['packageName']==release['packageName'] and old['versionCode']<release['versionCode'];body['sha']=current['sha']
 payload=WORK/'channel-request.json';payload.write_text(json.dumps(body));gh('api','--method','PUT','repos/'+REPO+'/contents/'+path,'--input',str(payload));(WORK/'published-evidence.json').write_text(json.dumps(dict(release=release,published_download_verified=True,independent_channel_updated=True,old_channel_modified=False),indent=2)+'\n');print('Public release download verified; independent update channel activated.')
if __name__=='__main__':{'prepare':prepare,'receive':receive,'publish':publish}[sys.argv[1]]()
