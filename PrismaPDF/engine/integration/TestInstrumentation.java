package com.arakaki.prismapdf.test;
import android.app.*;import android.os.*;import android.content.*;import android.webkit.WebView;import java.io.*;import java.util.concurrent.*;import org.json.*;
/** Runs the actual production UI/bridge/engine in a disposable emulator installation. */
public final class TestInstrumentation extends Instrumentation {
 private Activity activity;private WebView web;
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 private String js(String script)throws Exception{CountDownLatch latch=new CountDownLatch(1);String[] value={null};runOnMainSync(()->web.evaluateJavascript(script,r->{value[0]=r;latch.countDown();}));if(!latch.await(20,TimeUnit.SECONDS))throw new IOException("WebView evaluation timeout");Object parsed=new JSONTokener(value[0]).nextValue();return parsed==JSONObject.NULL?null:String.valueOf(parsed);}
 private void waitJs(String expression,int seconds)throws Exception{long deadline=System.currentTimeMillis()+seconds*1000L;while(System.currentTimeMillis()<deadline){if("true".equals(js(expression)))return;Thread.sleep(250);}throw new IOException("Timed out: "+expression+" / "+js("JSON.stringify(window.nativeE2E||{})"));}
 private static boolean converterWindow(android.view.accessibility.AccessibilityNodeInfo node){if(node==null)return false;CharSequence text=node.getText();if(text!=null&&text.toString().contains("Convertendo Word para PDF"))return true;for(int i=0;i<node.getChildCount();i++)if(converterWindow(node.getChild(i)))return true;return false;}
 private static byte[] read(File file)throws Exception{try(InputStream in=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toByteArray();}}
 private static void remove(File file){File[] children=file.listFiles();if(children!=null)for(File f:children)remove(f);file.delete();}
 private byte[] asset(String name)throws Exception{try(InputStream in=getContext().getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toByteArray();}}
 @Override public void onStart(){JSONObject report=new JSONObject();int code=Activity.RESULT_CANCELED;try{
  if(Build.VERSION.SDK_INT==26){
   String token=java.util.UUID.randomUUID().toString();File job=new File(getTargetContext().getCacheDir(),"docx/"+token);if(!job.mkdirs())throw new IOException("Cannot create job");try(OutputStream out=new FileOutputStream(new File(job,"input.docx"))){out.write(asset("fixture.docx"));}
   getTargetContext().startActivity(new Intent().setClassName(getTargetContext().getPackageName(),"com.arakaki.prismapdf.DocxActivity").putExtra("job",token).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   File result=new File(job,"native-result.json");long deadline=System.currentTimeMillis()+120000L;JSONObject nativeReport=null;while(System.currentTimeMillis()<deadline){if(result.isFile())try{nativeReport=new JSONObject(new String(read(result),java.nio.charset.StandardCharsets.UTF_8));break;}catch(Exception ignored){}Thread.sleep(250);}
   if(nativeReport==null||!nativeReport.getBoolean("success"))throw new IOException(String.valueOf(nativeReport));
   try(OutputStream out=new FileOutputStream(new File(getTargetContext().getFilesDir(),"integration.pdf"))){out.write(read(new File(job,"output.pdf")));}
   if(new File(job,"input.docx").exists())throw new IOException("Input remains");remove(job);report.put("success",true);report.put("scope","Production native activity and network guard only; UI unverified on API26 image with WebView69");report.put("checks",new JSONObject().put("production_native_activity",true).put("network_guard_verified",nativeReport.getBoolean("networkGuardVerified")).put("original_input_copy_removed",true));report.put("temporary_jobs_removed",true);report.put("api",26);report.put("abi",Build.SUPPORTED_ABIS[0]);code=Activity.RESULT_OK;return;
  }
  activity=startActivitySync(new Intent().setClassName(getTargetContext().getPackageName(),"com.arakaki.prismapdf.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));java.lang.reflect.Field field=activity.getClass().getDeclaredField("web");field.setAccessible(true);web=(WebView)field.get(activity);
  waitJs("document.querySelectorAll('.tool').length===22 && !!window.PrismaDocxEngine?.available",40);
  String fixture=android.util.Base64.encodeToString(asset("fixture.docx"),android.util.Base64.NO_WRAP);
  js("window.nativeFixture="+JSONObject.quote(fixture)+";window.missingFontFixture="+JSONObject.quote(android.util.Base64.encodeToString(asset("missing-font.docx"),android.util.Base64.NO_WRAP))+";");js(new String(asset("test.js"),java.nio.charset.StandardCharsets.UTF_8));waitJs("!!window.nativeE2E?.waitingForCancel || !!window.nativeE2E?.done",180);
  if("true".equals(js("!!window.nativeE2E.waitingForCancel"))){boolean visible=false;for(int i=0;i<200;i++){if(converterWindow(getUiAutomation().getRootInActiveWindow())){visible=true;break;}Thread.sleep(50);}if(!visible)throw new IOException("Native converter window did not become visible for cancellation");sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);}
  waitJs("!!window.nativeE2E?.done",180);
  report=new JSONObject(js("JSON.stringify(nativeE2E.report)"));if(!report.getBoolean("success"))throw new IOException(report.toString());
  File root=new File(getTargetContext().getCacheDir(),"docx");String[] remains=root.list();if(remains!=null&&remains.length>0)throw new IOException("Temporary DOCX jobs remain");report.put("temporary_jobs_removed",true);report.put("api",Build.VERSION.SDK_INT);report.put("abi",Build.SUPPORTED_ABIS[0]);
  String encoded=js("nativeE2E.pdf");try(OutputStream out=new FileOutputStream(new File(getTargetContext().getFilesDir(),"integration.pdf"))){out.write(android.util.Base64.decode(encoded,0));}
  code=Activity.RESULT_OK;
 }catch(Throwable e){try{report.put("success",false);report.put("error",e.toString());}catch(Exception ignored){}}
 finally{try(OutputStream out=new FileOutputStream(new File(getTargetContext().getFilesDir(),"integration.json"))){out.write(report.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));}catch(Exception ignored){}Bundle result=new Bundle();result.putString("stream",report.toString());finish(code,result);}}
}
