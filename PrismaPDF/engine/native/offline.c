#include <jni.h>
#include <errno.h>
#include <stddef.h>
#include <sys/prctl.h>
#include <sys/socket.h>
#include <sys/syscall.h>
#include <linux/audit.h>
#include <linux/filter.h>
#include <linux/seccomp.h>
#if defined(__aarch64__)
#define PRISMA_ARCH AUDIT_ARCH_AARCH64
#elif defined(__x86_64__)
#define PRISMA_ARCH AUDIT_ARCH_X86_64
#else
#error Unsupported engine ABI
#endif
/* Installed BEFORE loading LibreOffice. Inherited by all its worker threads.
 * AF_UNIX remains available for Android local services; network sockets fail EPERM.
 * A failed installation blocks conversion rather than falling back online. */
JNIEXPORT jboolean JNICALL Java_com_arakaki_prismapdf_OfflineGuard_blockNetwork(JNIEnv* env,jclass cls){
 struct sock_filter code[]={
 BPF_STMT(BPF_LD|BPF_W|BPF_ABS,offsetof(struct seccomp_data,arch)),
 BPF_JUMP(BPF_JMP|BPF_JEQ|BPF_K,PRISMA_ARCH,1,0),
 BPF_STMT(BPF_RET|BPF_K,SECCOMP_RET_KILL),
 BPF_STMT(BPF_LD|BPF_W|BPF_ABS,offsetof(struct seccomp_data,nr)),
 BPF_JUMP(BPF_JMP|BPF_JEQ|BPF_K,__NR_socket,0,3),
 BPF_STMT(BPF_LD|BPF_W|BPF_ABS,offsetof(struct seccomp_data,args[0])),
 BPF_JUMP(BPF_JMP|BPF_JEQ|BPF_K,AF_UNIX,1,0),
 BPF_STMT(BPF_RET|BPF_K,SECCOMP_RET_ERRNO|EPERM),
 BPF_STMT(BPF_RET|BPF_K,SECCOMP_RET_ALLOW)};
 struct sock_fprog filter={sizeof(code)/sizeof(code[0]),code};
 return prctl(PR_SET_NO_NEW_PRIVS,1,0,0,0)==0&&prctl(PR_SET_SECCOMP,SECCOMP_MODE_FILTER,&filter)==0?JNI_TRUE:JNI_FALSE;
}
