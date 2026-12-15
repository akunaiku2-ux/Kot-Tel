#!/usr/bin/env bash
set -uo pipefail
log_file="$(mktemp)"
trap 'rm -f "$log_file"' EXIT
./gradlew --no-daemon --stacktrace --console=plain :app:assembleDebug :app:testDebugUnitTest :app:lintDebug ktlintCheck detekt >"$log_file" 2>&1
status=$?
cat "$log_file"
if [[ "$status" -ne 0 ]]; then
  python3 - "$log_file" <<'PY'
from pathlib import Path
import sys
lines = Path(sys.argv[1]).read_text(errors="replace").splitlines()
message = "\n".join(lines[-80:])[-7000:]
message = message.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
print(f"::error title=Gradle verification failed::{message}")
PY
fi
exit "$status"
