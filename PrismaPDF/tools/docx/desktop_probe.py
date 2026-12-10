"""Synthetic desktop LibreOffice probe. NOT an Android conversion test."""
import hashlib,json,pathlib,re,subprocess,zipfile,os,sys
from docx import Document
from docx.enum.section import WD_SECTION_START,WD_ORIENT
from docx.shared import Inches,Pt
from docx.oxml import parse_xml
from docx.opc.part import Part
from docx.opc.packuri import PackURI
from docx.opc.constants import RELATIONSHIP_TYPE as RT
from PIL import Image,ImageDraw
OUT=pathlib.Path(os.environ.get('PRISMA_DOCX_FIXTURE_DIR','/tmp/prisma-docx-desktop'));OUT.mkdir(exist_ok=True)
image=Image.new('RGB',(180,80),'white');draw=ImageDraw.Draw(image);draw.rectangle((10,10,170,70),fill='#7c3aed');image.save(OUT/'logo.png')
doc=Document();sec=doc.sections[0];sec.top_margin=sec.bottom_margin=sec.left_margin=sec.right_margin=Inches(.75);doc.styles['Normal'].font.name='Liberation Serif';doc.styles['Normal'].font.size=Pt(11);doc.styles['Heading 1'].font.name='Liberation Serif';sec.header.paragraphs[0].text='HEADER_TEST';sec.footer.paragraphs[0].text='FOOTER_TEST'
doc.add_heading('PRISMA_DOCX_PG1',level=1);table=doc.add_table(rows=2,cols=2);table.style='Table Grid'
for cell,text in zip([c for row in table.rows for c in row.cells],['TABELA_A','TABELA_B','VALOR_10','VALOR_20']):cell.text=text
doc.add_picture(str(OUT/'logo.png'),width=Inches(1.2))
chart='''<c:chartSpace xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"><c:chart><c:autoTitleDeleted val="1"/><c:plotArea><c:layout/><c:barChart><c:barDir val="col"/><c:grouping val="clustered"/><c:ser><c:idx val="0"/><c:order val="0"/><c:tx><c:v>GRAFICO_NATIVO</c:v></c:tx><c:cat><c:strLit><c:ptCount val="2"/><c:pt idx="0"><c:v>CAT_A</c:v></c:pt><c:pt idx="1"><c:v>CAT_B</c:v></c:pt></c:strLit></c:cat><c:val><c:numLit><c:formatCode>General</c:formatCode><c:ptCount val="2"/><c:pt idx="0"><c:v>4</c:v></c:pt><c:pt idx="1"><c:v>8</c:v></c:pt></c:numLit></c:val></c:ser><c:axId val="100"/><c:axId val="200"/></c:barChart><c:catAx><c:axId val="100"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:axPos val="b"/><c:crossAx val="200"/><c:crosses val="autoZero"/></c:catAx><c:valAx><c:axId val="200"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:axPos val="l"/><c:numFmt formatCode="General" sourceLinked="0"/><c:crossAx val="100"/><c:crosses val="autoZero"/></c:valAx></c:plotArea><c:legend><c:legendPos val="b"/></c:legend><c:plotVisOnly val="1"/></c:chart></c:chartSpace>'''
part=Part(PackURI('/word/charts/chart1.xml'),'application/vnd.openxmlformats-officedocument.drawingml.chart+xml',chart.encode(),doc.part.package);rid=doc.part.relate_to(part,RT.CHART)
drawing=f'''<w:drawing xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><wp:inline><wp:extent cx="3657600" cy="1828800"/><wp:docPr id="5" name="Grafico nativo"/><a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/chart"><c:chart r:id="{rid}"/></a:graphicData></a:graphic></wp:inline></w:drawing>'''
doc.add_paragraph().add_run()._r.append(parse_xml(drawing));doc.add_page_break();doc.add_heading('PRISMA_DOCX_PG2',level=1);doc.add_paragraph('Texto e margens da segunda pagina.');last=doc.add_section(WD_SECTION_START.NEW_PAGE);last.orientation=WD_ORIENT.LANDSCAPE;last.page_width,last.page_height=sec.page_height,sec.page_width;doc.add_heading('PRISMA_DOCX_PG3',level=1);doc.add_paragraph('Ultima pagina em paisagem.')
# This fixture uses installed fonts everywhere; a separate fixture tests refusal.
for part in doc.part.package.parts:
 if part.partname.endswith('.xml') and hasattr(part,'_element'):
  for node in part._element.iter():
   if node.tag.endswith('}rFonts'):
    for key in list(node.attrib):
     if key.endswith('Theme'):del node.attrib[key]
     elif key.rsplit('}',1)[-1] in ['ascii','hAnsi','eastAsia','cs']:node.attrib[key]='Liberation Serif'
