"""install_graalvm.sh installs a GraalVM archive only when it matches its pinned SHA-256 (#701).

It runs the real script on a small stand-in archive, with the archive name of a real target, and checks the tool-cache
layout graalvm/setup-graalvm reads: <cache>/<tool>/<version>/<arch>, the "<arch>.complete" marker, exactly one folder
inside, and the ".charter-verified-sha256" file in it. A wrong digest and a missing pin install nothing.

Standard library only (unittest)::

    python3 -m unittest discover -s scripts/ci -p 'test_*.py'
"""

from __future__ import annotations

import hashlib
import io
import re
import subprocess
import tarfile
import tempfile
import unittest
from pathlib import Path

CI = Path(__file__).resolve().parent
SCRIPT = CI / "install_graalvm.sh"
PINS = CI / "graalvm-ce.sha256"
NAME = "graalvm-community-jdk-25.0.2_linux-x64_bin.tar.gz"
TOOL = "graalvm-community-jdk-25.0.2_linux-x64_bin"
TOP = "graalvm-community-openjdk-25.0.2+10.1"
WORKFLOW = CI.parents[1] / ".github" / "workflows" / "service-native.yml"


def stand_in_archive(directory: Path) -> Path:
    """A .tar.gz with one top folder holding bin/java, named as the real linux-x64 archive is."""
    archive = directory / NAME
    with tarfile.open(archive, "w:gz") as tar:
        data = b"#!/bin/sh\necho stand-in\n"
        info = tarfile.TarInfo(f"{TOP}/bin/java")
        info.size = len(data)
        info.mode = 0o755
        tar.addfile(info, io.BytesIO(data))
    return archive


class InstallGraalvmTest(unittest.TestCase):
    def setUp(self) -> None:
        self._tmp = tempfile.TemporaryDirectory()
        self.tmp = Path(self._tmp.name)
        self.archive = stand_in_archive(self.tmp)
        self.digest = hashlib.sha256(self.archive.read_bytes()).hexdigest()
        self.cache = self.tmp / "toolcache"
        self.dest = self.cache / TOOL / "25.0.2" / "x64"

    def tearDown(self) -> None:
        self._tmp.cleanup()

    def pins(self, line: str) -> Path:
        path = self.tmp / "pins.sha256"
        path.write_text(line, encoding="utf-8")
        return path

    def run_script(self, pins: Path) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            ["bash", str(SCRIPT), str(self.archive), str(pins), str(self.cache), "x64"],
            capture_output=True, text=True, check=False)

    def test_a_matching_archive_is_installed_where_setup_graalvm_finds_it(self) -> None:
        result = self.run_script(self.pins(f"{self.digest}  {NAME}\n"))
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertTrue((self.dest.parent / "x64.complete").is_file())
        self.assertEqual([p.name for p in self.dest.iterdir()], [TOP], "setup-graalvm needs exactly one entry")
        self.assertTrue((self.dest / TOP / "bin" / "java").is_file())
        self.assertEqual((self.dest / TOP / ".charter-verified-sha256").read_text().strip(), self.digest)

    def test_a_wrong_digest_is_refused_and_installs_nothing(self) -> None:
        result = self.run_script(self.pins(f"{'0' * 64}  {NAME}\n"))
        self.assertEqual(result.returncode, 1)
        self.assertIn("SHA-256 mismatch", result.stderr)
        self.assertIn(self.digest, result.stderr)
        self.assertFalse(self.cache.exists(), "a refused archive must leave no install and no marker")

    def test_an_archive_with_no_pin_is_refused(self) -> None:
        result = self.run_script(self.pins(f"{self.digest}  some-other-archive.tar.gz\n"))
        self.assertEqual(result.returncode, 1)
        self.assertIn("no pinned SHA-256", result.stderr)
        self.assertFalse(self.cache.exists())

    def test_the_pins_cover_every_target_the_native_workflow_builds(self) -> None:
        pinned = {}
        for line in PINS.read_text(encoding="utf-8").splitlines():
            digest, name = line.split("  ")
            self.assertRegex(digest, r"^[0-9a-f]{64}$")
            pinned[name] = digest
        archives = set(re.findall(r"graalvm-archive: (\S+)", WORKFLOW.read_text(encoding="utf-8")))
        self.assertEqual(len(archives), 4)
        self.assertEqual(archives, set(pinned), "every matrix archive is pinned, and nothing else")


if __name__ == "__main__":
    unittest.main()
