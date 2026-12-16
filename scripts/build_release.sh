#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

: "${ANDROID_HOME:=${ANDROID_SDK_ROOT:-}}"
if [[ -z "$ANDROID_HOME" ]]; then
  echo "ANDROID_HOME or ANDROID_SDK_ROOT is required." >&2
  exit 2
fi
: "${ANDROID_KEYSTORE_PATH:?Set ANDROID_KEYSTORE_PATH to the release keystore outside this repository.}"
: "${KEYSTORE_PASSWORD:?Set KEYSTORE_PASSWORD in the environment.}"
: "${KEY_ALIAS:?Set KEY_ALIAS in the environment.}"
: "${KEY_PASSWORD:?Set KEY_PASSWORD in the environment.}"
if [[ ! -f "$ANDROID_KEYSTORE_PATH" || ! -r "$ANDROID_KEYSTORE_PATH" ]]; then
  echo "Release keystore not found or unreadable: $ANDROID_KEYSTORE_PATH" >&2
  exit 2
fi

./gradlew --no-daemon :app:assembleRelease
source_apk="$(find app/build/outputs/apk/release -maxdepth 1 -name '*.apk' -print -quit)"
[[ -n "$source_apk" ]] || { echo "Release APK not found." >&2; exit 3; }
build_tools="$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
[[ -n "$build_tools" ]] || { echo "Android build-tools not found." >&2; exit 4; }
mkdir -p dist
aligned="$(mktemp --suffix=.apk)"
trap 'rm -f "$aligned"' EXIT
"$build_tools/zipalign" -P 16 -f 4 "$source_apk" "$aligned"
output="dist/telegram-cloud-drive-arm64-v8a-release.apk"
"$build_tools/apksigner" sign --ks "$ANDROID_KEYSTORE_PATH" \
  --ks-pass "env:KEYSTORE_PASSWORD" --ks-key-alias "$KEY_ALIAS" \
  --key-pass "env:KEY_PASSWORD" --out "$output" "$aligned"
"$build_tools/zipalign" -c -P 16 -v 4 "$output"
"$build_tools/apksigner" verify --verbose "$output"

native_entries="$(unzip -Z1 "$output" | grep '^lib/' || true)"
if [[ -n "$native_entries" ]] && grep -Ev '^lib/arm64-v8a/[^/]+\.so$' <<<"$native_entries"; then
  echo "APK contains a non-arm64 native library path." >&2
  exit 5
fi
(cd dist && sha256sum "$(basename "$output")" > SHA256SUMS)
printf 'APK: %s (%s bytes)\n' "$output" "$(stat -c '%s' "$output")"
printf 'SHA-256: '
sha256sum "$output"
