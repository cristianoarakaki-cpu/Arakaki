"""Verify real native Android conversion, separately from the production app."""
import hashlib,json,pathlib,sys
from pypdf import PdfReader
folder=pathlib.Path(sys.argv[1]);probe=json.loads((folder/'result.json').read_text());assert probe['success'] is True and probe['internetPermission'] is False and probe['originalUnchanged'] is True
assert probe['api'] in [26,35] and probe['abi']=='x86_64'
source=folder.parent/'fixture/fixture.docx';assert hashlib.sha256(source.read_bytes()).hexdigest()==probe['sourceSha256']
pdf=folder/'result.pdf';data=pdf.read_bytes();assert data.startswith(b'%PDF-');assert hashlib.sha256(data).hexdigest()==probe['pdfSha256'];reader=PdfReader(pdf);assert len(reader.pages)==3,len(reader.pages)
texts=[p.extract_text() or '' for p in reader.pages]
checks={f'page_marker_{i+1}':f'PRISMA_DOCX_PG{i+1}' in text for i,text in enumerate(texts)}
checks['table']=all(s in texts[0] for s in ['TABELA_A','TABELA_B','VALOR_10','VALOR_20']);checks['chart_categories']=all(s in texts[0] for s in ['CAT_A','CAT_B']);checks['header_footer']=all('HEADER_TEST' in t and 'FOOTER_TEST' in t for t in texts);checks['orientation']=float(reader.pages[0].mediabox.width)<float(reader.pages[0].mediabox.height) and float(reader.pages[2].mediabox.width)>float(reader.pages[2].mediabox.height)
def resolve(value):return value.get_object() if hasattr(value,'get_object') else value
fonts=set();image_count=0
for p in reader.pages:
 resources=p['/Resources'].get_object()
 for font in resolve(resources.get('/Font',{})).values():
  value=font.get_object().get('/BaseFont');fonts.add(str(value))
 for item in resolve(resources.get('/XObject',{})).values():
  if item.get_object().get('/Subtype')=='/Image':image_count+=1
checks['embedded_image']=image_count>=1;checks['explicit_font']=any('LiberationSerif' in f for f in fonts)
report=dict(scope='Real Android engine probe; not production Prisma integration or signed upgrade',api=probe['api'],abi=probe['abi'],checks=checks,pdf_fonts=sorted(fonts),no_internet_permission=True,source_unchanged=True,not_verified=['ARM64 device execution','OLE objects','Microsoft Word visual reference','Arbitrary missing fonts','Production isolated conversion service','Original signature upgrade'])
(folder/'verification.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,indent=2));assert all(checks.values()),checks
