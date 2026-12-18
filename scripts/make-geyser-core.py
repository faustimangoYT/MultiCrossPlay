#!/usr/bin/env python3
# MultiCrossPlay++ - builds the Minecraft-independent Geyser core used on Minecraft 1.21.11, 26.1, 26.2 and 26.3.
#
# Geyser-Fabric (patched, see patches/geyser) is Geyser's platform-independent core plus a small Fabric platform layer
# written against one Minecraft version. This script keeps the core (with its shaded and nested libraries) and drops
# the platform layer: the Fabric entrypoint, mixins, the version-bound org.geysermc.geyser.platform classes and the two
# nested libraries only that layer uses (mini-cloud-fabric and fabric-permissions-api). The command library the core
# itself needs (cloud-core, cloud-services, geantyref) is nested inside mini-cloud-fabric, so it is lifted out and kept.
# MultiCrossPlay++ runs the core
# itself through its own bootstrap, which needs no Minecraft classes, so one core serves every Minecraft version.
#
# usage: make-geyser-core.py <Geyser-Fabric.jar> <output.jar> <version>
import io
import json
import sys
import zipfile

DROP_PREFIXES = (
    "org/geysermc/geyser/platform/",
    "architectury_inject_",
)
DROP_FILES = {
    "geyser.mixins.json",
    "geyser-fabric-refmap.json",
    "geyser.refmap.json",
}
DROP_NESTED = ("fabric-1.", "fabric-permissions-api-")
# Libraries nested in mini-cloud-fabric that Geyser's core (its Standalone command manager) needs
LIFT_FROM_DROPPED = ("cloud-core-", "cloud-services-", "geantyref-")
# Anything left that still points at Minecraft, Fabric or the dropped layer would fail at runtime
FORBIDDEN_REFERENCES = (b"net/minecraft/", b"net/fabricmc/", b"org/geysermc/geyser/platform/", b"architectury_inject_")


def main(src: str, dst: str, version: str) -> None:
    kept_nested = []
    offenders = []
    with zipfile.ZipFile(src) as zin, zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED) as zout:
        meta = json.loads(zin.read("fabric.mod.json"))
        for item in zin.infolist():
            name = item.filename
            if name == "fabric.mod.json" or name in DROP_FILES or name.startswith(DROP_PREFIXES):
                continue
            if name.startswith("META-INF/jars/"):
                jar = name[len("META-INF/jars/"):]
                if not jar:
                    continue
                if jar.startswith(DROP_NESTED):
                    if jar.startswith("fabric-1."):
                        with zipfile.ZipFile(io.BytesIO(zin.read(name))) as dropped:
                            for inner in dropped.infolist():
                                inner_jar = inner.filename[len("META-INF/jars/"):] if inner.filename.startswith("META-INF/jars/") else ""
                                if inner_jar.startswith(LIFT_FROM_DROPPED):
                                    lifted = "META-INF/jars/" + inner_jar
                                    zout.writestr(lifted, dropped.read(inner.filename))
                                    kept_nested.append(lifted)
                    continue
                kept_nested.append(name)
            data = zin.read(name)
            if name.endswith(".class") and any(ref in data for ref in FORBIDDEN_REFERENCES):
                offenders.append(name)
            zout.writestr(item, data)

        core_meta = {
            "schemaVersion": 1,
            "id": "multicrossplay-geyser-core",
            "version": version,
            "name": "Geyser core (bundled with MultiCrossPlay++)",
            "description": "GeyserMC's platform-independent core, run by MultiCrossPlay++ on Minecraft versions without a "
                           "matching Geyser-Fabric. Built from Geyser " + meta.get("version", "?") + " (MIT).",
            "authors": ["GeyserMC"],
            "contact": {"homepage": "https://geysermc.org", "sources": "https://github.com/GeyserMC/Geyser"},
            "license": "MIT",
            "icon": "assets/geyser/icon.png",
            "environment": "*",
            "depends": {"fabricloader": ">=0.16.0"},
            "jars": [{"file": name} for name in kept_nested],
        }
        zout.writestr("fabric.mod.json", json.dumps(core_meta, indent=2, ensure_ascii=False))

    if offenders:
        print("Classes still referencing Minecraft/Fabric/platform code:", *offenders[:20], sep="\n  ", file=sys.stderr)
        sys.exit(1)
    print(f"{dst}: Geyser core {version}, {len(kept_nested)} nested libraries, no Minecraft references")


if __name__ == "__main__":
    if len(sys.argv) != 4:
        sys.exit(__doc__ or "usage: make-geyser-core.py <Geyser-Fabric.jar> <output.jar> <version>")
    main(*sys.argv[1:])
