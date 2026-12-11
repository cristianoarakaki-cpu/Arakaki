package com.arakaki.prismapdf;
import java.io.*;import java.util.*;import java.util.zip.*;import org.xmlpull.v1.XmlPullParser;
/** Second boundary validation before invoking a native parser. */
final class DocxValidation {
 static void check(File file)throws Exception{check(file,false);}
 static void check(File file,boolean spreadsheet)throws Exception{
  check(file,spreadsheet,false);
 }
 static boolean cachedWorkbook(File file)throws Exception{return check(file,true,true);}
 private static boolean check(File file,boolean spreadsheet,boolean allowCached)throws Exception{
  boolean cached=false;int count=0;long total=0;boolean document=false,types=false;Set<String> names=new HashSet<>();
  try(ZipFile zip=new ZipFile(file)){
   Enumeration<? extends ZipEntry> entries=zip.entries();while(entries.hasMoreElements()){
    ZipEntry entry=entries.nextElement();String name=entry.getName();if(++count>3000||name.startsWith("/")||name.contains("\\")||Arrays.asList(name.split("/")).contains("..")||!names.add(name))throw new IOException("Estrutura documento Office inválida.");long size=entry.getSize();if(size<0||size>Math.max(1048576L,entry.getCompressedSize()*200L))throw new IOException("documento Office com taxa de expansão anormal.");total+=size;if(name.toLowerCase(Locale.ROOT).contains("vbaproject"))throw new IOException("Documentos com macros não são aceitos.");if(name.equals(spreadsheet?"xl/workbook.xml":"word/document.xml"))document=true;if(name.equals("[Content_Types].xml"))types=true;
    if(name.endsWith(".rels")){if(size>2*1024*1024)throw new IOException("Relacionamentos documento Office muito grandes.");try(InputStream in=zip.getInputStream(entry)){XmlPullParser parser=android.util.Xml.newPullParser();parser.setInput(in,"UTF-8");int type;while((type=parser.nextToken())!=XmlPullParser.END_DOCUMENT){if(type==XmlPullParser.DOCDECL)throw new IOException("DTD não permitido.");if(type==XmlPullParser.START_TAG&&"Relationship".equals(parser.getName())){String mode=parser.getAttributeValue(null,"TargetMode"),target=parser.getAttributeValue(null,"Target"),kind=parser.getAttributeValue(null,"Type");if(allowCached&&name.matches("xl/externalLinks/_rels/externalLink[^/]*\\.xml\\.rels")&&kind!=null&&kind.endsWith("/externalLinkPath")&&target!=null&&!target.isEmpty())cached=true;else checkRelationship(zip,name,mode,target,kind);}}}}
   }
  }if(!document||!types)throw new IOException("O arquivo não é um documento Office válido.");return cached;
 }
 private static void checkRelationship(ZipFile zip,String relationship,String mode,String target,String kind)throws Exception{
  if(kind!=null&&kind.endsWith("/hyperlink"))return;
  if(target==null||target.isEmpty()||target.contains("\\")||"External".equalsIgnoreCase(mode))throw new IOException("O documento depende de conteúdo externo ou inválido.");
  java.net.URI uri=new java.net.URI(target);if(uri.isAbsolute()||uri.getRawAuthority()!=null||uri.getRawQuery()!=null)throw new IOException("O documento depende de conteúdo externo.");
  // OPC root-absolute targets refer to ZIP parts, never filesystem paths.
  int marker=relationship.lastIndexOf("_rels/");String base=marker<0?"":relationship.substring(0,marker);java.net.URI resolved=new java.net.URI("/"+base).resolve(uri).normalize();String path=resolved.getPath();
  if(path==null||!path.startsWith("/")||path.startsWith("/../")||zip.getEntry(path.substring(1))==null)throw new IOException("Relacionamento interno ausente ou inválido.");
 }

}
