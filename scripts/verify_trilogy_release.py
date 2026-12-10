#!/usr/bin/env python3
"""Verify release-specific packaged overlays and absence of retail archive files."""
import argparse
import re
import zipfile
from pathlib import Path

REQUIRED = {
    "soc": "config",
    "cs": "configs",
    "cop": "configs",
}
RETAIL_ARCHIVE = re.compile(r"\.(?:db|xdb)[a-z0-9]*$", re.IGNORECASE)


def verify(path):
    with zipfile.ZipFile(path) as apk:
        names = set(apk.namelist())
        for mode, folder in REQUIRED.items():
            for asset in (f"assets/{mode}/fsgame.ltx",
                          f"assets/{mode}/gamedata/{folder}/openxray.ltx",
                          f"assets/{mode}/gamedata/shaders/gl/deffer_detail_s_flat.vs",
                          f"assets/{mode}/gamedata/shaders/gl/deffer_detail_w_flat.vs"):
                if asset not in names or apk.getinfo(asset).file_size == 0:
                    raise ValueError(f"Missing or empty required overlay: {asset}")
            if not any(n.startswith(f"assets/{mode}/gamedata/scripts/")
                       and n.endswith(".script") and apk.getinfo(n).file_size
                       for n in names):
                raise ValueError(f"Missing bundled scripts: {mode}")
        for name in names:
            if name.startswith("assets/") and RETAIL_ARCHIVE.search(name):
                raise ValueError(f"Unexpected game archive: {name}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    args = parser.parse_args()
    try:
        verify(args.apk)
    except (OSError, ValueError, zipfile.BadZipFile) as exc:
        parser.exit(1, f"Release packaging verification failed: {exc}\n")
    print("Release overlays OK: all three mode configurations, scripts and detail shaders; no packaged .db/.xdb archives")


if __name__ == "__main__":
    main()
