#!/usr/bin/env bash
set -euo pipefail
if [[ $# -lt 1 || $# -gt 2 ]]; then
  echo "Usage: $0 <apk> [--signed]" >&2
  exit 2
fi
apk="$1"
require_signature="${2:-}"
[[ -f "$apk" ]] || { echo "APK not found: $apk" >&2; exit 2; }
: "${ANDROID_HOME:=${ANDROID_SDK_ROOT:-}}"
[[ -n "$ANDROID_HOME" ]] || { echo "ANDROID_HOME/ANDROID_SDK_ROOT is required." >&2; exit 2; }
tools="$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
[[ -n "$tools" ]] || { echo "Android build-tools not found." >&2; exit 2; }
"$tools/zipalign" -c -P 16 -v 4 "$apk"
native_entries="$(unzip -Z1 "$apk" | grep '^lib/' || true)"
if [[ -n "$native_entries" ]] && grep -Ev '^lib/arm64-v8a/[^/]+\.so$' <<<"$native_entries"; then
  echo "APK contains a non-arm64 native library path." >&2
  exit 1
fi
if [[ "$require_signature" == "--signed" ]]; then
  "$tools/apksigner" verify --verbose "$apk"
elif [[ -n "$require_signature" ]]; then
  echo "Unknown option: $require_signature" >&2
  exit 2
fi
printf 'APK verification passed: %s (%s bytes)\n' "$apk" "$(stat -c '%s' "$apk")"
