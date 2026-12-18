#!/usr/bin/env bash
# Rebuilds the two bundled mods from their public source code, exactly as shipped in MultiCrossPlay++:
#   - Geyser (Fabric), branch feature/26.4 at patches/geyser/BASE_COMMIT + patches/geyser/*.patch
#   - Floodgate (Fabric), unmodified, at patches/FLOODGATE_COMMIT
# Then installs them into libs/maven (scripts/install-local-deps.sh) so `./gradlew build` can bundle them.
#
# Requirements: git, a Java 25 JDK (JAVA_HOME or `java` on PATH), internet access. Takes ~10 minutes the first time.
# Usage: scripts/build-deps.sh [work-dir]   (default work-dir: build/deps-src)
set -euo pipefail
cd "$(dirname "$0")/.."
root="$(pwd)"
work="${1:-$root/build/deps-src}"
geyser_commit="$(tr -d '[:space:]' < patches/geyser/BASE_COMMIT)"
floodgate_commit="$(tr -d '[:space:]' < patches/FLOODGATE_COMMIT)"

java_bin="${JAVA_HOME:+$JAVA_HOME/bin/}java"
java_major="$("$java_bin" -XshowSettings:properties -version 2>&1 | sed -n 's/.*java.specification.version = \([0-9]*\).*/\1/p')"
if [ "${java_major:-0}" -lt 25 ]; then
  echo "error: Java 25 or newer is required (found: ${java_major:-none}). Set JAVA_HOME to a JDK 25." >&2
  exit 1
fi

checkout() { # url dir commit
  local url="$1" dir="$2" commit="$3"
  if [ ! -d "$dir/.git" ]; then
    git clone --quiet "$url" "$dir"
  fi
  git -C "$dir" fetch --quiet origin "$commit" 2>/dev/null || git -C "$dir" fetch --quiet origin
  git -C "$dir" reset --quiet --hard
  git -C "$dir" clean --quiet -fdx
  git -C "$dir" checkout --quiet --detach "$commit"
  git -C "$dir" submodule --quiet update --init --recursive
}

mkdir -p "$work"

echo "==> Geyser @ $geyser_commit"
checkout https://github.com/GeyserMC/Geyser.git "$work/geyser" "$geyser_commit"
for patch in patches/geyser/*.patch; do
  echo "    applying $(basename "$patch")"
  git -C "$work/geyser" apply --whitespace=nowarn "$root/$patch"
done
(cd "$work/geyser" && ./gradlew --no-daemon --quiet :fabric:build -x test)
cp "$work/geyser/bootstrap/mod/fabric/build/libs/Geyser-Fabric.jar" libs/Geyser-Fabric.jar

echo "==> Floodgate @ $floodgate_commit (unmodified)"
checkout https://github.com/GeyserMC/Floodgate-Modded.git "$work/floodgate" "$floodgate_commit"
(cd "$work/floodgate" && ./gradlew --no-daemon --quiet :fabric:build -x test)
cp "$work/floodgate/fabric/build/libs/floodgate-fabric.jar" libs/floodgate-fabric.jar

scripts/install-local-deps.sh

echo "==> Done. SHA-256 of the rebuilt jars (compare with the checksums published with each GitHub release):"
(cd libs && sha256sum Geyser-Fabric.jar floodgate-fabric.jar)
