#!/usr/bin/env python3
"""Bootstrap only the pinned Maven distribution; never retry a build or test command."""
import hashlib
import http.client
import os
from pathlib import Path
import re
import shutil
import socket
import stat
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]


def configuration(root):
    properties = dict(line.strip().split("=", 1) for line in
                      (root / "backend/.mvn/wrapper/maven-wrapper.properties").read_text().splitlines()
                      if "=" in line and not line.lstrip().startswith("#"))
    url = properties["distributionUrl"]
    parsed = urllib.parse.urlsplit(url)
    name = re.fullmatch(r"apache-maven-([0-9]+\.[0-9]+\.[0-9]+)-bin\.zip", Path(parsed.path).name)
    checksum = properties.get("distributionSha256Sum", "")
    if (parsed.scheme != "https" or parsed.netloc != "repo.maven.apache.org" or parsed.query or parsed.fragment
            or not name or not re.fullmatch(r"[0-9a-f]{64}", checksum)):
        raise ValueError("Expected a pinned public Maven Central ZIP URL and SHA-256")
    return url, checksum, "apache-maven-" + name.group(1)


def wrapper_hash(url):
    # Maven Wrapper only-script uses Java String.hashCode formatted as unsigned hexadecimal.
    result = 0
    for character in url:
        result = (31 * result + ord(character)) & 0xffffffff
    return format(result, "x")


def digest(path):
    with path.open("rb") as source:
        return hashlib.file_digest(source, "sha256").hexdigest()


def download(url, target, opener=urllib.request.urlopen, pause=time.sleep, attempts=3):
    for attempt in range(1, attempts + 1):
        try:
            with opener(url, timeout=30) as response, target.open("wb") as output:
                shutil.copyfileobj(response, output)
                length = response.headers.get("Content-Length")
                if length and output.tell() < int(length):
                    raise http.client.IncompleteRead(b"", int(length) - output.tell())
            print(f"Maven download: attempt={attempt} HTTP=200", flush=True)
            return
        except urllib.error.HTTPError as failure:
            status = failure.code
            failure.close()
            retryable = status in (408, 429) or 500 <= status <= 599
            diagnostic = f"HTTP={status}"
        except (urllib.error.URLError, TimeoutError, socket.timeout, ConnectionError,
                http.client.IncompleteRead) as failure:
            retryable = True
            diagnostic = "network=" + type(failure).__name__
        target.unlink(missing_ok=True)
        print(f"Maven download: attempt={attempt} {diagnostic} retryable={retryable}", flush=True)
        if not retryable or attempt == attempts:
            raise RuntimeError("Pinned Maven download failed; build/tests were not started") from None
        pause(attempt)  # Bounded download-only backoff: 1s, 2s; no test/build retry.


def install(archive, home, distribution):
    with zipfile.ZipFile(archive) as bundle:
        for entry in bundle.infolist():
            path = Path(entry.filename)
            mode = entry.external_attr >> 16
            if (path.is_absolute() or ".." in path.parts or not path.parts
                    or path.parts[0] != distribution or stat.S_ISLNK(mode)):
                raise ValueError("Unsafe Maven ZIP entry; installation refused")
        home.parent.mkdir(parents=True, exist_ok=True)
        with tempfile.TemporaryDirectory(prefix="maven-install-", dir=home.parent) as stage:
            bundle.extractall(stage)
            extracted = Path(stage) / distribution
            if not (extracted / "bin/mvn").is_file():
                raise ValueError("Maven executable missing from verified ZIP")
            for entry in bundle.infolist():
                mode = (entry.external_attr >> 16) & 0o777
                if mode:
                    (Path(stage) / entry.filename).chmod(mode)
            (extracted / "bin/mvn").chmod(0o755)
            # Replace only this exact version/URL's disposable Wrapper tool cache.
            if home.exists():
                shutil.rmtree(home)
            extracted.rename(home)


def bootstrap(root=ROOT, cache=None, downloader=download):
    url, checksum, distribution = configuration(root)
    cache = cache or root / ".local-tools/maven-distributions"
    cache.mkdir(parents=True, exist_ok=True)
    archive = cache / (checksum + ".zip")
    if archive.exists():
        if digest(archive) != checksum:
            raise ValueError("Cached Maven ZIP SHA-256 mismatch; no install or retry")
        print("Maven distribution cache: HIT; SHA-256 verified", flush=True)
    else:
        with tempfile.TemporaryDirectory(prefix="maven-download-", dir=cache) as stage:
            downloaded = Path(stage) / "distribution.zip"
            downloader(url, downloaded)
            if digest(downloaded) != checksum:
                raise ValueError("Downloaded Maven ZIP SHA-256 mismatch; no install or retry")
            downloaded.replace(archive)
        print("Maven distribution cache: MISS; download SHA-256 verified", flush=True)
    wrapper_cache = Path(os.environ.get("MAVEN_USER_HOME", root / ".local-tools/wrapper-cache"))
    home = wrapper_cache / "wrapper/dists" / distribution / wrapper_hash(url)
    marker = home / ".backhaul-distribution-sha256"
    if not (marker.is_file() and marker.read_text().strip() == checksum and (home / "bin/mvn").is_file()):
        install(archive, home, distribution)
        marker.write_text(checksum + "\n")
    print(f"Pinned {distribution} installed for Maven Wrapper; no build/tests executed", flush=True)
    return home


if __name__ == "__main__":
    try:
        bootstrap()
    except (OSError, ValueError, KeyError, RuntimeError, zipfile.BadZipFile) as failure:
        # Print safe categories, never environment values, response bodies or credential-bearing URLs.
        raise SystemExit("Maven bootstrap failed: " + type(failure).__name__ + ": " + str(failure))
