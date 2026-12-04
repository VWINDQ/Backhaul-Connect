import contextlib
import hashlib
import http.server
import importlib.util
import io
import os
from pathlib import Path
import subprocess
import tempfile
import threading
import unittest
from unittest.mock import patch
import urllib.error
import zipfile

ROOT = Path(__file__).resolve().parents[1]
SPEC = importlib.util.spec_from_file_location("maven_bootstrap", ROOT / "scripts/bootstrap-maven.py")
BOOT = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(BOOT)
URL = "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.10.2/apache-maven-3.10.2-bin.zip"


@contextlib.contextmanager
def server(statuses, payload=b"synthetic distribution", truncate_first=False):
    counts = []

    class Handler(http.server.BaseHTTPRequestHandler):
        def do_GET(self):
            index = len(counts)
            status = statuses[min(index, len(statuses) - 1)]
            counts.append(status)
            self.send_response(status)
            self.send_header("Content-Length", str(len(payload) + (4 if truncate_first and index == 0 else 0)))
            self.end_headers()
            self.wfile.write(payload)

        def log_message(self, *args):
            pass

    with http.server.ThreadingHTTPServer(("127.0.0.1", 0), Handler) as instance:
        worker = threading.Thread(target=instance.serve_forever, daemon=True)
        worker.start()
        try:
            yield f"http://127.0.0.1:{instance.server_port}/distribution.zip", counts
        finally:
            instance.shutdown()
            worker.join(timeout=5)


