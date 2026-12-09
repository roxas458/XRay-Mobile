#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
c++ -std=c++17 -Wall -Wextra -Werror -Isrc/xrScriptEngine scripts/tests/mobile_export_policy_test.cpp -o "$tmp/export_policy"
"$tmp/export_policy"
