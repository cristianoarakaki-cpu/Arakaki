"""Executed intake checks; these do not test Word rendering fidelity."""
import io,json,pathlib,subprocess,zipfile
ROOT=pathlib.Path(__file__).resolve().parents[1];TEMP=pathlib.Path('/tmp/prisma-docx-tests');TEMP.mkdir(exist_ok=True)
def docx(entries=None):
 b=io.BytesIO()
 with zipfile.ZipFile(b,'w',zipfile.ZIP_DEFLATED) as z:
  for name,content in (entries or {'[Content_Types].xml':'<Types/>','_rels/.rels':'<Relationships/>','word/document.xml':'<document/>'}).items():z.writestr(name,content)
 return b.getvalue()
valid=docx();(TEMP/'valid.docx').write_bytes(valid)
protected=bytearray(valid);offset=protected.find(b'PK\x01\x02');protected[6]|=1;protected[offset+8]|=1
cases=[('valid',valid,True),('truncated',valid[:-18],False),('fake',b'PK\x03\x04notdocx',False),('encrypted',bytes(protected),False),('ole-password',bytes.fromhex('d0cf11e0a1b11ae1')+bytes(32),False),('missing-parts',docx({'test.txt':'x'}),False),('traversal',docx({'[Content_Types].xml':'x','_rels/.rels':'x','word/document.xml':'x','../escape':'x'}),False),('macros',docx({'[Content_Types].xml':'x','_rels/.rels':'x','word/document.xml':'x','word/vbaProject.bin':'macro'}),False),('expanded-size',docx({'[Content_Types].xml':'x','_rels/.rels':'x','word/document.xml':'x'*2000000}),False),('trailing-garbage',valid+bytes(25*1048576),False)]
large=io.BytesIO()
with zipfile.ZipFile(large,'w',zipfile.ZIP_DEFLATED) as z:
 for name,data in {'[Content_Types].xml':'<Types/>','_rels/.rels':'<Relationships/>','word/document.xml':'<document/>'}.items():z.writestr(name,data)
 z.writestr('word/large.xml',bytes(26*1048576),compress_type=zipfile.ZIP_STORED)
cases.append(('valid-over-25mb',large.getvalue(),True))
results=[]
for name,data,expected in cases:
 path=TEMP/(name+'.docx');path.write_bytes(data)
 code="const c=require(process.argv[1]),fs=require('fs');try{c.validate(fs.readFileSync(process.argv[2]));console.log(JSON.stringify({accepted:true}))}catch(e){console.log(JSON.stringify({accepted:false,message:e.message}))}"
 result=subprocess.run(['node','-e',code,str(ROOT/'assets/docx-core.js'),str(path)],capture_output=True,text=True,check=True);actual=json.loads(result.stdout);assert actual['accepted']==expected,(name,actual);results.append(dict(test=name,passed=True,accepted=actual['accepted']))
(ROOT/'test-output').mkdir(exist_ok=True);(ROOT/'test-output/docx-container.json').write_text(json.dumps(results,indent=2)+'\n')
print(f'OK: {len(results)} verificações reais de entrada DOCX, incluindo arquivo válido acima de 25 MB; não equivalem a conversão Word.')

xlsx=docx({'[Content_Types].xml':'<Types/>','_rels/.rels':'<Relationships/>','xl/workbook.xml':'<workbook/>'})
for name,data,expected in [('xlsx-valid',xlsx,True),('xlsx-wrong-kind',valid,False),('xlsx-truncated',xlsx[:-10],False),('xlsx-encrypted',bytes(protected),False),('xlsx-legacy-xls',bytes.fromhex('d0cf11e0a1b11ae1')+bytes(32),False),('xlsx-macro',docx({'[Content_Types].xml':'x','_rels/.rels':'x','xl/workbook.xml':'x','xl/vbaProject.bin':'macro'}),False),('xlsx-traversal',docx({'[Content_Types].xml':'x','_rels/.rels':'x','xl/workbook.xml':'x','../bad':'x'}),False)]:
 path=TEMP/(name+'.xlsx');path.write_bytes(data)
 code="const c=require(process.argv[1]),fs=require('fs');try{c.validate(fs.readFileSync(process.argv[2]),'excel');console.log(JSON.stringify({accepted:true}))}catch(e){console.log(JSON.stringify({accepted:false,message:e.message}))}"
 actual=json.loads(subprocess.run(['node','-e',code,str(ROOT/'assets/docx-core.js'),str(path)],capture_output=True,text=True,check=True).stdout);assert actual['accepted']==expected,(name,actual);results.append(dict(test=name,passed=True,accepted=actual['accepted']))
(ROOT/'test-output/docx-container.json').write_text(json.dumps(results,indent=2)+'\n');print(f'OK: {len(results)} verificações de entrada Office (DOCX e XLSX).')