class MavenBootstrapTest(unittest.TestCase):
    def test_transient_http_failure_retries_only_download_and_reports_status(self):
        pauses = []
        output = io.StringIO()
        with tempfile.TemporaryDirectory() as folder, server([503, 503, 200]) as (url, counts), contextlib.redirect_stdout(output):
            target = Path(folder) / "maven.zip"
            BOOT.download(url, target, pause=pauses.append)
            self.assertEqual(b"synthetic distribution", target.read_bytes())
            self.assertEqual([503, 503, 200], counts)
            self.assertEqual([1, 2], pauses)
        self.assertIn("HTTP=503", output.getvalue())

    def test_permanent_http_failure_is_not_retried_or_body_logged(self):
        output = io.StringIO()
        with tempfile.TemporaryDirectory() as folder, server([404], b"sensitive-response-body") as (url, counts), contextlib.redirect_stdout(output):
            target = Path(folder) / "maven.zip"
            with self.assertRaises(RuntimeError):
                BOOT.download(url, target, pause=lambda _: self.fail("Permanent status retried"))
            self.assertEqual([404], counts)
            self.assertFalse(target.exists())
        self.assertNotIn("sensitive-response-body", output.getvalue())

    def test_rate_limit_attempts_are_bounded_and_leave_no_partial_archive(self):
        pauses = []
        with tempfile.TemporaryDirectory() as folder, server([429]) as (url, counts), contextlib.redirect_stdout(io.StringIO()):
            target = Path(folder) / "maven.zip"
            with self.assertRaises(RuntimeError):
                BOOT.download(url, target, pause=pauses.append)
            self.assertEqual([429, 429, 429], counts)
            self.assertEqual([1, 2], pauses)
            self.assertFalse(target.exists())

    def test_incomplete_response_is_retried_as_network_failure(self):
        pauses = []
        with tempfile.TemporaryDirectory() as folder, server([200], truncate_first=True) as (url, counts), contextlib.redirect_stdout(io.StringIO()):
            target = Path(folder) / "maven.zip"
            BOOT.download(url, target, pause=pauses.append)
            self.assertEqual([200, 200], counts)
            self.assertEqual([1], pauses)
            self.assertEqual(b"synthetic distribution", target.read_bytes())

    def test_network_exception_reports_category_without_sensitive_details(self):
        calls = []
        output = io.StringIO()

        def unavailable(*args, **kwargs):
            calls.append(1)
            raise urllib.error.URLError("private-network-diagnostic")

        with tempfile.TemporaryDirectory() as folder, contextlib.redirect_stdout(output):
            with self.assertRaises(RuntimeError):
                BOOT.download(URL, Path(folder) / "maven.zip", opener=unavailable, pause=lambda _: None)
        self.assertEqual(3, len(calls))
        self.assertIn("URLError", output.getvalue())
        self.assertNotIn("private-network-diagnostic", output.getvalue())

    def fixture(self, folder, unsafe=False):
        root = Path(folder)
        content = io.BytesIO()
        with zipfile.ZipFile(content, "w") as bundle:
            bundle.writestr("apache-maven-3.10.2/bin/mvn", "#!/bin/sh\nprintf 'SYNTHETIC_MAVEN_BOOTSTRAP_TEST\\n'\n")
            if unsafe:
                bundle.writestr("../must-not-exist", "unsafe")
        payload = content.getvalue()
        checksum = hashlib.sha256(payload).hexdigest()
        properties = root / "backend/.mvn/wrapper/maven-wrapper.properties"
        properties.parent.mkdir(parents=True)
        properties.write_text(f"distributionUrl={URL}\ndistributionSha256Sum={checksum}\n")
        return root, payload, checksum

    def test_cache_hit_reverifies_zip_and_installs_at_actual_wrapper_lookup_path(self):
        with tempfile.TemporaryDirectory() as folder, patch.dict(os.environ, {}, clear=True), contextlib.redirect_stdout(io.StringIO()):
            root, payload, checksum = self.fixture(folder)
            calls = []

            def download(url, target):
                calls.append(url)
                target.write_bytes(payload)

            home = BOOT.bootstrap(root=root, downloader=download)
            self.assertEqual("56124771", BOOT.wrapper_hash(URL))
            self.assertTrue((home / "bin/mvn").stat().st_mode & 0o100)
            wrapper = root / "backend/mvnw"
            wrapper.write_bytes((ROOT / "backend/mvnw").read_bytes())
            result = subprocess.run(["sh", str(wrapper), "--version"], text=True, capture_output=True,
                                    env={**os.environ, "MAVEN_USER_HOME": str(root / ".local-tools/wrapper-cache")}, timeout=10)
            self.assertEqual(0, result.returncode, result.stderr)
            self.assertIn("SYNTHETIC_MAVEN_BOOTSTRAP_TEST", result.stdout)
            self.assertNotIn("Downloading", result.stdout + result.stderr)
            BOOT.bootstrap(root=root, downloader=lambda *_: self.fail("Cache hit downloaded"))
            self.assertEqual([URL], calls)
            archive = root / ".local-tools/maven-distributions" / (checksum + ".zip")
            archive.write_bytes(b"corrupt-cache")
            with self.assertRaisesRegex(ValueError, "Cached.*SHA-256"):
                BOOT.bootstrap(root=root, downloader=lambda *_: self.fail("Corrupt cache retried"))

    def test_download_checksum_mismatch_fails_without_install_or_retry(self):
        with tempfile.TemporaryDirectory() as folder, patch.dict(os.environ, {}, clear=True), contextlib.redirect_stdout(io.StringIO()):
            root, payload, checksum = self.fixture(folder)
            calls = []

            def incorrect(url, target):
                calls.append(url)
                target.write_bytes(b"incorrect distribution")

            with self.assertRaisesRegex(ValueError, "Downloaded.*SHA-256"):
                BOOT.bootstrap(root=root, downloader=incorrect)
            self.assertEqual([URL], calls)
            self.assertFalse((root / ".local-tools/wrapper-cache").exists())

    def test_pinned_zip_cannot_extract_outside_distribution(self):
        with tempfile.TemporaryDirectory() as folder, patch.dict(os.environ, {}, clear=True), contextlib.redirect_stdout(io.StringIO()):
            root, payload, checksum = self.fixture(folder, unsafe=True)
            with self.assertRaisesRegex(ValueError, "Unsafe Maven ZIP"):
                BOOT.bootstrap(root=root, downloader=lambda _, target: target.write_bytes(payload))
            self.assertFalse((root / "must-not-exist").exists())

    def test_unpinned_or_credential_bearing_distribution_is_rejected_before_download(self):
        with tempfile.TemporaryDirectory() as folder:
            root, payload, checksum = self.fixture(folder)
            properties = root / "backend/.mvn/wrapper/maven-wrapper.properties"
            for url, pin in [(URL, ""), (URL.replace("https://", "http://"), checksum),
                             (URL.replace("https://", "https://user:private@"), checksum)]:
                properties.write_text(f"distributionUrl={url}\ndistributionSha256Sum={pin}\n")
                with self.assertRaises(ValueError):
                    BOOT.bootstrap(root=root, downloader=lambda *_: self.fail("Invalid config downloaded"))


if __name__ == "__main__":
    unittest.main()
