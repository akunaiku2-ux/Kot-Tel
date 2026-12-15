#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

python3 - <<'PY'
from pathlib import Path
import re
import sys

owners = {}
for p in (Path("core")).glob("*"):
    if p.is_dir():
        owners[f":core:{p.name}"] = "A" if p.name in {
            "model", "common", "testing", "database", "telegram", "botpool",
            "chunk", "security", "index", "sync",
        } else "B" if p.name in {"transfer", "stream", "torrent", "fetch", "backup", "cache"} else "C"
for p in Path("feature").glob("*"):
    if p.is_dir():
        owners[f":feature:{p.name}"] = "C"
owners[":app"] = "C"
owners[":benchmark"] = "C"
violations = []
pattern = re.compile(r'''(?:api|implementation|compileOnly|runtimeOnly|testImplementation|androidTestImplementation)\s*\(\s*project\(\s*["']([^"']+)["']\s*\)''')
for build_file in Path(".").glob("**/build.gradle.kts"):
    if any(part in {".gradle", "build"} for part in build_file.parts):
        continue
    rel = build_file.parent.as_posix()
    source = ":" + rel.replace("/", ":") if rel != "." else ":"
    source_owner = owners.get(source)
    if not source_owner:
        continue
    for destination in pattern.findall(build_file.read_text(encoding="utf-8")):
        dest_owner = owners.get(destination)
        if dest_owner is None:
            violations.append(f"{source}: dependency target not in module map: {destination}")
        elif source_owner == "A" and dest_owner != "A":
            violations.append(f"{source} (A) must not depend on {destination} ({dest_owner})")
        elif source_owner == "B" and dest_owner == "C":
            violations.append(f"{source} (B) must not depend on {destination} (C)")
if violations:
    print("Forbidden Gradle project dependency direction:", file=sys.stderr)
    print("\n".join(f" - {v}" for v in violations), file=sys.stderr)
    sys.exit(1)
print(f"Dependency direction OK: checked {len(owners)} mapped modules.")
PY
