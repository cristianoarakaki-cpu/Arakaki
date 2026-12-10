#!/usr/bin/env bash
set -euo pipefail
BASE=$(cd "$(dirname "$0")/../.." && pwd)
WORK="$BASE/PrismaPDF/build/engine"
ABI=${PRISMA_DOCX_ABI:-arm64-v8a}
python3 "$BASE/PrismaPDF/engine/probe/prepare.py" --abi "$ABI" --work "$WORK"
NDK=${ANDROID_NDK_HOME:-}
if [ -z "$NDK" ] || [ ! -x "$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/clang" ]; then
 NDK=$(find "$ANDROID_HOME/ndk" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)
fi
test -x "$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/clang"
case "$ABI" in
 arm64-v8a) TARGET=aarch64-linux-android26 ;;
 x86_64) TARGET=x86_64-linux-android26 ;;
 *) exit 2 ;;
esac
"$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/clang" --target="$TARGET" -shared -fPIC -O2 -Werror -Wall -Wl,-z,max-page-size=16384 "$BASE/PrismaPDF/engine/native/offline.c" -o "$WORK/libprisma-offline.so"
