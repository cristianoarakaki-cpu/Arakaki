package com.arakaki.prismapdf;
import java.io.*;import android.system.*;import java.util.UUID;
/** Refresh only the engine symlink; Android can change nativeLibraryDir during an update. */
final class NativeLibraryLink {
 static void ensure(File data,String nativeDirectory)throws Exception{
  File target=new File(nativeDirectory).getCanonicalFile(),link=new File(data,"lib");if(!target.isDirectory())throw new IOException("Bibliotecas do conversor indisponíveis.");
  try{
   StructStat stat=Os.lstat(link.getAbsolutePath());
   if(!OsConstants.S_ISLNK(stat.st_mode)){if(link.getCanonicalFile().equals(target))return;throw new IOException("Caminho das bibliotecas ocupado por um arquivo ou diretório.");}
   String raw=Os.readlink(link.getAbsolutePath());File current=raw.startsWith("/")?new File(raw):new File(data,raw);if(current.getCanonicalFile().equals(target))return;
  }catch(ErrnoException e){if(e.errno!=OsConstants.ENOENT)throw e;}
  File pending=new File(data,".prisma-lib-"+UUID.randomUUID());try{Os.symlink(target.getAbsolutePath(),pending.getAbsolutePath());Os.rename(pending.getAbsolutePath(),link.getAbsolutePath());}finally{try{Os.unlink(pending.getAbsolutePath());}catch(ErrnoException e){if(e.errno!=OsConstants.ENOENT)throw e;}}
 }
}
