#!/usr/bin/env bash
# Installs the patched Geyser-Fabric and the Floodgate-Fabric jars (built by scripts/build-deps.sh) into the
# project-local Maven repository libs/maven, so Fabric Loom can nest them (jar-in-jar).
set -euo pipefail
cd "$(dirname "$0")/.."
GROUP_PATH="io/github/faustimangoyt/multicrossplay/deps"
install_jar() {
  local artifact="$1" version="$2" jar="$3"
  local dir="libs/maven/$GROUP_PATH/$artifact/$version"
  mkdir -p "$dir"
  # Stamp the bundled build with its own version (e.g. 2.12.2-mcp.1) so Fabric Loader can tell it apart from an
  # official Geyser/Floodgate jar: MultiCrossPlay++ depends on exactly this build, and Loader picks it (or explains
  # the conflict) instead of silently loading another one without the hooks MultiCrossPlay++ needs.
  python3 - "$jar" "$dir/$artifact-$version.jar" "$version" <<'PY'
import json, sys, zipfile
src, dst, version = sys.argv[1:4]
with zipfile.ZipFile(src) as zin, zipfile.ZipFile(dst, "w") as zout:
    for item in zin.infolist():
        data = zin.read(item.filename)
        if item.filename == "fabric.mod.json":
            meta = json.loads(data)
            meta["version"] = version
            data = json.dumps(meta, ensure_ascii=False).encode("utf-8")
        zout.writestr(item, data)
PY
  cat > "$dir/$artifact-$version.pom" <<POM
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>io.github.faustimangoyt.multicrossplay.deps</groupId>
  <artifactId>$artifact</artifactId>
  <version>$version</version>
  <packaging>jar</packaging>
</project>
POM
  echo "Installed $artifact $version"
}
GEYSER_VERSION="2.12.2-mcp.1"
FLOODGATE_VERSION="2.2.8-mcp.1"
install_jar geyser-fabric "$GEYSER_VERSION" libs/Geyser-Fabric.jar
install_jar floodgate-fabric "$FLOODGATE_VERSION" libs/floodgate-fabric.jar
# Minecraft-independent Geyser core for 1.21.11, 26.1, 26.2 and 26.3 (same Geyser build, platform layer removed)
python3 scripts/make-geyser-core.py libs/Geyser-Fabric.jar libs/geyser-core.jar "$GEYSER_VERSION"
install_jar geyser-core "$GEYSER_VERSION" libs/geyser-core.jar
