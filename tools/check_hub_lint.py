#!/usr/bin/env python3
"""Fail CI only on lint errors in J2ME Hub-owned Java sources.

The pinned upstream engine currently has legacy lint findings. Those are counted
and reported, but remain separate from the Hub-source quality gate.
"""
from __future__ import annotations

import sys
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path

HUB_PATH_MARKERS = (
    "/app/src/main/java/com/trg/j2mehub/",
    "/app/src/test/java/com/trg/j2mehub/",
    "/engine-overlay/java/",
)


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage: check_hub_lint.py <lint-results.xml>", file=sys.stderr)
        return 2

    report = Path(sys.argv[1])
    if not report.is_file():
        print(f"Lint report not found: {report}", file=sys.stderr)
        return 2

    root = ET.parse(report).getroot()
    all_issues = root.findall("issue")
    hub_issues = []
    for issue in all_issues:
        location = issue.find("location")
        source = location.get("file", "") if location is not None else ""
        if any(marker in source.replace("\\", "/") for marker in HUB_PATH_MARKERS):
            hub_issues.append((issue, source))

    severities = Counter(issue.get("severity", "Unknown") for issue, _ in hub_issues)
    upstream_count = len(all_issues) - len(hub_issues)
    print(
        "Lint summary: "
        f"{len(hub_issues)} Hub-owned finding(s) "
        f"({severities.get('Error', 0)} error(s), "
        f"{severities.get('Warning', 0)} warning(s)); "
        f"{upstream_count} upstream finding(s) tracked separately."
    )

    blocking = [(issue, source) for issue, source in hub_issues
                if issue.get("severity") in {"Error", "Warning"}]
    for issue, source in blocking:
        severity = issue.get("severity", "Unknown").upper()
        print(
            f"HUB LINT {severity} [{issue.get('id', 'Unknown')}] "
            f"{source}: {issue.get('message', '').strip()}"
        )
    if blocking:
        print("Hub source lint gate failed (errors and warnings).", file=sys.stderr)
        return 1

    print("Hub-owned source lint gate passed with zero errors and warnings. "
          "Review the upstream lint report separately.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except ET.ParseError as error:
        print(f"Could not parse lint XML: {error}", file=sys.stderr)
        raise SystemExit(2)
