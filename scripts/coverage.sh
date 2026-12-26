#!/bin/sh
# Shows how much of every COBOL file (.cbl, .cob, .cobol) in a folder Séance can translate, and which
# constructs stand in the way. Reads the files only: nothing is compiled or run, and GnuCOBOL is not needed.
# Usage (from anywhere): scripts/coverage.sh <folder>
set -eu
if [ $# -ne 1 ] || [ ! -d "$1" ]; then
  echo "usage: coverage.sh <folder>" >&2
  exit 2
fi
root=$(cd "$(dirname "$0")/.." && pwd)
folder=$(cd "$1" && pwd)
cd "$root"
mvn -q -pl seance-core -am compile
exec java -cp seance-core/target/classes dev.seance.core.coverage.CoverageMain "$folder"
