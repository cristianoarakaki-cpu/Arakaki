/* Minimal unused JNI declarations for host-only BPF interpretation.
 * Android builds/tests use the real NDK JNI headers. */
typedef void JNIEnv;
typedef void* jclass;
typedef long long jlong;
#define JNIEXPORT
#define JNICALL
