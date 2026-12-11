package com.arakaki.prismapdf;
import java.io.*;import java.util.*;import java.util.zip.*;import org.xmlpull.v1.*;
/** Print-only private snapshot. External workbook links are removed, never followed. */
final class ExcelSnapshot {
 static void create(File source,File target)throws Exception{
  try(ZipFile zip=new ZipFile(source);ZipOutputStream out=new ZipOutputStream(new FileOutputStream(target))){
   Enumeration<? extends ZipEntry> entries=zip.entries();while(entries.hasMoreElements()){
    ZipEntry entry=entries.nextElement();String name=entry.getName();if(name.startsWith("xl/externalLinks/")||name.equals("xl/calcChain.xml"))continue;
    out.putNextEntry(new ZipEntry(name));try(InputStream in=zip.getInputStream(entry)){
     if(name.equals("xl/workbook.xml")||name.equals("[Content_Types].xml")||name.equals("xl/_rels/workbook.xml.rels")||name.matches("xl/worksheets/[^/]+\\.xml"))rewrite(name,in,out);else{byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
    }out.closeEntry();
   }
  }catch(Exception e){target.delete();throw e;}
 }
 private static void rewrite(String part,InputStream in,OutputStream stream)throws Exception{
  XmlPullParser p=android.util.Xml.newPullParser();p.setInput(in,"UTF-8");XmlSerializer out=android.util.Xml.newSerializer();out.setOutput(stream,"UTF-8");out.startDocument("UTF-8",null);int skip=0,cell=0,value=0;boolean formula=false,cached=false,text=false;String cellType="";
  for(int event=p.nextToken();event!=XmlPullParser.END_DOCUMENT;event=p.nextToken()){
   if(event==XmlPullParser.DOCDECL)throw new IOException("DTD não permitido.");
   if(skip>0){if(event==XmlPullParser.END_TAG&&p.getDepth()==skip)skip=0;continue;}
   if(event==XmlPullParser.START_TAG){String name=p.getName(),ns=p.getNamespace();boolean sheet=part.startsWith("xl/worksheets/");
    if(sheet&&"c".equals(name)){cell=p.getDepth();formula=false;cached=false;text=false;cellType=p.getAttributeValue(null,"t");}
    boolean drop=part.equals("xl/workbook.xml")&&"externalReferences".equals(name);
    String target=p.getAttributeValue(null,"PartName"),type=p.getAttributeValue(null,"Type");
    if(part.equals("[Content_Types].xml")&&"Override".equals(name)&&target!=null&&(target.startsWith("/xl/externalLinks/")||target.equals("/xl/calcChain.xml")))drop=true;
    if(part.equals("xl/_rels/workbook.xml.rels")&&"Relationship".equals(name)&&type!=null&&(type.endsWith("/externalLink")||type.endsWith("/calcChain")))drop=true;
    if(sheet&&cell>0&&"f".equals(name)){formula=true;drop=true;}
    if(drop){skip=p.getDepth();continue;}
    if(sheet&&cell>0&&"v".equals(name)){cached=true;value=p.getDepth();}
    for(int i=p.getNamespaceCount(p.getDepth()-1);i<p.getNamespaceCount(p.getDepth());i++)out.setPrefix(p.getNamespacePrefix(i)==null?"":p.getNamespacePrefix(i),p.getNamespaceUri(i));
    out.startTag(ns,name);for(int i=0;i<p.getAttributeCount();i++)out.attribute(p.getAttributeNamespace(i),p.getAttributeName(i),p.getAttributeValue(i));
   }else if(event==XmlPullParser.END_TAG){
    if(cell==p.getDepth()&&"c".equals(p.getName())){if(formula&&(!cached||(!text&&!"str".equals(cellType))))throw new IOException("A planilha tem vínculos externos sem valores salvos. Abra no Excel, calcule e salve antes de converter.");cell=0;}
    if(value==p.getDepth())value=0;out.endTag(p.getNamespace(),p.getName());
   }else if(event==XmlPullParser.TEXT||event==XmlPullParser.CDSECT||event==XmlPullParser.IGNORABLE_WHITESPACE||event==XmlPullParser.ENTITY_REF){String s=p.getText();if(s!=null){out.text(s);if(value>0&&!s.trim().isEmpty())text=true;}}
  }out.endDocument();out.flush();
 }
}
