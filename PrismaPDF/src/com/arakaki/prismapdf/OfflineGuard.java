package com.arakaki.prismapdf;
import android.system.*;
import java.io.FileDescriptor;
final class OfflineGuard {
 static {System.loadLibrary("prisma-offline");}
 private static native boolean blockNetwork();
 static void enforce()throws Exception{
  if(!blockNetwork())throw new SecurityException("O dispositivo não permitiu bloquear a rede do conversor.");
  for(int family:new int[]{OsConstants.AF_INET,OsConstants.AF_INET6}){
   FileDescriptor fd=null;boolean denied=false;
   try{fd=Os.socket(family,OsConstants.SOCK_STREAM,0);}catch(ErrnoException e){denied=e.errno==OsConstants.EPERM;}
   finally{if(fd!=null)Os.close(fd);}
   if(!denied)throw new SecurityException("O bloqueio de rede não foi confirmado.");
  }
 }
}
