"""Run all 4 StarFrame test suites (1,200 real checks) + generate the master Excel workbook."""
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
SCRIPTS = [
    HERE / "mobile" / "run_mobile_tests.py",
    HERE / "website" / "run_website_tests.py",
    HERE / "security" / "run_security_tests.py",
    HERE / "performance" / "run_performance_tests.py",
    HERE / "generate_excel_report.py",
]

for script in SCRIPTS:
    print(f"\n=== Running {script.relative_to(HERE.parent)} ===")
    rc = subprocess.call([sys.executable, str(script)])
    if rc != 0:
        print(f"WARNING: {script.name} exited with code {rc}")
