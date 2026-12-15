#!/usr/bin/env python3
"""Turn Detekt Checkstyle XML into a concise Actions annotation and full job summary."""

import html
import os
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET


def local_name(tag: str) -> str:
    return tag.rsplit("}", 1)[-1].lower()


def escape_command(value: str) -> str:
    return value.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")


def markdown_cell(value: str) -> str:
    safe_value = html.escape(value, quote=False).replace("`", "&#96;")
    return safe_value.replace("|", "\\|").replace("\n", " ").replace("\r", " ")


def collect_unit_test_failures() -> tuple[list[tuple[str, str, str]], list[Path]]:
    failures: list[tuple[str, str, str]] = []
    malformed: list[Path] = []
    reports = sorted(Path(".").glob("**/build/test-results/testDebugUnitTest/TEST-*.xml"))

    for report in reports:
        try:
            root = ET.parse(report).getroot()
        except (ET.ParseError, OSError):
            malformed.append(report)
            continue
        module = report.as_posix().split("/build/test-results/", 1)[0]
        for test_case in root.iter():
            if local_name(test_case.tag) != "testcase":
                continue
            class_name = test_case.attrib.get("classname", "")
            method_name = test_case.attrib.get("name", "unknown test")
            test_name = ".".join(part for part in (class_name, method_name) if part)
            for result in test_case:
                result_type = local_name(result.tag)
                if result_type not in {"failure", "error"}:
                    continue
                detail = result.attrib.get("message", "").strip() or result.attrib.get("type", result_type)
                failures.append((module, test_name, " ".join(detail.split())))

    return failures, malformed


def collect_gradle_failure_details(log_lines: list[str]) -> dict[str, list[str]]:
    tasks: list[str] = []
    summaries: list[str] = []
    root_causes: list[str] = []
    task_patterns = (
        re.compile(r"Execution failed for task ['\"]([^'\"]+)['\"]"),
        re.compile(r"\bTask (:[^\s]+) FAILED\b"),
    )

    for line in log_lines:
        for pattern in task_patterns:
            match = pattern.search(line)
            if match and match.group(1) not in tasks:
                tasks.append(match.group(1))

    for index, line in enumerate(log_lines):
        if line.strip() != "* What went wrong:":
            continue
        summary_lines: list[str] = []
        for candidate in log_lines[index + 1 :]:
            if candidate.strip().startswith(("* Try:", "* Exception is:", "BUILD FAILED")):
                break
            if candidate.strip():
                summary_lines.append(candidate.strip())
            if len(summary_lines) >= 20:
                break
        summary = "\n".join(summary_lines)
        if summary and summary not in summaries:
            summaries.append(summary)

    cause_marker_groups = (("OutOfMemoryError", "Message: Metaspace"), ("Caused by:",))
    for markers in cause_marker_groups:
        for line in log_lines:
            detail = line.strip()
            if any(marker in detail for marker in markers) and detail not in root_causes:
                root_causes.append(detail)
            if len(root_causes) >= 12:
                break
        if len(root_causes) >= 12:
            break

    return {"tasks": tasks, "summaries": summaries, "root_causes": root_causes}


