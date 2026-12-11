"""Synthetic Calc print-layout fixture: no user documents or remote resources."""
from pathlib import Path
import sys,zipfile,io
from openpyxl import Workbook
from openpyxl.styles import Font,PatternFill,Border,Side
from openpyxl.chart import BarChart,Reference
from openpyxl.worksheet.page import PageMargins
from openpyxl.worksheet.table import Table,TableStyleInfo
from openpyxl.drawing.image import Image
from PIL import Image as PILImage

def create(path):
 wb=Workbook();wb.remove(wb.active);wb._fonts[0]=Font(name='Liberation Serif',sz=11)
 for n in range(1,4):
  ws=wb.create_sheet('Sheet_'+str(n));ws['A1']='PRISMA_XLSX_PG'+str(n);ws['A2']='Category';ws['B2']='Amount';ws['A3']='CATEGORY_A';ws['B3']=10;ws['A4']='CATEGORY_B';ws['B4']=20;ws['A6']='SUM_RESULT';ws['B6']='=SUM(B3:B4)'
  for row in ws.iter_rows(min_row=1,max_row=22,min_col=1,max_col=9):
   for c in row:c.font=Font(name='Liberation Serif',sz=11);c.border=Border(bottom=Side(style='thin',color='CCCCCC'))
  ws.column_dimensions['A'].width=25
  for col in 'BCDEFGHI':ws.column_dimensions[col].width=10
  ws.row_dimensions[1].height=28;ws['A1'].font=Font(name='Liberation Serif',sz=16,b=True);ws.merge_cells('A1:I1')
  table=Table(displayName='Table'+str(n),ref='A2:B4');table.tableStyleInfo=TableStyleInfo(name='TableStyleMedium9',showRowStripes=True);ws.add_table(table)
  if n==1:
   chart=BarChart();chart.add_data(Reference(ws,min_col=2,min_row=2,max_row=4),titles_from_data=True);chart.set_categories(Reference(ws,min_col=1,min_row=3,max_row=4));chart.width=12;chart.height=6;chart.legend=None;ws.add_chart(chart,'A9')
  if n==2:
   image=io.BytesIO();PILImage.new('RGB',(180,80),'#6b52c9').save(image,format='PNG');image.seek(0);ws.add_image(Image(image),'A9')
  ws.print_area='A1:I22';ws.page_setup.orientation='landscape' if n==3 else 'portrait';ws.page_setup.paperSize=ws.PAPERSIZE_A4;ws.page_setup.fitToWidth=1;ws.page_setup.fitToHeight=1;ws.sheet_properties.pageSetUpPr.fitToPage=True
  ws.page_margins=PageMargins(left=.3,right=.3,top=.5,bottom=.5,header=.2,footer=.2)
  ws.oddHeader.center.text='HEADER_XLSX';ws.oddFooter.center.text='FOOTER_XLSX'
  for part in [ws.oddHeader.center,ws.oddFooter.center]:part.font='Liberation Serif,Regular';part.size=9
  ws['A30']='OUTSIDE_PRINT_AREA_MUST_NOT_APPEAR'
  ws['A30'].font=Font(name='Liberation Serif',sz=11)
 wb.save(path)
 source=Path(path).read_bytes()
 with zipfile.ZipFile(io.BytesIO(source)) as z,zipfile.ZipFile(path,'w',zipfile.ZIP_DEFLATED) as out:
  for name in z.namelist():
   b=z.read(name)
   if name.endswith('.xml'):b=b.replace(b'Calibri',b'Liberation Serif').replace(b'Cambria',b'Liberation Serif')
   out.writestr(name,b)
if __name__=='__main__':create(Path(sys.argv[1]))
