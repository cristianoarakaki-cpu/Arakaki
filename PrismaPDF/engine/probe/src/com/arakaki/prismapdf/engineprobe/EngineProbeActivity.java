package com.arakaki.prismapdf.engineprobe;

import android.app.Activity;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.system.Os;
import android.widget.TextView;
import java.io.*;
import java.security.MessageDigest;
import java.nio.ByteBuffer;
import org.json.JSONObject;
import org.libreoffice.kit.LibreOfficeKit;
import org.libreoffice.kit.Office;
import org.libreoffice.kit.Document;

/** CI-only app. Different package and ephemeral test certificate; never a Prisma update. */
public final class EngineProbeActivity extends Activity {
 private TextView view;
 @Override public void onCreate(Bundle state){super.onCreate(state);view=new TextView(this);view.setText("Testing local LibreOfficeKit…");setContentView(view);new Thread(this::probe,"engine-probe").start();}
 private void copyTree(String source,File target)throws IOException{
  String[] children=getAssets().list(source);
  if(children!=null&&children.length>0){if(!target.isDirectory()&&!target.mkdirs())throw new IOException("Cannot create asset directory");for(String child:children)copyTree(source+"/"+child,new File(target,child));return;}
  File parent=target.getParentFile();if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("Cannot create parent");
  try(InputStream in=getAssets().open(source);OutputStream out=new FileOutputStream(target)){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
 }
 private static byte[] read(File f)throws IOException{try(InputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1){if(out.size()+n>60*1024*1024)throw new IOException("Probe output too large");out.write(b,0,n);}return out.toByteArray();}}
 private static String hash(byte[] data)throws Exception{StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return s.toString();}
 private void probe(){JSONObject result=new JSONObject();Document doc=null;File input=new File(getFilesDir(),"fixture.docx"),output=new File(getFilesDir(),"result.pdf");try{
  boolean networkDenied=getPackageManager().checkPermission("android.permission.INTERNET",getPackageName())!=PackageManager.PERMISSION_GRANTED;
  if(!networkDenied)throw new SecurityException("Probe must not have INTERNET permission");
  result.put("internetPermission",false);result.put("api",android.os.Build.VERSION.SDK_INT);result.put("abi",android.os.Build.SUPPORTED_ABIS[0]);
  File dataDir=new File(getApplicationInfo().dataDir);copyTree("unpack",dataDir);
  File fontsConfig=new File(dataDir,"etc/fonts/fonts.conf");String config=new String(read(fontsConfig),java.nio.charset.StandardCharsets.UTF_8).replace("/data/data/org.documentfoundation.libreoffice",dataDir.getAbsolutePath());try(OutputStream out=new FileOutputStream(fontsConfig)){out.write(config.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
  File lib=new File(dataDir,"lib");if(!lib.exists())Os.symlink(getApplicationInfo().nativeLibraryDir,lib.getAbsolutePath());
  copyTree("fixture.docx",input);String before=hash(read(input));
  LibreOfficeKit.init(this);java.lang.reflect.Field initialized=LibreOfficeKit.class.getDeclaredField("initializeDone");initialized.setAccessible(true);if(!initialized.getBoolean(null))throw new IOException("LibreOfficeKit initialization returned false");ByteBuffer handle=LibreOfficeKit.getLibreOfficeKitHandle();if(handle==null)throw new IOException("LOKit handle unavailable");Office office=new Office(handle);
  doc=office.documentLoad(Uri.fromFile(input).toString());if(doc==null)throw new IOException("Document load failed: "+office.getError());
  if(doc.getDocumentType()!=Document.DOCTYPE_TEXT)throw new IOException("Expected Writer document");
  doc.initializeForRendering();String rectangles=doc.getPartPageRectangles();result.put("pageRectangles",rectangles==null?"":rectangles);
  doc.saveAs(Uri.fromFile(output).toString(),"pdf","");
  byte[] bytes=read(output);if(bytes.length<5||bytes[0]!='%'||bytes[1]!='P'||bytes[2]!='D'||bytes[3]!='F'||bytes[4]!='-')throw new IOException("Native PDF export did not produce PDF: "+office.getError());
  String after=hash(read(input));if(!before.equals(after))throw new IOException("DOCX original changed");
  result.put("originalUnchanged",true);result.put("sourceSha256",before);result.put("pdfSha256",hash(bytes));result.put("pdfBytes",bytes.length);result.put("success",true);
 }catch(Throwable e){try{result.put("success",false);result.put("error",e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage()));}catch(Exception ignored){}}
 finally{if(doc!=null)try{doc.destroy();}catch(Throwable ignored){}input.delete();try{File temp=new File(getFilesDir(),"result.json.part");try(OutputStream out=new FileOutputStream(temp)){out.write(result.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));}if(!temp.renameTo(new File(getFilesDir(),"result.json")))throw new IOException("Report rename failed");}catch(Exception ignored){}final String message=result.toString();runOnUiThread(()->view.setText(message));}}
}
