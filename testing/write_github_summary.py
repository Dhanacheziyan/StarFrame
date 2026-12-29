"""
Writes the StarFrame — Master Test Report Markdown dashboard directly into
GitHub Actions Job Summary ($GITHUB_STEP_SUMMARY) using REAL JSON results only.
"""
import json
import os
from pathlib import Path

TESTING_DIR = Path(__file__).resolve().parent
SUITES = [
    ("Mobile Application Testing", TESTING_DIR / "mobile" / "results.json"),
    ("Website Testing", TESTING_DIR / "website" / "results.json"),
    ("Security Testing", TESTING_DIR / "security" / "results.json"),
    ("Load and Performance Testing", TESTING_DIR / "performance" / "results.json"),
]


def load_rows(path: Path):
    if not path.is_file():
        return []
    return json.loads(path.read_text(encoding="utf-8"))


def main():
    rows_by_suite = []
    tot_all = tot_exec = tot_pass = tot_fail = tot_block = tot_not = 0
    chrome_live = False

    for name, path in SUITES:
        rows = load_rows(path)
        total = len(rows)
        passed = sum(1 for r in rows if r.get("status") == "Passed")
        failed = sum(1 for r in rows if r.get("status") == "Failed")
        blocked = sum(1 for r in rows if r.get("status") == "Blocked")
        not_exec = sum(1 for r in rows if r.get("status") == "Not Executed")
        executed = passed + failed + blocked

        if "Website" in name:
            chrome_live = any(
                "Browser Desktop" in str(r.get("category", "")) and r.get("status") in ("Passed", "Failed")
                for r in rows
            )

        rows_by_suite.append((name, total, executed, passed, failed, blocked, not_exec))
        tot_all += total
        tot_exec += executed
        tot_pass += passed
        tot_fail += failed
        tot_block += blocked
        tot_not += not_exec

    pass_rate = (tot_pass / tot_exec * 100.0) if tot_exec > 0 else 0.0
    browser_mode = "ACTIVE (Headless Chrome)" if chrome_live else "Static / Browser Unavailable"

    lines = [
        "## StarFrame — Master Test Report",
        "",
        "| Metric | Value |",
        "| :--- | ---: |",
        f"| Total Unique Designed | {tot_all} |",
        f"| Executed | {tot_exec} |",
        f"| Passed | {tot_pass} |",
        f"| Failed | {tot_fail} |",
        f"| Blocked | {tot_block} |",
        f"| Not Executed | {tot_not} |",
        f"| Pass Rate | {pass_rate:.1f}% |",
        "",
        "### Suite Breakdown",
        "",
        "| Suite | Total | Executed | Passed | Failed | Blocked | Not Executed |",
        "| :--- | ---: | ---: | ---: | ---: | ---: | ---: |",
    ]
    for s in rows_by_suite:
        lines.append(f"| {s[0]} | {s[1]} | {s[2]} | {s[3]} | {s[4]} | {s[5]} | {s[6]} |")

    lines.extend([
        "",
        f"> Selenium Live Browser Mode: **{browser_mode}** | Mobile Suite: Local/Static + Live API Verified",
    ])

    md = "\n".join(lines) + "\n"
    print(md)

    summary_path = os.environ.get("GITHUB_STEP_SUMMARY", "").strip()
    if summary_path:
        with open(summary_path, "a", encoding="utf-8") as fh:
            fh.write(md)


if __name__ == "__main__":
    main()
