#!/usr/bin/env bash
# Checks that GRAALVM_HOME, as setup-graalvm set it, is the install install_graalvm.sh verified (#701), and that the
# native-image on PATH comes from it. A download by setup-graalvm would replace the verified folder and its
# ".charter-verified-sha256" file, so a missing or different marker fails the job.
#
#   check_graalvm_home.sh <graalvm-home> <archive file name> <pins-file>
#
# <graalvm-home> is a POSIX path; on macOS it ends in Contents/Home, below the folder that holds the marker.
set -euo pipefail

die() { echo "::error::check_graalvm_home: $*" >&2; exit 1; }

[ "$#" -eq 3 ] || die "usage: check_graalvm_home.sh <graalvm-home> <archive file name> <pins-file>"
home=$1 name=$2 pins=$3
expected=$(awk -v n="$name" '$2 == n { print $1 }' "$pins")
[ -n "$expected" ] || die "$name has no pinned SHA-256 in $pins"
top=${home%/Contents/Home}
marker="$top/.charter-verified-sha256"
[ -f "$marker" ] && [ "$(cat "$marker")" = "$expected" ] \
    || die "GRAALVM_HOME ($home) is not the install verified against the pinned SHA-256 of $name"
tool=$(type -P native-image || type -P native-image.cmd || true)
[ -n "$tool" ] || die "native-image is not on PATH"
[ "$(cd "$(dirname "$tool")" && pwd -P)" = "$(cd "$home/bin" && pwd -P)" ] \
    || die "native-image on PATH ($tool) is not the one in $home/bin"
echo "GRAALVM_HOME is the verified install of $name ($expected), and native-image comes from it"
