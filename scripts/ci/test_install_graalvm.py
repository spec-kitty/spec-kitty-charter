"""install_graalvm.sh installs a GraalVM archive only when it matches its pinned SHA-256 (#701).

It runs the real script on a small stand-in archive, with the archive name of a real target, and checks the tool-cache
layout we expect graalvm/setup-graalvm to read: <cache>/<tool>/<version>/<arch>, the "<arch>.complete" marker, exactly
one folder inside, and the ".charter-verified-sha256" file in it; the workflow's check step (check_graalvm_home.sh,
tested here too) proves at runtime that setup-graalvm used it. A wrong digest and a missing pin install nothing.

Standard library only (unittest)::

    python3 -m unittest discover -s scripts/ci -p 'test_*.py'
"""

from __future__ import annotations

import hashlib
import io
import os
import re
import subprocess
import tarfile
import tempfile
import unittest
import zipfile
from pathlib import Path

CI = Path(__file__).resolve().parent
SCRIPT = CI / "install_graalvm.sh"
CHECK = CI / "check_graalvm_home.sh"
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

    def test_a_reinstall_refused_on_its_pin_leaves_nothing_installed(self) -> None:
        self.assertEqual(self.run_script(self.pins(f"{self.digest}  {NAME}\n")).returncode, 0)
        result = self.run_script(self.pins(f"{'0' * 64}  {NAME}\n"))
        self.assertEqual(result.returncode, 1)
        self.assertFalse(self.dest.exists(), "the earlier install must not survive a refused archive")
        self.assertFalse((self.dest.parent / "x64.complete").exists())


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

    def test_an_archive_without_exactly_one_top_entry_is_refused(self) -> None:
        # setup-graalvm reads the folder with readdirSync and wants exactly one entry; hidden entries count too.
        for second in ("other/file", ".hidden"):
            with self.subTest(second=second):
                archive = self.tar(NAME, [f"{TOP}/bin/java", second])
                result = self.install(archive, f"{self.digest(archive)}  {NAME}\n")
                self.assertEqual(result.returncode, 1)
                self.assertIn("exactly one top folder", result.stderr)
                self.assertFalse((self.cache / TOOL / "25.0.2" / "x64.complete").exists())


class CheckGraalvmHomeTest(unittest.TestCase):
    """check_graalvm_home.sh passes only a GRAALVM_HOME holding the marker with the pinned digest."""

    DIGEST = "ab" * 32

    def setUp(self) -> None:
        self._tmp = tempfile.TemporaryDirectory()
        self.tmp = Path(self._tmp.name)
        self.pins = self.tmp / "pins.sha256"
        self.pins.write_text(f"{self.DIGEST}  {NAME}\n", encoding="utf-8")

    def tearDown(self) -> None:
        self._tmp.cleanup()

    def install(self, top: Path, home: Path, marker: str | None) -> None:
        (home / "bin").mkdir(parents=True)
        tool = home / "bin" / "native-image"
        tool.write_text("#!/bin/sh\n", encoding="utf-8")
        tool.chmod(0o755)
        if marker is not None:
            (top / ".charter-verified-sha256").write_text(marker + "\n", encoding="utf-8")

    def check(self, home: Path, path_dir: Path) -> subprocess.CompletedProcess[str]:
        env = {**os.environ, "PATH": f"{path_dir}{os.pathsep}{os.environ['PATH']}"}
        return subprocess.run(["bash", str(CHECK), str(home), NAME, str(self.pins)],
                              capture_output=True, text=True, check=False, env=env)

    def test_the_verified_install_passes_on_linux_and_macos_layouts(self) -> None:
        for layout in ("", "Contents/Home"):
            with self.subTest(layout=layout or "flat"):
                top = self.tmp / (layout.replace("/", "-") or "flat") / TOP
                home = top / layout if layout else top
                self.install(top, home, self.DIGEST)
                result = self.check(home, home / "bin")
                self.assertEqual(result.returncode, 0, result.stderr)

    def test_a_missing_or_wrong_marker_fails(self) -> None:
        for name, marker in (("missing", None), ("wrong", "0" * 64)):
            with self.subTest(marker=name):
                top = self.tmp / name / TOP
                self.install(top, top, marker)
                result = self.check(top, top / "bin")
                self.assertEqual(result.returncode, 1)
                self.assertIn("is not the install verified", result.stderr)

    def test_a_native_image_from_elsewhere_fails(self) -> None:
        top = self.tmp / "verified" / TOP
        self.install(top, top, self.DIGEST)
        other = self.tmp / "other" / TOP
        self.install(other, other, None)
        result = self.check(top, other / "bin")
        self.assertEqual(result.returncode, 1)
        self.assertIn("is not the one in", result.stderr)


class WorkflowPinsTest(unittest.TestCase):
    """The matrix, the pins, the download URL and setup-graalvm name one GraalVM release and the same archives."""

    def test_every_matrix_archive_is_pinned_with_a_matching_arch(self) -> None:
        text = WORKFLOW.read_text(encoding="utf-8")
        version = re.search(r'GRAALVM_VERSION: "([0-9.]+)"', text).group(1)
        self.assertIn("releases/download/jdk-$GRAALVM_VERSION/$ARCHIVE", text)
        self.assertIn("java-version: ${{ env.GRAALVM_VERSION }}", text)
        # Each matrix entry is a "- runner:" block; read its keys whatever their order.
        entries = [dict(re.findall(r"^\s+([\w-]+): (\S+)$", block, re.M))
                   for block in re.split(r"^\s+- runner: ", text, flags=re.M)[1:]]
        archives = set()
        for entry in entries:
            match = re.fullmatch(r"(linux|macos|windows)-(x64|aarch64)_bin\.(tar\.gz|zip)", entry["graalvm-asset"])
            self.assertIsNotNone(match, entry)
            platform, arch, extension = match.groups()
            self.assertEqual(entry["tool-arch"], {"x64": "x64", "aarch64": "arm64"}[arch], entry)
            self.assertEqual(extension, "zip" if platform == "windows" else "tar.gz", entry)
            archives.add(f"graalvm-community-jdk-{version}_{entry['graalvm-asset']}")
        self.assertEqual(len(archives), 3)
        pinned = {}
        for line in PINS.read_text(encoding="utf-8").splitlines():
            digest, name = line.split("  ")
            self.assertRegex(digest, r"^[0-9a-f]{64}$")
            pinned[name] = digest
        self.assertEqual(archives, set(pinned), "every matrix archive is pinned, and nothing else")


if __name__ == "__main__":
    unittest.main()
