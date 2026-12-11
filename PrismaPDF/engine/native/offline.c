#include <jni.h>
#include <stddef.h>
#include <stdint.h>
#include <errno.h>
#include <sys/socket.h>
#include <linux/audit.h>
#include <linux/filter.h>
#include <linux/seccomp.h>
#if !defined(__aarch64__) && !defined(__x86_64__)
#error Unsupported engine ABI
#endif
/* Java's platform Os.prctl installs this program. This also works with native
 * translation, whose guest prctl explicitly does not implement seccomp.
 * Audit architecture and syscall numbers describe the KERNEL, not the .so ABI.
 * Linux 64-bit socket syscall: aarch64=198; x86_64=41 (including x32 bit mask).
 * The program is installed before LibreOffice loads and inherited by workers.
 */
static struct sock_filter rules[]={
 BPF_STMT(BPF_LD|BPF_W|BPF_ABS,offsetof(struct seccomp_data,arch)),
 BPF_JUMP(BPF_JMP|BPF_JEQ|BPF_K,AUDIT_ARCH_AARCH64,2,0),
 BPF_JUMP(BPF_JMP|BPF_JEQ|BPF_K,AUDIT_ARCH_X86_64,4,0),
 BPF_STMT(BPF_RET|BPF_K,SECCOMP_RET_KILL),
 BPF_STMT(BPF_LD|BPF_W|BPF_ABS,offsetof(struct seccomp_data,nr)),
 BPF_JUMP(BPF_JMP|BPF_JEQ|BPF_K,198,5,0),
 BPF_STMT(BPF_RET|BPF_K,SECCOMP_RET_ALLOW),
 BPF_STMT(BPF_LD|BPF_W|BPF_ABS,offsetof(struct seccomp_data,nr)),
 BPF_STMT(BPF_ALU|BPF_AND|BPF_K,0x3fffffff),
 BPF_JUMP(BPF_JMP|BPF_JEQ|BPF_K,41,1,0),
 BPF_STMT(BPF_RET|BPF_K,SECCOMP_RET_ALLOW),
 BPF_STMT(BPF_LD|BPF_W|BPF_ABS,offsetof(struct seccomp_data,args[0])),
 BPF_JUMP(BPF_JMP|BPF_JEQ|BPF_K,AF_UNIX,1,0),
 BPF_STMT(BPF_RET|BPF_K,SECCOMP_RET_ERRNO|EPERM),
 BPF_STMT(BPF_RET|BPF_K,SECCOMP_RET_ALLOW)};
static struct sock_fprog program={sizeof(rules)/sizeof(rules[0]),rules};
JNIEXPORT jlong JNICALL Java_com_arakaki_prismapdf_OfflineGuard_filterAddress(JNIEnv* env,jclass cls){return (jlong)(uintptr_t)&program;}