source=OUT/'fixture.docx';doc.save(source)
with zipfile.ZipFile(source) as z:parts={name:z.read(name) for name in z.namelist()}
for name in parts:
 if name.endswith('.xml'):parts[name]=parts[name].replace(b'typeface="Calibri"',b'typeface="Liberation Serif"').replace(b'typeface="Cambria"',b'typeface="Liberation Serif"')
with zipfile.ZipFile(source,'w',zipfile.ZIP_DEFLATED) as z:
 for name,data in parts.items():z.writestr(name,data)
before=hashlib.sha256(source.read_bytes()).hexdigest()
if '--fixture-only' in sys.argv:
 print(str(source));raise SystemExit(0)
version=subprocess.check_output(['soffice','--version'],text=True).strip()
proc=subprocess.run(['soffice','-env:UserInstallation=file:///tmp/prisma-lo-docx-audit','--headless','--convert-to','pdf','--outdir',str(OUT),str(source)],capture_output=True,text=True,timeout=90);assert proc.returncode==0,(proc.stdout,proc.stderr);pdf=OUT/'fixture.pdf';assert pdf.is_file(),(proc.stdout,proc.stderr)
text=subprocess.check_output(['pdftotext','-layout',str(pdf),'-'],text=True);info=subprocess.check_output(['pdfinfo','-f','1','-l','3','-box',str(pdf)],text=True);pages=re.split(r'\f',text);assert 'Pages:           3' in info,info
checks={}
for i in range(3):checks['page_'+str(i+1)+'_marker']=f'PRISMA_DOCX_PG{i+1}' in pages[i]
checks['table_values']=all(x in pages[0] for x in ['TABELA_A','TABELA_B','VALOR_10','VALOR_20']);checks['chart_categories']='CAT_A' in pages[0] and 'CAT_B' in pages[0];checks['headers_footers']=all('HEADER_TEST' in p and 'FOOTER_TEST' in p for p in pages[:3]);sizes=re.findall(r'Page\s+\d+ size:\s+([\d.]+) x ([\d.]+)',info);checks['portrait_landscape']=len(sizes)==3 and float(sizes[0][0])<float(sizes[0][1]) and float(sizes[2][0])>float(sizes[2][1]);checks['original_unchanged']=before==hashlib.sha256(source.read_bytes()).hexdigest()
images=subprocess.check_output(['pdfimages','-list',str(pdf)],text=True);checks['embedded_image']=len(images.strip().splitlines())>=3
subprocess.run(['pdftoppm','-f','1','-singlefile','-scale-to','1000','-png',str(pdf),str(OUT/'page1')],check=True,capture_output=True)
report=dict(scope='Linux desktop only; not Android',engine=version,source_sha256=before,pdf_sha256=hashlib.sha256(pdf.read_bytes()).hexdigest(),checks=checks,not_verified=['Android JNI/ABI/API26','Gráficos OLE incorporados','Comparação com renderização Microsoft Word','Fontes ausentes/substituídas','Margens em comparação visual de referência','Atualização assinada original'],conversion_stdout=proc.stdout)
(OUT/'report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n');assert all(checks.values()),report;print(json.dumps(report,ensure_ascii=False,indent=2))
