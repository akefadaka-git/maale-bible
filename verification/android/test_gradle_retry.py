#!/usr/bin/env python3
"""Regression tests for bounded Gradle retries and repository fallback."""
from __future__ import annotations

import os
import subprocess
import tempfile
from pathlib import Path

SCRIPT = Path(__file__).with_name("gradle-retry.sh").resolve()
SETTINGS = SCRIPT.parents[2] / "settings.gradle.kts"

GRADLEW_STUB = r"""#!/bin/sh
count=0
[ ! -f "$TEST_GRADLE_COUNT" ] || count=$(cat "$TEST_GRADLE_COUNT")
count=$((count + 1))
printf '%s' "$count" > "$TEST_GRADLE_COUNT"
case "$TEST_SCENARIO:$count" in
  rate-limit:1|rate-limit:2|rate-limit-always:*)
    echo "Could not HEAD repository artifact. Received status code 429 from server: Too Many Requests"
    exit 1
    ;;
  rate-limit:*)
    echo "BUILD SUCCESSFUL"
    exit 0
    ;;
  compile:*)
    echo "e: Kotlin compilation failed: unresolved reference"
    exit 7
    ;;
esac
exit 99
"""


def verify_maven_central_fallback() -> None:
    settings = SETTINGS.read_text(encoding="utf-8")
    if 'url = uri("https://repo1.maven.org/maven2")' not in settings:
        raise AssertionError("Maven Central fallback endpoint is missing.")

    plugin_block = settings.split("pluginManagement {", 1)[1].split(
        "dependencyResolutionManagement", 1
    )[0]
    dependency_block = settings.split("dependencyResolutionManagement {", 1)[1]

    for name, block in (
        ("pluginManagement", plugin_block),
        ("dependencyResolutionManagement", dependency_block),
    ):
        mirror = block.find('name = "MavenCentralFallback"')
        central = block.find("mavenCentral()")
        if mirror < 0 or central < 0 or mirror > central:
            raise AssertionError(
                f"{name} must try MavenCentralFallback before mavenCentral()."
            )


def run_case(scenario: str, expected_rc: int, expected_attempts: int) -> None:
    with tempfile.TemporaryDirectory(prefix="maale-gradle-retry-") as temp:
        root = Path(temp)
        gradlew = root / "gradlew"
        gradlew.write_text(GRADLEW_STUB, encoding="utf-8")
        gradlew.chmod(0o755)
        count_file = root / "gradle-count"
        env = os.environ.copy()
        env.update({
            "TEST_SCENARIO": scenario,
            "TEST_GRADLE_COUNT": str(count_file),
            "GRADLE_RETRY_DELAY_SECONDS": "0",
        })
        result = subprocess.run(
            ["sh", str(SCRIPT), ":app:testDebugUnitTest"],
            cwd=root,
            env=env,
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            check=False,
            timeout=30,
        )
        count = int(count_file.read_text(encoding="utf-8")) if count_file.exists() else 0
        if result.returncode != expected_rc or count != expected_attempts:
            raise AssertionError(
                f"{scenario}: rc={result.returncode} (expected {expected_rc}), "
                f"attempts={count} (expected {expected_attempts})\n{result.stdout}"
            )


def main() -> None:
    verify_maven_central_fallback()
    run_case("rate-limit", 0, 3)
    run_case("rate-limit-always", 1, 3)
    run_case("compile", 7, 1)
    print(
        "PASS: Maven Central fallback ordering is present; HTTP 429 retries are "
        "bounded; deterministic compilation failures are not retried."
    )


if __name__ == "__main__":
    main()
