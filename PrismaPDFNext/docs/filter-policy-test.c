#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "../../PrismaPDF/engine/native/offline.c"
static unsigned evaluate(unsigned arch,int syscall,unsigned domain){
 struct seccomp_data input={0};input.arch=arch;input.nr=syscall;input.args[0]=domain;unsigned a=0;
 for(unsigned pc=0;pc<sizeof(rules)/sizeof(rules[0]);pc++){
  struct sock_filter r=rules[pc];switch(r.code){
   case BPF_LD|BPF_W|BPF_ABS:memcpy(&a,((unsigned char*)&input)+r.k,4);break;
   case BPF_JMP|BPF_JEQ|BPF_K:pc+=a==r.k?r.jt:r.jf;break;
   case BPF_ALU|BPF_AND|BPF_K:a&=r.k;break;
   case BPF_RET|BPF_K:return r.k;
   default:abort();
  }
 }abort();
}
int main(void){
 unsigned cases[][4]={
  {AUDIT_ARCH_AARCH64,198,AF_INET,SECCOMP_RET_ERRNO|EPERM},
  {AUDIT_ARCH_AARCH64,198,AF_INET6,SECCOMP_RET_ERRNO|EPERM},
  {AUDIT_ARCH_AARCH64,198,AF_UNIX,SECCOMP_RET_ALLOW},
  {AUDIT_ARCH_AARCH64,57,AF_INET,SECCOMP_RET_ALLOW},
  {AUDIT_ARCH_X86_64,41,AF_INET,SECCOMP_RET_ERRNO|EPERM},
  {AUDIT_ARCH_X86_64,41,AF_INET6,SECCOMP_RET_ERRNO|EPERM},
  {AUDIT_ARCH_X86_64,41,AF_UNIX,SECCOMP_RET_ALLOW},
  {AUDIT_ARCH_X86_64,41|0x40000000,AF_INET,SECCOMP_RET_ERRNO|EPERM},
  {AUDIT_ARCH_I386,102,AF_INET,SECCOMP_RET_KILL}};
 for(unsigned i=0;i<sizeof(cases)/sizeof(cases[0]);i++)if(evaluate(cases[i][0],cases[i][1],cases[i][2])!=cases[i][3])return 1;
 puts("PASS: 9 interpreted BPF policy cases for ARM64/x86_64, IPv4/IPv6, UNIX, x32 and unknown architecture. Not a physical ARM64 execution test.");return 0;
}
