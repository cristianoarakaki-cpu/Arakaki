package com.arakaki.prismapdf;
import android.content.*;import android.net.Uri;import android.util.Base64;import java.io.*;import java.util.UUID;
/** File-backed export. Only individual IPC chunks are bounded; document size is not. */
final class ExportBridge {
 private final MainActivity activity;private String token,name,mime;private boolean sharing;private File file;
 ExportBridge(MainActivity a){activity=a;}
 synchronized String begin(String filename,String type,boolean share){if(token!=null||!activity.saving.compareAndSet(false,true))return "";try{File root=new File(activity.getCacheDir(),"exports");if(!root.isDirectory()&&!root.mkdirs())throw new IOException();token=UUID.randomUUID().toString();name=MainActivity.safeName(filename);mime=type==null?"application/octet-stream":type;sharing=share;file=new File(root,token+"-"+name);if(!file.createNewFile())throw new IOException();return token;}catch(Exception e){clear(true);activity.notice("Não foi possível preparar o arquivo. Confira o espaço disponível.");return "";}}
 synchronized boolean append(String id,String encoded){if(!valid(id)||encoded==null||encoded.length()>350000)return false;try{byte[] bytes=Base64.decode(encoded,Base64.NO_WRAP);try(OutputStream out=new FileOutputStream(file,true)){out.write(bytes);}return true;}catch(Exception e){clear(true);return false;}}
 synchronized long size(String id){return valid(id)?file.length():-1;}
 synchronized boolean finish(String id){if(!valid(id))return false;final File ready=file;final String filename=name,type=mime;final boolean share=sharing;token=null;file=null;name=null;mime=null;
 activity.runOnUiThread(()->{try{if(activity.isFinishing()||activity.isDestroyed())throw new IOException();if(share){Uri uri=Uri.parse("content://"+activity.getPackageName()+".files/"+Uri.encode(ready.getName()));Intent i=new Intent(Intent.ACTION_SEND);i.setType(type);i.putExtra(Intent.EXTRA_STREAM,uri);i.setClipData(ClipData.newRawUri("Documento",uri));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);activity.startActivity(Intent.createChooser(i,"Compartilhar documento"));activity.saving.set(false);}else{activity.pendingSaveFile=ready;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(type);i.putExtra(Intent.EXTRA_TITLE,filename);activity.startActivityForResult(i,11);}}catch(Exception e){ready.delete();activity.pendingSaveFile=null;activity.saving.set(false);activity.notice("Não foi possível abrir o salvamento ou compartilhamento.");}});return true;}
 synchronized void abort(String id){if(valid(id))clear(true);}
 synchronized void destroy(){if(token!=null)clear(true);}
 private boolean valid(String id){return token!=null&&token.equals(id)&&file!=null;}
 private void clear(boolean remove){if(remove&&file!=null)file.delete();token=null;file=null;name=null;mime=null;activity.saving.set(false);}
}
