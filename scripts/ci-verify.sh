#!/usr/bin/env bash
set -uo pipefail
log_file="$(mktemp)"
trap 'rm -f "$log_file"' EXIT
module_tasks=()
for module in transfer stream torrent fetch backup cache; do
  module_tasks+=(":core:$module:assembleDebug" ":core:$module:testDebugUnitTest")
done
# :core:testing exposes the Agen A contract fakes; compiling/testing it also compiles all Agen A core modules.
./gradlew --no-daemon --parallel --stacktrace --console=plain -PciDetektReport=true \
  :app:assembleDebug :app:testDebugUnitTest :core:designsystem:testDebugUnitTest \
  :feature:accounts:testDebugUnitTest :feature:backup:testDebugUnitTest \
  :feature:cache:testDebugUnitTest :feature:channels:testDebugUnitTest \
  :feature:drive:testDebugUnitTest :feature:filedetail:testDebugUnitTest \
  :feature:onboarding:testDebugUnitTest :feature:player:testDebugUnitTest \
  :feature:settings:testDebugUnitTest :feature:sync:testDebugUnitTest \
  :feature:torrent:testDebugUnitTest :feature:transfers:testDebugUnitTest \
  :core:testing:testDebugUnitTest \
  :app:lintDebug "${module_tasks[@]}" ktlintCheck detekt >"$log_file" 2>&1
status=$?
cat "$log_file"

report_status=0
python3 scripts/report-detekt.py "$log_file" "$status" || report_status=$?
if [[ "$status" -ne 0 ]]; then
  exit "$status"
fi
exit "$report_status"
