#!/usr/bin/env bash
set -euo pipefail

sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
: "${sdk:?Set ANDROID_HOME to the Android SDK directory}"
ndk=${ANDROID_NDK_HOME:-"$sdk/ndk/27.2.12479018"}
compiler="$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android24-clang++"
[[ -x "$compiler" ]] || { echo "Install Android NDK 27.2.12479018 on Linux x86-64." >&2; exit 1; }

source_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../app/src/main" && pwd)
scratch=$(mktemp -d)
trap 'rm -rf -- "$scratch"' EXIT
revision=f4ab2741203a282c6e7b89983de2b5e5b2e805a8
curl --fail --silent --show-error --location --retry 2 --max-time 90 \
  "https://huggingface.co/Cactus-Compute/cactus/resolve/$revision/releases/4.1.4/android-arm64/libcactus.a" \
  --output "$scratch/libcactus.a"
printf '%s  %s\n' 67dbd7b856a3e9d8b0fbb68f0c59592e7572cf859238ba7f3074f74b6fa9a5da "$scratch/libcactus.a" | sha256sum --check
"$compiler" -std=c++17 -O2 -fPIC -shared -static-libstdc++ \
  -Wl,--no-undefined,-z,max-page-size=16384 \
  -I"$source_dir/cpp/include" "$source_dir/cpp/cactus_shruti_jni.cpp" "$scratch/libcactus.a" \
  -llog -lm -o "$scratch/libvyapar_cactus_shruti.so"
install -D -m 644 "$scratch/libvyapar_cactus_shruti.so" "$source_dir/jniLibs/arm64-v8a/libvyapar_cactus_shruti.so"
