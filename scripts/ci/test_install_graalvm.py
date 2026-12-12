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
import zipfile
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


class MoreArchiveShapesTest(unittest.TestCase):
    """The zip branch (windows-x64), duplicate pins, and archives that do not hold exactly one top folder."""

    def setUp(self) -> None:
        self._tmp = tempfile.TemporaryDirectory()
        self.tmp = Path(self._tmp.name)
        self.cache = self.tmp / "toolcache"

    def tearDown(self) -> None:
        self._tmp.cleanup()

    def install(self, archive: Path, pins_text: str) -> subprocess.CompletedProcess[str]:
        pins = self.tmp / "pins.sha256"
        pins.write_text(pins_text, encoding="utf-8")
        return subprocess.run(
            ["bash", str(SCRIPT), str(archive), str(pins), str(self.cache), "x64"],
            capture_output=True, text=True, check=False)

    def tar(self, name: str, members: list[str]) -> Path:
        archive = self.tmp / name
        with tarfile.open(archive, "w:gz") as tar:
            for member in members:
                info = tarfile.TarInfo(member)
                info.size = 0
                tar.addfile(info, io.BytesIO(b""))
        return archive

    @staticmethod
    def digest(archive: Path) -> str:
        return hashlib.sha256(archive.read_bytes()).hexdigest()

    def test_a_matching_zip_is_installed(self) -> None:
        name = "graalvm-community-jdk-25.0.2_windows-x64_bin.zip"
        archive = self.tmp / name
        with zipfile.ZipFile(archive, "w") as zip_file:
            zip_file.writestr(f"{TOP}/bin/java.exe", b"stand-in")
        result = self.install(archive, f"{self.digest(archive)}  {name}\n")
        self.assertEqual(result.returncode, 0, result.stderr)
        dest = self.cache / "graalvm-community-jdk-25.0.2_windows-x64_bin" / "25.0.2" / "x64"
        self.assertTrue((dest.parent / "x64.complete").is_file())
        self.assertTrue((dest / TOP / "bin" / "java.exe").is_file())
        self.assertTrue((dest / TOP / ".charter-verified-sha256").is_file())

    def test_an_archive_pinned_twice_is_refused(self) -> None:
        archive = self.tar(NAME, [f"{TOP}/bin/java"])
        line = f"{self.digest(archive)}  {NAME}\n"
        result = self.install(archive, line + line)
        self.assertEqual(result.returncode, 1)
        self.assertIn("pinned more than once", result.stderr)
        self.assertFalse(self.cache.exists())

    def test_an_archive_with_two_top_folders_is_refused(self) -> None:
        archive = self.tar(NAME, [f"{TOP}/bin/java", "other/file"])
        result = self.install(archive, f"{self.digest(archive)}  {NAME}\n")
        self.assertEqual(result.returncode, 1)
        self.assertIn("exactly one top folder", result.stderr)
        self.assertFalse((self.cache / TOOL / "25.0.2" / "x64.complete").exists())

    def test_a_hidden_top_level_entry_counts_as_an_entry(self) -> None:
        archive = self.tar(NAME, [f"{TOP}/bin/java", ".hidden"])
        result = self.install(archive, f"{self.digest(archive)}  {NAME}\n")
        self.assertEqual(result.returncode, 1, "setup-graalvm counts hidden entries, so the script must too")
        self.assertIn("exactly one top folder", result.stderr)


class WorkflowConsistencyTest(unittest.TestCase):
    """Each matrix target's tool-arch fits its archive, and one GraalVM version is named everywhere."""

    def test_the_matrix_archives_arch_and_version_agree(self) -> None:
        text = WORKFLOW.read_text(encoding="utf-8")
        pairs = re.findall(r"graalvm-archive: (\S+)\n\s+tool-arch: (\S+)", text)
        self.assertEqual(len(pairs), 4)
        versions = set()
        for archive, tool_arch in pairs:
            match = re.fullmatch(r"graalvm-community-jdk-([0-9.]+)_(linux|macos|windows)-(x64|aarch64)_bin\.(tar\.gz|zip)",
                                 archive)
            self.assertIsNotNone(match, archive)
            version, platform, arch, extension = match.groups()
            self.assertEqual(tool_arch, {"x64": "x64", "aarch64": "arm64"}[arch], archive)
            self.assertEqual(extension, "zip" if platform == "windows" else "tar.gz", archive)
            versions.add(version)
        self.assertEqual(len(versions), 1, versions)
        version = versions.pop()
        self.assertIn(f'java-version: "{version}"\n          distribution: graalvm-community', text)
        self.assertEqual(set(re.findall(r"graalvm-ce-builds/releases/download/jdk-([0-9.]+)/", text)), {version})


if __name__ == "__main__":
    unittest.main()
