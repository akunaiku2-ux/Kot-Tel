#!/usr/bin/env bash
set -uo pipefail
log_file="$(mktemp)"
trap 'rm -f "$log_file"' EXIT
module_tasks=()
for module in transfer stream torrent fetch backup cache; do
  module_tasks+=(":core:$module:assembleDebug" ":core:$module:testDebugUnitTest")
done
python3 scripts/test_report_detekt.py || exit $?
scripts/test_release_preflight.sh || exit $?
# CI gets a larger metaspace ceiling; the desktop default remains conservative.
gradle_jvmargs="${CI_GRADLE_JVMARGS:--Xmx2g -XX:MaxMetaspaceSize=1280m -Dfile.encoding=UTF-8}"
gradle_common_args=(
  --no-daemon
  --stacktrace
  --console=plain
  -PciDetektReport=true
  "-Dorg.gradle.jvmargs=$gradle_jvmargs"
)
# :core:testing exposes the Agen A contract fakes; compiling/testing it also compiles all Agen A core modules.
# One worker lowers peak compiler/KSP metaspace pressure without omitting any verification tasks.
./gradlew "${gradle_common_args[@]}" --max-workers=1 \
  :app:assembleDebug :app:testDebugUnitTest :core:designsystem:testDebugUnitTest \
  :feature:accounts:testDebugUnitTest :feature:backup:testDebugUnitTest \
  :feature:cache:testDebugUnitTest :feature:channels:testDebugUnitTest \
  :feature:drive:testDebugUnitTest :feature:filedetail:testDebugUnitTest \
  :feature:onboarding:testDebugUnitTest :feature:player:testDebugUnitTest \
  :feature:settings:testDebugUnitTest :feature:sync:testDebugUnitTest \
  :feature:torrent:testDebugUnitTest :feature:transfers:testDebugUnitTest \
  :core:testing:testDebugUnitTest "${module_tasks[@]}" ktlintCheck detekt >"$log_file" 2>&1
status=$?
printf '\n===== Separate Android lint pass (single worker) =====\n' >>"$log_file"
./gradlew "${gradle_common_args[@]}" --max-workers=1 :app:lintDebug >>"$log_file" 2>&1
lint_status=$?
if [[ "$status" -eq 0 ]]; then
  status=$lint_status
fi
cat "$log_file"

report_status=0
python3 scripts/report-detekt.py "$log_file" "$status" || report_status=$?
if [[ "$status" -ne 0 ]]; then
  exit "$status"
fi
exit "$report_status"
