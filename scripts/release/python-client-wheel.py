#!/usr/bin/env python3
"""Packs the generated Python client as a pure-Python wheel, reproducibly and with the standard library only.

Needs Python 3.11 or later (tomllib).

Usage: python3 -I scripts/release/python-client-wheel.py <generated-dir> <package> <distribution> <out-dir>

  <generated-dir>  what :client-java:generatePythonClientPackage wrote: pyproject.toml and the <package> directory
  <package>        the import package, for example openkitty_charter_client
  <distribution>   the distribution name pip installs, for example openkitty-charter-client
  <out-dir>        where the wheel is written; it must exist

The version, the supported Python versions and the runtime requirements are the generated pyproject.toml's
([project] version, requires-python and dependencies); the version must equal the package's __version__. The wheel
holds the package's files and a .dist-info with METADATA, WHEEL, RECORD and the repository's LICENSE. No build backend
is installed or run, so nothing unpinned enters a release (charter.md, "What must never go wrong"). The same inputs
give the same bytes on any platform: entries are sorted, every entry has the zip epoch as its time and fixed modes,
compiled files (__pycache__, *.pyc) are left out, and entries are stored, not deflated, so no zlib build changes them. Prints the wheel's path. Exit 0 on success, 2 when the input is not usable.
"""

import base64
import hashlib
import pathlib
import re
import sys
import tomllib
import zipfile

EPOCH = (1980, 1, 1, 0, 0, 0)
TAG = "py3-none-any"


def fail(message: str) -> None:
    print(f"python-client-wheel: {message}", file=sys.stderr)
    sys.exit(2)


def record_hash(data: bytes) -> str:
    digest = base64.urlsafe_b64encode(hashlib.sha256(data).digest()).rstrip(b"=").decode("ascii")
    return f"sha256={digest}"


def main(argv: list[str]) -> None:
    if len(argv) != 4:
        fail("usage: python-client-wheel.py <generated-dir> <package> <distribution> <out-dir>")
    generated, package, distribution, out = (pathlib.Path(argv[0]), argv[1], argv[2], pathlib.Path(argv[3]))
    if not re.fullmatch(r"[a-z][a-z0-9_]*", package):
        fail(f"{package} is not an import package name")
    if not re.fullmatch(r"[a-z][a-z0-9-]*", distribution):
        fail(f"{distribution} is not a distribution name")
    source = generated / package
    if not (source / "__init__.py").is_file():
        fail(f"{source} holds no __init__.py")
    if not out.is_dir():
        fail(f"{out} is not a directory")
    project = tomllib.loads((generated / "pyproject.toml").read_text(encoding="utf-8")).get("project", {})
    version = project.get("version")
    if not version:
        fail("pyproject.toml has no [project] version")
    declared = re.search(r'^__version__ = "([^"]+)"$', (source / "__init__.py").read_text(encoding="utf-8"), re.M)
    if not declared or declared.group(1) != version:
        fail(f"{package}.__version__ is {declared.group(1) if declared else 'missing'}, not {version}")
    licence = pathlib.Path(__file__).resolve().parents[2] / "LICENSE"
    if not licence.is_file():
        fail(f"no LICENSE at {licence}")

    stem = f"{distribution.replace('-', '_')}-{version}"
    dist_info = f"{stem}.dist-info"
    metadata = [
        "Metadata-Version: 2.1",
        f"Name: {distribution}",
        f"Version: {version}",
        "Summary: The client of the Charter service, generated from the charter contract",
        "Home-page: https://github.com/open-kitty/spec-kitty-charter",
        "Author: Open Kitty Community",
        "License: MIT",
    ]
    if project.get("requires-python"):
        metadata.append(f"Requires-Python: {project['requires-python']}")
    metadata += [f"Requires-Dist: {requirement}" for requirement in project.get("dependencies", [])]

    files = sorted(
        path for path in source.rglob("*")
        if path.is_file() and "__pycache__" not in path.parts and path.suffix != ".pyc"
    )
    entries: list[tuple[str, bytes]] = [
        (path.relative_to(generated).as_posix(), path.read_bytes()) for path in files
    ]
    entries.append((f"{dist_info}/LICENSE", licence.read_bytes()))
    entries.append((f"{dist_info}/METADATA", ("\n".join(metadata) + "\n").encode("utf-8")))
    entries.append((
        f"{dist_info}/WHEEL",
        f"Wheel-Version: 1.0\nGenerator: python-client-wheel.py\nRoot-Is-Purelib: true\nTag: {TAG}\n".encode("utf-8"),
    ))
    record = "".join(f"{name},{record_hash(data)},{len(data)}\n" for name, data in entries)
    record += f"{dist_info}/RECORD,,\n"
    entries.append((f"{dist_info}/RECORD", record.encode("utf-8")))

    wheel = out / f"{stem}-{TAG}.whl"
    with zipfile.ZipFile(wheel, "w", compression=zipfile.ZIP_STORED) as archive:
        for name, data in entries:
            info = zipfile.ZipInfo(name, date_time=EPOCH)
            info.external_attr = 0o100644 << 16
            info.compress_type = zipfile.ZIP_STORED
            archive.writestr(info, data)
    print(wheel)


if __name__ == "__main__":
    main(sys.argv[1:])
