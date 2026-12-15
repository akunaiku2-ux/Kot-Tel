#!/usr/bin/env bash
set -uo pipefail
log_file="$(mktemp)"
trap 'rm -f "$log_file"' EXIT
./gradlew --no-daemon --parallel --stacktrace --console=plain :app:assembleDebug :app:testDebugUnitTest :core:designsystem:testDebugUnitTest :app:lintDebug ktlintCheck detekt >"$log_file" 2>&1
status=$?
cat "$log_file"
if [[ "$status" -ne 0 ]]; then
  python3 - "$log_file" <<'PY'
from pathlib import Path
import sys
lines = Path(sys.argv[1]).read_text(errors="replace").splitlines()
start = next((i for i, line in enumerate(lines) if "FAILURE: Build failed" in line), max(0, len(lines) - 80))
message = "\n".join(lines[start:start + 80])[:6500]
message = message.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
print(f"::error title=Gradle verification failed::{message}")
PY
fi
exit "$status"
