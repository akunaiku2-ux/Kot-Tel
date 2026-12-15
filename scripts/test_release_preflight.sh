#!/usr/bin/env bash
set -uo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
tmp_dir="$(mktemp -d)"
trap 'rm -rf "$tmp_dir"' EXIT

set +e
output="$(env \
  ANDROID_HOME="$tmp_dir/sdk" \
  ANDROID_KEYSTORE_PATH="$tmp_dir/missing-release-key.jks" \
  KEYSTORE_PASSWORD=test-password \
  KEY_ALIAS=test-alias \
  KEY_PASSWORD=test-password \
  "$root/scripts/build_release.sh" 2>&1)"
status=$?
set -e

if [[ "$status" -ne 2 ]]; then
  printf 'Expected release preflight to fail with status 2; got %s.\n%s\n' "$status" "$output" >&2
  exit 1
fi
if ! grep -Fq "Release keystore not found or unreadable:" <<<"$output"; then
  printf 'Expected missing-keystore diagnostic was not emitted:\n%s\n' "$output" >&2
  exit 1
fi
printf 'Release preflight rejected a missing keystore before invoking Gradle.\n'
