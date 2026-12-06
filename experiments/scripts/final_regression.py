"""Run the complete existing regression in a new report folder, preserving Phase8 history."""
import json
from pathlib import Path
import re
import sys

ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'experiments/scripts'))
import regression


def sanitize(text):
    # Public copies retain command/results; remove unnecessary workstation identity and home paths.
    text=text.replace(str(ROOT),'<repo>').replace(str(Path.home()),'<user-home>')
    return re.sub(r'/(?:private/)?var/folders/[^\s"\x1b<>]+','<temporary-path>',text)


def main():
    regression.REPORT=ROOT/'tests/reports/phase8-final-verification'
    try:
        regression.main()
    finally:
        # Historical files are never touched. New full raw console logs are sanitized before publication.
        for p in regression.REPORT.rglob('*.txt'):
            p.write_text(sanitize(p.read_text()))
        for p in regression.REPORT.rglob('summary.json'):
            p.write_text(sanitize(p.read_text()))
        p=regression.REPORT/'regression-summary.json'
        if p.exists():p.write_text(sanitize(p.read_text()))


if __name__=='__main__':main()
