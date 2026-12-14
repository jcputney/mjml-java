#!/usr/bin/env bash
# Run from any directory. Reference output is temporary, never a fixture update.
set -euo pipefail
cd "$(dirname "$0")/.."
golden="$PWD/mjml-java-core/src/test/resources/golden"
work=$(mktemp -d "${TMPDIR:-/tmp}/mjml-parity.XXXXXXXX")
trap 'rm -rf "$work"' EXIT
mkdir "$work/reference" "$work/v5"
npx --yes mjml@4.18.0 "$golden/*.mjml" -o "$work/reference"
npx --yes mjml@5.4.1 "$golden/*.mjml" -o "$work/v5"
mvn -B -ntp -pl mjml-java-core test -Dtest=GoldenFileTest \
  "-Dmjml.referenceDirectory=$work/reference" "-Dmjml.referenceDirectoryV5=$work/v5"
