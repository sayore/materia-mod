#!/usr/bin/env bash
set -euo pipefail

MOD_ID="chipfactory"
VERSION="0.1.0-alpha"
OUT="${1:-dist}"

rm -rf "$OUT"
mkdir -p "$OUT"

copy_jar() {
  local src="$1"
  local dst="$2"
  if [[ ! -f "$src" ]]; then
    echo "ERROR: Missing expected JAR: $src" >&2
    exit 1
  fi
  cp "$src" "$dst"
  echo "Collected: $dst ($(du -h "$dst" | cut -f1))"
}

copy_jar "targets/1.21.1/neoforge/build/libs/${MOD_ID}-neoforge-1.21.1-${VERSION}.jar" "$OUT/${MOD_ID}-1.21.1-neoforge.jar"
copy_jar "targets/1.21.1/fabric/build/libs/${MOD_ID}-fabric-1.21.1-${VERSION}.jar" "$OUT/${MOD_ID}-1.21.1-fabric.jar"
copy_jar "targets/1.20.1/forge/build/libs/${MOD_ID}-forge-1.20.1-${VERSION}.jar" "$OUT/${MOD_ID}-1.20.1-forge.jar"
copy_jar "targets/1.20.1/fabric/build/libs/${MOD_ID}-fabric-1.20.1-${VERSION}.jar" "$OUT/${MOD_ID}-1.20.1-fabric.jar"

(cd "$OUT" && sha256sum "${MOD_ID}"-*.jar > SHA256SUMS.txt && sha256sum -c SHA256SUMS.txt)
