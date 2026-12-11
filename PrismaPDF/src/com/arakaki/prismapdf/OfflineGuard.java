package com.arakaki.prismapdf;
import android.system.*;
import java.io.FileDescriptor;
final class OfflineGuard {
 static {System.loadLibrary("prisma-offline");}
 private static native long filterAddress();
 static void enforce()throws Exception{
  // Linux PR_SET_NO_NEW_PRIVS=38, PR_SET_SECCOMP=22, SECCOMP_MODE_FILTER=2.
  // Use the platform JNI so translated guest prctl cannot abort the process.
  Os.prctl(38,1,0,0,0);Os.prctl(22,2,filterAddress(),0,0);
  for(int family:new int[]{OsConstants.AF_INET,OsConstants.AF_INET6}){
   FileDescriptor fd=null;boolean denied=false;
   try{fd=Os.socket(family,OsConstants.SOCK_STREAM,0);}catch(ErrnoException e){denied=e.errno==OsConstants.EPERM;}
   finally{if(fd!=null)Os.close(fd);}
   if(!denied)throw new SecurityException("O bloqueio de rede não foi confirmado.");
  }
 }
}
