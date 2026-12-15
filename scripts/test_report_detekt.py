#!/usr/bin/env python3
"""Unit tests for Gradle failure extraction used by the Actions reporter."""

import runpy
import unittest
from pathlib import Path


REPORTER = runpy.run_path(str(Path(__file__).with_name("report-detekt.py")))
collect_gradle_failure_details = REPORTER["collect_gradle_failure_details"]


class GradleFailureDetailsTest(unittest.TestCase):
    def test_extracts_failed_task_summary_and_out_of_memory_root_cause(self) -> None:
        log_lines = [
            "FAILURE: Build failed with an exception.",
            "",
            "* What went wrong:",
            "Execution failed for task ':core:backup:kspDebugKotlin'.",
            "> A failure occurred while executing KSP.",
            *(f"Caused by: wrapper {index}" for index in range(12)),
            "   > java.lang.OutOfMemoryError: Metaspace",
            "Message: Metaspace",
            "* Try:",
        ]

        details = collect_gradle_failure_details(log_lines)

        self.assertEqual([":core:backup:kspDebugKotlin"], details["tasks"])
        self.assertIn("Execution failed for task", details["summaries"][0])
        self.assertTrue(any("OutOfMemoryError: Metaspace" in line for line in details["root_causes"]))

    def test_extracts_task_from_gradle_task_line_and_cause_chain(self) -> None:
        log_lines = [
            "> Task :core:designsystem:lintAnalyzeDebug FAILED",
            "Caused by: java.lang.RuntimeException: Unexpected failure during lint analysis",
            "Message: Metaspace",
        ]

        details = collect_gradle_failure_details(log_lines)

        self.assertEqual([":core:designsystem:lintAnalyzeDebug"], details["tasks"])
        self.assertIn("Message: Metaspace", details["root_causes"])

    def test_collects_failures_from_both_gradle_invocations(self) -> None:
        log_lines = [
            "* What went wrong:",
            "Execution failed for task ':core:backup:kspDebugKotlin'.",
            "* Try:",
            "===== Separate Android lint pass (single worker) =====",
            "* What went wrong:",
            "Execution failed for task ':app:lintDebug'.",
            "> A failure occurred while executing lint analysis.",
            "> java.lang.OutOfMemoryError: Metaspace",
            "* Try:",
        ]

        details = collect_gradle_failure_details(log_lines)

        self.assertEqual(
            [":core:backup:kspDebugKotlin", ":app:lintDebug"],
            details["tasks"],
        )
        self.assertEqual(2, len(details["summaries"]))
        self.assertTrue(any("OutOfMemoryError: Metaspace" in line for line in details["root_causes"]))

    def test_returns_empty_details_for_successful_output(self) -> None:
        details = collect_gradle_failure_details(["> Task :app:assembleDebug UP-TO-DATE"])

        self.assertEqual({"tasks": [], "summaries": [], "root_causes": []}, details)


if __name__ == "__main__":
    unittest.main()
