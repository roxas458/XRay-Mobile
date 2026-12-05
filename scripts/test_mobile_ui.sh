#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
javac -d "$tmp" android/app/src/main/java/org/openxray/MobileUiPolicy.java scripts/tests/MobileUiPolicyTest.java
java -cp "$tmp" org.openxray.MobileUiPolicyTest