def main() -> int:
    log_path = Path(sys.argv[1])
    build_status = int(sys.argv[2])
    reports = sorted(
        report
        for report in Path(".").glob("**/build/reports/detekt/checkstyle.xml")
        if ".gradle" not in report.parts
    )
    log_lines = log_path.read_text(errors="replace").splitlines()
    findings: list[tuple[str, str, str]] = []
    malformed: list[Path] = []

    for report in reports:
        try:
            root = ET.parse(report).getroot()
        except (ET.ParseError, OSError):
            malformed.append(report)
            continue
        for file_entry in root.iter():
            if local_name(file_entry.tag) != "file":
                continue
            source_file = file_entry.attrib.get("name", str(report))
            for item in file_entry:
                if local_name(item.tag) not in {"error", "issue"}:
                    continue
                line = item.attrib.get("line", "?")
                rule = item.attrib.get("source", item.attrib.get("id", "Detekt"))
                detail = item.attrib.get("message", "").strip()
                findings.append((f"{source_file}:{line}", rule, detail))

    test_failures, malformed_test_reports = collect_unit_test_failures()
    gradle_failure_details = collect_gradle_failure_details(log_lines)

    lines: list[str] = []
    if findings:
        annotation_lines = [f"{path}: {rule}: {detail}" for path, rule, detail in findings]
        full_annotation = f"Detekt findings ({len(findings)}):\n" + "\n".join(annotation_lines)
        if len(full_annotation) > 5_200:
            full_annotation = full_annotation[:5_200] + (
                "\nMore findings are available in the Detekt reports artifact and job summary."
            )
        print(f"::error title=Detekt findings::{escape_command(full_annotation)}")

        lines.extend(
            [
                "## Detekt findings",
                f"Found **{len(findings)} finding(s)** across **{len(reports)} Checkstyle report(s)**.",
                "Full XML reports are attached as the `detekt-reports` workflow artifact.",
                "",
                "| Location | Rule | Finding |",
                "| --- | --- | --- |",
            ]
        )
        summary_limit = 500
        for path, rule, detail in findings[:summary_limit]:
            lines.append(
                f"| `{markdown_cell(path)}` | `{markdown_cell(rule)}` | {markdown_cell(detail)} |"
            )
        if len(findings) > summary_limit:
            lines.extend(
                [
                    "",
                    f"_Showing {summary_limit} of {len(findings)} findings; see the artifact for the complete report._",
                ]
            )
    elif reports and not malformed:
        lines.extend(["## Detekt findings", f"No findings in {len(reports)} Checkstyle report(s)."])
    elif build_status == 0:
        reason = (
            "No Detekt Checkstyle reports were generated."
            if not reports
            else "Some Detekt reports could not be parsed."
        )
        lines.extend(["## Detekt report error", reason])
        print(f"::error title=Detekt report unavailable::{escape_command(reason)}")
    else:
        lines.extend(
            [
                "## Gradle verification failed",
                "No complete Detekt report was available; inspect the Gradle output above.",
            ]
        )

    if test_failures:
        annotation_lines = [f"{module}: {name}: {detail}" for module, name, detail in test_failures]
        failure_annotation = f"Unit test failures ({len(test_failures)}):\n" + "\n".join(annotation_lines)
        if len(failure_annotation) > 4_500:
            failure_annotation = failure_annotation[:4_500] + "\n(More failures are available in the test result XML.)"
        print(f"::error title=Unit test failures::{escape_command(failure_annotation)}")
        lines.extend(
            [
                "## Unit test failures",
                f"Found **{len(test_failures)} failing test(s)** across Gradle unit-test reports.",
                "",
                "| Module | Test | Failure |",
                "| --- | --- | --- |",
            ]
        )
        for module, name, detail in test_failures[:200]:
            lines.append(
                f"| `{markdown_cell(module)}` | `{markdown_cell(name)}` | {markdown_cell(detail)} |"
            )
        if len(test_failures) > 200:
            lines.extend(["", f"_Showing 200 of {len(test_failures)} failures._"])

    if malformed_test_reports:
        warning = f"Could not parse {len(malformed_test_reports)} JUnit XML report(s)."
        print(f"::warning title=JUnit report parse warning::{escape_command(warning)}")
        lines.extend(["", warning, *[f"- `{report}`" for report in malformed_test_reports]])

    compiler_diagnostics = [
        line
        for line in log_lines
        if (line.lstrip().startswith("e: ") and ".kt:" in line)
        or re.search(r"\.kt:\d+:\d+: error:", line)
    ]
    if compiler_diagnostics:
        diagnostic_text = "\n".join(compiler_diagnostics[:100])
        if len(diagnostic_text) > 4_500:
            diagnostic_text = diagnostic_text[:4_500] + "\n(Compiler diagnostics truncated.)"
        print(f"::error title=Kotlin compiler diagnostics::{escape_command(diagnostic_text)}")
        lines.extend(["### Kotlin compiler diagnostics", "```text", diagnostic_text, "```", ""])

    if build_status != 0:
        failure_parts: list[str] = []
        if gradle_failure_details["tasks"]:
            failure_parts.append("Failed task(s): " + ", ".join(gradle_failure_details["tasks"]))
        if gradle_failure_details["summaries"]:
            summary = "\n\n".join(gradle_failure_details["summaries"])
            failure_parts.append("Gradle summary:\n" + summary)
        if gradle_failure_details["root_causes"]:
            causes = "\n".join(f"- {cause}" for cause in gradle_failure_details["root_causes"])
            failure_parts.append("Root cause diagnostics:\n" + causes)

        failure_excerpt = "\n\n".join(failure_parts)
        if not failure_excerpt:
            failure_start = next(
                (index for index, line in enumerate(log_lines) if "FAILURE: Build failed" in line),
                max(0, len(log_lines) - 40),
            )
            failure_excerpt = "\n".join(log_lines[failure_start : failure_start + 40])
        if len(failure_excerpt) > 3_500:
            failure_excerpt = failure_excerpt[:3_500] + "\n(Gradle output truncated; see job log.)"
        print(f"::error title=Gradle failure details::{escape_command(failure_excerpt)}")
        lines.extend(["", "### Gradle failure details", "```text", failure_excerpt, "```"])

    if malformed:
        lines.extend(["", "Unparseable report(s): " + ", ".join(f"`{path}`" for path in malformed)])
        print(
            "::warning title=Detekt report parse warning::"
            + escape_command(f"Could not parse {len(malformed)} Checkstyle report(s).")
        )

    # GitHub sets this variable in Actions; local invocations remain independent of it.
    summary_value = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_value:
        with Path(summary_value).open("a", encoding="utf-8") as summary:
            summary.write("\n".join(lines) + "\n\n")

    if findings or test_failures:
        return 1
    if build_status == 0 and (not reports or malformed or malformed_test_reports):
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
