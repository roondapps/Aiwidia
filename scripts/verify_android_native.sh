#!/usr/bin/env bash
set -euo pipefail

APK="${1:-app/build/outputs/apk/debug/app-debug.apk}"
RUST_LIB="lib/arm64-v8a/librondapps_agent_core.so"
JNI_LIB="lib/arm64-v8a/librondapps_agent_jni.so"

test -f "$APK"
unzip -Z1 "$APK" | grep -Fx "$RUST_LIB" >/dev/null
unzip -Z1 "$APK" | grep -Fx "$JNI_LIB" >/dev/null

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
unzip -p "$APK" "$RUST_LIB" > "$tmp/librondapps_agent_core.so"
unzip -p "$APK" "$JNI_LIB" > "$tmp/librondapps_agent_jni.so"

for lib in "$tmp/librondapps_agent_core.so" "$tmp/librondapps_agent_jni.so"; do
  readelf -h "$lib" | grep -q 'Machine:.*AArch64'
  dynamic="$(readelf -d "$lib")"
  if printf '%s\n' "$dynamic" | grep -E 'Shared library: \[(/|[A-Za-z]:|.*runner.*)' ; then
    echo "ERROR: absolute or runner path embedded in DT_NEEDED: $lib" >&2
    exit 1
  fi
done

jni_dynamic="$(readelf -d "$tmp/librondapps_agent_jni.so")"
printf '%s\n' "$jni_dynamic" | grep -F 'Shared library: [librondapps_agent_core.so]' >/dev/null
echo "Native APK validation passed: both ARM64 libraries packaged; DT_NEEDED is relocatable."
