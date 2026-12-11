package com.arakaki.prismapdf;
import java.io.*;import java.util.*;import java.util.zip.*;import org.xmlpull.v1.XmlPullParser;
/** Second boundary validation before invoking a native parser. */
final class DocxValidation {
 static void check(File file)throws Exception{check(file,false);}
 static void check(File file,boolean spreadsheet)throws Exception{
  int count=0;long total=0;boolean document=false,types=false;Set<String> names=new HashSet<>();
  try(ZipFile zip=new ZipFile(file)){
   Enumeration<? extends ZipEntry> entries=zip.entries();while(entries.hasMoreElements()){
    ZipEntry entry=entries.nextElement();String name=entry.getName();if(++count>3000||name.startsWith("/")||name.contains("\\")||Arrays.asList(name.split("/")).contains("..")||!names.add(name))throw new IOException("Estrutura documento Office inválida.");long size=entry.getSize();if(size<0||size>Math.max(1048576L,entry.getCompressedSize()*200L))throw new IOException("documento Office com taxa de expansão anormal.");total+=size;if(name.toLowerCase(Locale.ROOT).contains("vbaproject"))throw new IOException("Documentos com macros não são aceitos.");if(name.equals(spreadsheet?"xl/workbook.xml":"word/document.xml"))document=true;if(name.equals("[Content_Types].xml"))types=true;
    if(name.endsWith(".rels")){if(size>2*1024*1024)throw new IOException("Relacionamentos documento Office muito grandes.");try(InputStream in=zip.getInputStream(entry)){XmlPullParser parser=android.util.Xml.newPullParser();parser.setInput(in,"UTF-8");int type;while((type=parser.nextToken())!=XmlPullParser.END_DOCUMENT){if(type==XmlPullParser.DOCDECL)throw new IOException("DTD não permitido.");if(type==XmlPullParser.START_TAG&&"Relationship".equals(parser.getName())){String mode=parser.getAttributeValue(null,"TargetMode"),target=parser.getAttributeValue(null,"Target"),kind=parser.getAttributeValue(null,"Type");boolean external="External".equalsIgnoreCase(mode)||(target!=null&&(target.startsWith("/")||target.matches("^[A-Za-z][A-Za-z0-9+.-]*:.*")));if(external&&(kind==null||!kind.endsWith("/hyperlink")))throw new IOException("O documento Office depende de conteúdo externo. Incorpore esse conteúdo no documento antes de converter.");}}}}
   }
  }if(!document||!types)throw new IOException("O arquivo não é um documento Office válido.");
 }
}
