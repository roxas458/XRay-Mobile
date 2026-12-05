#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
javac -d "$tmp" android/app/src/main/java/org/openxray/GameDataLayout.java android/app/src/main/java/org/openxray/ClearSkyCompatibility.java android/app/src/main/java/org/openxray/SocCompatibility.java scripts/tests/SocCompatibilityTest.java
java -cp "$tmp" org.openxray.SocCompatibilityTest
