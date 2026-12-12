#!/usr/bin/env bash
# Verifies a GraalVM CE archive against its pinned SHA-256 and installs it into the runner's tool cache, where
# graalvm/setup-graalvm finds it and downloads nothing (#701). It fails closed: an archive with no pin, or whose digest
# differs from its pin, installs nothing and exits 1. It runs on every archive, fresh or restored from the Actions
# cache, so the cache is never a way around the check.
#
#   install_graalvm.sh <archive> <pins-file> <tool-cache-dir> <arch>
#
# <pins-file> holds "<sha256>  <archive file name>" lines (scripts/ci/graalvm-ce.sha256). <arch> is the tool cache's
# architecture folder, Node's os.arch(): x64 or arm64. The install is <tool-cache-dir>/<tool>/<version>/<arch> plus the
# "<arch>.complete" marker, the layout @actions/tool-cache's find() reads; <tool> is the archive name without its
# extension, as setup-graalvm names it. The JDK's own folder gets a ".charter-verified-sha256" file holding the digest,
# so a later step can prove setup-graalvm used this install: a download by setup-graalvm would replace the folder.
set -euo pipefail

die() { echo "install_graalvm: $*" >&2; exit 1; }

[ "$#" -eq 4 ] || die "usage: install_graalvm.sh <archive> <pins-file> <tool-cache-dir> <arch>"
archive=$1 pins=$2 cache=$3 arch=$4
[ -f "$archive" ] || die "no archive at $archive"
[ -f "$pins" ] || die "no pins file at $pins"

name=$(basename "$archive")
case "$name" in
    *.tar.gz) tool=${name%.tar.gz} ;;
    *.zip) tool=${name%.zip} ;;
    *) die "$name is neither .tar.gz nor .zip" ;;
esac
version=$(printf '%s\n' "$tool" | sed -n 's/^graalvm-community-jdk-\([0-9][0-9.]*\)_.*$/\1/p')
[ -n "$version" ] || die "cannot read the Java version from $name"
# An earlier install goes first, so a refused archive leaves no install behind, not even an older one.
dest="$cache/$tool/$version/$arch"
rm -rf "$dest" "$dest.complete"

expected=$(awk -v n="$name" '$2 == n { print $1 }' "$pins")
[ -n "$expected" ] || die "$name has no pinned SHA-256 in $pins; refusing it"
[ "$(printf '%s\n' "$expected" | wc -l)" -eq 1 ] || die "$name is pinned more than once in $pins"

if command -v sha256sum >/dev/null 2>&1; then
    actual=$(sha256sum "$archive" | awk '{ print $1 }')
else
    actual=$(shasum -a 256 "$archive" | awk '{ print $1 }')
fi
if [ "$actual" != "$expected" ]; then
    die "SHA-256 mismatch for $name: pinned $expected, got $actual; refusing it, nothing installed"
fi
echo "install_graalvm: $name matches its pinned SHA-256 $expected"

mkdir -p "$dest"
case "$name" in
    *.tar.gz) tar -xzf "$archive" -C "$dest" ;;
    *.zip)
        # 7z is a Windows program: under Git Bash it needs Windows paths, not MSYS ones.
        if command -v 7z >/dev/null 2>&1 && command -v cygpath >/dev/null 2>&1; then
            7z x -y -bd -o"$(cygpath -w "$dest")" "$(cygpath -w "$archive")" >/dev/null
        else unzip -q "$archive" -d "$dest"; fi ;;
esac
# Hidden entries count too: setup-graalvm reads the folder with readdirSync and wants exactly one entry.
shopt -s dotglob nullglob
entries=("$dest"/*)
shopt -u dotglob nullglob
[ "${#entries[@]}" -eq 1 ] && [ -d "${entries[0]}" ] || die "$name does not hold exactly one top folder"
printf '%s\n' "$expected" >"${entries[0]}/.charter-verified-sha256"
touch "$dest.complete"
echo "install_graalvm: installed into $dest"
