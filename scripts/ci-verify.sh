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
import xml.etree.ElementTree as ET

lines = Path(sys.argv[1]).read_text(errors="replace").splitlines()
start = next((i for i, line in enumerate(lines) if "FAILURE: Build failed" in line), max(0, len(lines) - 80))
message = "\n".join(lines[start:start + 80])
findings = []
reports = [
    report for report in Path(".").glob("**/build/reports/detekt/*.xml")
    if ".gradle" not in report.parts
]
for report in reports:
    try:
        root = ET.parse(report).getroot()
    except (ET.ParseError, OSError):
        continue
    for file_entry in root.iter():
        if file_entry.tag.rsplit("}", 1)[-1].lower() != "file":
            continue
        source_file = file_entry.attrib.get("name", str(report))
        for item in file_entry:
            if item.tag.rsplit("}", 1)[-1].lower() not in {"error", "issue"}:
                continue
            line = item.attrib.get("line", "?")
            source = item.attrib.get("source", item.attrib.get("id", "Detekt"))
            detail = item.attrib.get("message", "")
            findings.append(f"{source_file}:{line}: {source}: {detail}")
if not findings:
    findings.extend(line for line in lines if ".kt:" in line)
if not findings and reports:
    findings.extend(f"Report generated: {report} ({report.stat().st_size} bytes)" for report in reports)
if findings:
    message += "\n\nStatic-analysis findings:\n" + "\n".join(findings)
message = message[:6500]
message = message.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
print(f"::error title=Gradle verification failed::{message}")
PY
fi
exit "$status"
