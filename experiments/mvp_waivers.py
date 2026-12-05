"""Explicit owner-approved MVP scope overlays; no test result is converted into PASS."""
import json
from pathlib import Path
POLICY = Path(__file__).resolve().parent / 'config/mvp-waivers.json'

def nfr20_waiver():
    if not POLICY.exists():
        return None
    policy = json.loads(POLICY.read_text())
    matches = [w for w in policy['waivers'] if w['requirement_id'] == 'NFR-20']
    if not matches:
        return None
    if len(matches) != 1:
        raise ValueError('Duplicate NFR-20 scope decisions')
    waiver = matches[0]
    if (waiver['status'] != 'WAIVED' or waiver['scope'] != 'MVP'
            or waiver['approved_by'] != 'PROJECT_OWNER' or not waiver['approval_text']
            or not waiver['approved_on'] or waiver['usability_validated'] is not False):
        raise ValueError('Invalid explicit MVP waiver; cannot infer approval or usability success')
    return waiver
