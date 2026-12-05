#!/usr/bin/env python3
"""Check basic ARM64 APK structure; this does not validate game runtime."""
import argparse
import struct
import zipfile
from pathlib import Path


def verify(path):
    with zipfile.ZipFile(path) as apk:
        names = set(apk.namelist())
        if apk.testzip() is not None:
            raise ValueError("APK contains a corrupt ZIP member")
        for required in ("AndroidManifest.xml", "classes.dex"):
            if required not in names:
                raise ValueError(f"Missing {required}")
        libraries = sorted(n for n in names if n.startswith("lib/") and n.endswith(".so"))
        if not libraries:
            raise ValueError("No native libraries")
        for name in libraries:
            if not name.startswith("lib/arm64-v8a/"):
                raise ValueError(f"Unexpected ABI: {name}")
            with apk.open(name) as lib:
                header = lib.read(20)
            if (len(header) != 20 or header[:6] != b"\x7fELF\x02\x01"
                    or struct.unpack_from("<H", header, 18)[0] != 183):
                raise ValueError(f"Not a little-endian AArch64 ELF: {name}")
        for required in ("libmain.so", "libxrEngine.so", "libxrGame.so"):
            if f"lib/arm64-v8a/{required}" not in names:
                raise ValueError(f"Missing native library: {required}")
        for mode in ("soc", "cs", "cop"):
            if not any(n.startswith(f"assets/{mode}/") and not n.endswith("/") for n in names):
                raise ValueError(f"Missing game overlay: {mode}")
        return len(libraries)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    args = parser.parse_args()
    try:
        count = verify(args.apk)
    except (OSError, ValueError, zipfile.BadZipFile) as exc:
        parser.exit(1, f"APK verification failed: {exc}\n")
    print(f"APK structure OK: {count} ARM64 native libraries, 3 overlays")


if __name__ == "__main__":
    main()
