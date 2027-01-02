#!/usr/bin/env python3
"""Compare the alpha JAR with the clean build's production outputs."""

from pathlib import Path, PurePosixPath
import sys
from zipfile import ZipFile


def files_under(root):
    return {path.relative_to(root).as_posix(): path for path in root.rglob("*") if path.is_file()}


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def verify(jar_path, contents_path):
    classes = files_under(Path("build/classes/java/main"))
    resources = files_under(Path("build/resources/main"))
    manifest = "META-INF/MANIFEST.MF"
    mod_metadata = "META-INF/neoforge.mods.toml"

    require("com/thirteenalter/eternalfriends/EternalFriends.class" in classes, "Mod entry point was not compiled")
    require(all(name.startswith("com/thirteenalter/eternalfriends/") and name.endswith(".class")
                for name in classes), "Main class output contains an unexpected file")
    require(mod_metadata in resources, "NeoForge mod metadata was not generated")
    for name in resources:
        path = PurePosixPath(name)
        require(
            name in {mod_metadata, "pack.mcmeta", "pack.png"} or (
                path.parts[0] in {"assets", "data"}
                and not any(part.startswith(".") for part in path.parts)
                and path.suffix not in {".key", ".pem", ".p12"}
            ),
            f"Unexpected production resource: {name}",
        )

    with ZipFile(jar_path) as jar:
        files = [entry.filename for entry in jar.infolist() if not entry.is_dir()]
        names = set(files)
        require(len(files) == len(names), "Duplicate files in distribution JAR")
        expected = classes.keys() | resources.keys() | {manifest}
        require(expected == names, f"Distribution mismatch: missing {sorted(expected - names)}, extra {sorted(names - expected)}")
        require(jar.testzip() is None, "Distribution JAR contains a corrupt entry")
        for name, path in (classes | resources).items():
            require(jar.read(name) == path.read_bytes(), f"Distribution file differs from build output: {name}")
        source_resources = files_under(Path("src/main/resources"))
        for name, path in source_resources.items():
            require(name in names and jar.read(name) == path.read_bytes(), f"Source resource missing or changed: {name}")
        fixture = "data/eternalfriends/structure/covenant_test.nbt"
        require(fixture not in names and not any(name.endswith(("Test.class", "Tests.class")) for name in names),
                "Test fixture or test class in distribution JAR")

    contents_path.write_text("\n".join(sorted(names)) + "\n", encoding="utf-8")
    print(f"Verified distribution: {len(classes)} production classes and {len(resources)} resources")


if __name__ == "__main__":
    verify(Path(sys.argv[1]), Path(sys.argv[2]))
