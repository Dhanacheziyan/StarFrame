"""
StarFrame Master Excel Workbook Generator
Builds testing/test-cases/Complete_Software_Testing_Suite.xlsx with 5 worksheets:
  1. Mobile Application Testing (300 cases)
  2. Website Testing (300 cases)
  3. Security Testing (300 cases)
  4. Load and Performance Testing (300 cases)
  5. Summary Dashboard (formula-driven KPIs)
"""
import json
from pathlib import Path

from openpyxl import Workbook
from openpyxl.formatting.rule import CellIsRule
from openpyxl.styles import Alignment, Font, PatternFill
from openpyxl.worksheet.datavalidation import DataValidation

TESTING_DIR = Path(__file__).resolve().parent
OUT_DIR = TESTING_DIR / "test-cases"
OUT_XLSX = OUT_DIR / "Complete_Software_Testing_Suite.xlsx"

SUITES = [
    ("Mobile Application Testing", TESTING_DIR / "mobile" / "results.json"),
    ("Website Testing", TESTING_DIR / "website" / "results.json"),
    ("Security Testing", TESTING_DIR / "security" / "results.json"),
    ("Load and Performance Testing", TESTING_DIR / "performance" / "results.json"),
]

HEADER_FILL = PatternFill("solid", fgColor="1E3A8A")
HEADER_FONT = Font(color="FFFFFF", bold=True, size=11)
PASS_FILL = PatternFill("solid", fgColor="DCFCE7")
FAIL_FILL = PatternFill("solid", fgColor="FEE2E2")
BLOCK_FILL = PatternFill("solid", fgColor="FEF9C3")


def load_results(path: Path):
    if not path.is_file():
        return []
    return json.loads(path.read_text(encoding="utf-8"))


def build_suite_sheet(wb, sheet_name, rows):
    ws = wb.create_sheet(title=sheet_name)
    headers = ["Test ID", "Category", "Test Case Title", "Status", "Severity / Latency", "Execution Detail", "Executed At"]
    ws.append(headers)
    for cell in ws[1]:
        cell.fill = HEADER_FILL
        cell.font = HEADER_FONT
        cell.alignment = Alignment(horizontal="center", vertical="center")

    for r in rows:
        extra = r.get("severity") or (f"{r.get('latency_ms')} ms" if "latency_ms" in r else "-")
        ws.append([
            r.get("id", ""),
            r.get("category", ""),
            r.get("title", ""),
            r.get("status", "Not Executed"),
            extra,
            r.get("detail", ""),
            r.get("executed_at", ""),
        ])

    ws.freeze_panes = "A2"
    ws.auto_filter.ref = f"A1:G{max(2, len(rows) + 1)}"

    dv = DataValidation(type="list", formula1='"Passed,Failed,Blocked,Not Executed"', allow_blank=False)
    ws.add_data_validation(dv)
    dv.add(f"D2:D{max(2, len(rows) + 1)}")

    rng = f"D2:D{max(2, len(rows) + 1)}"
    ws.conditional_formatting.add(rng, CellIsRule(operator="equal", formula=['"Passed"'], fill=PASS_FILL))
    ws.conditional_formatting.add(rng, CellIsRule(operator="equal", formula=['"Failed"'], fill=FAIL_FILL))
    ws.conditional_formatting.add(rng, CellIsRule(operator="equal", formula=['"Blocked"'], fill=BLOCK_FILL))

    widths = [12, 20, 48, 15, 18, 48, 22]
    for col_idx, w in enumerate(widths, start=1):
        ws.column_dimensions[chr(64 + col_idx)].width = w


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    wb = Workbook()
    default = wb.active
    wb.remove(default)

    for name, path in SUITES:
        build_suite_sheet(wb, name, load_results(path))

    ws = wb.create_sheet(title="Summary Dashboard")
    ws.append(["Suite", "Total", "Executed", "Passed", "Failed", "Blocked", "Not Executed", "Pass %", "Execution %"])
    for cell in ws[1]:
        cell.fill = HEADER_FILL
        cell.font = HEADER_FONT
        cell.alignment = Alignment(horizontal="center", vertical="center")

    for i, (name, _) in enumerate(SUITES, start=2):
        ref = f"'{name}'!$D$2:$D$301"
        ws.append([
            name,
            f"=COUNTA('{name}'!$A$2:$A$301)",
            f"=D{i}+E{i}+F{i}",
            f'=COUNTIF({ref},"Passed")',
            f'=COUNTIF({ref},"Failed")',
            f'=COUNTIF({ref},"Blocked")',
            f'=COUNTIF({ref},"Not Executed")',
            f"=IF(C{i}>0,ROUND(D{i}/C{i}*100,1),0)",
            f"=IF(B{i}>0,ROUND(C{i}/B{i}*100,1),0)",
        ])

    ws.append([
        "TOTAL",
        "=SUM(B2:B5)",
        "=SUM(C2:C5)",
        "=SUM(D2:D5)",
        "=SUM(E2:E5)",
        "=SUM(F2:F5)",
        "=SUM(G2:G5)",
        "=IF(C6>0,ROUND(D6/C6*100,1),0)",
        "=IF(B6>0,ROUND(C6/B6*100,1),0)",
    ])
    for cell in ws[6]:
        cell.font = Font(bold=True)
    for col_idx, w in enumerate([32, 10, 12, 10, 10, 10, 14, 12, 14], start=1):
        ws.column_dimensions[chr(64 + col_idx)].width = w
    ws.freeze_panes = "A2"

    wb.save(OUT_XLSX)
    print(f"[EXCEL] Saved master workbook -> {OUT_XLSX}")


if __name__ == "__main__":
    main()
