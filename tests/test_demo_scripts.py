import importlib.util
from pathlib import Path
import stat
import subprocess
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
SPEC = importlib.util.spec_from_file_location("demo_seed_script", ROOT / "scripts/seed-synthetic-demo.py")
SEED = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(SEED)


class DemoScriptsTest(unittest.TestCase):
    def test_generated_credentials_are_private_unique_not_printed_and_never_overwritten(self):
        with tempfile.TemporaryDirectory() as folder:
            target = Path(folder) / ".env.demo"
            command = [sys.executable, str(ROOT / "scripts/init-demo-env.py"), "--output", str(target)]
            first = subprocess.run(command, text=True, capture_output=True, check=True)
            self.assertEqual(0o600, stat.S_IMODE(target.stat().st_mode))
            values = SEED.read_demo_environment(target)
            secrets = [value for key, value in values.items() if "PASSWORD" in key or "SECRET" in key]
            self.assertEqual(len(secrets), len(set(secrets)))
            for value in secrets:
                self.assertNotIn(value, first.stdout + first.stderr)
            before = target.read_bytes()
            second = subprocess.run(command, text=True, capture_output=True)
            self.assertNotEqual(0, second.returncode)
            self.assertEqual(before, target.read_bytes())

    def test_environment_values_are_data_and_not_shell_executed(self):
        with tempfile.TemporaryDirectory() as folder:
            target = Path(folder) / ".env.demo"
            marker = Path(folder) / "must-not-exist"
            target.write_text(f'BACKHAUL_DEMO_DB_PASSWORD="$(touch {marker})"\n')
            target.chmod(0o600)
            values = SEED.read_demo_environment(target)
            self.assertIn("$(touch", values["BACKHAUL_DEMO_DB_PASSWORD"])
            self.assertFalse(marker.exists())

    def test_normal_environment_keys_duplicates_and_public_permissions_are_refused(self):
        with tempfile.TemporaryDirectory() as folder:
            target = Path(folder) / ".env.demo"
            for text in ["MYSQL_PASSWORD=do-not-load-normal-env\n", "BACKHAUL_DEMO_DB_USER=a\nBACKHAUL_DEMO_DB_USER=b\n"]:
                target.write_text(text)
                target.chmod(0o600)
                with self.assertRaises(ValueError):
                    SEED.read_demo_environment(target)
            target.write_text("BACKHAUL_DEMO_DB_USER=demo\n")
            target.chmod(0o644)
            with self.assertRaises(ValueError):
                SEED.read_demo_environment(target)


if __name__ == "__main__":
    unittest.main()
