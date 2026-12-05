#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
c++ -std=c++17 -Wall -Wextra -Werror -Isrc/xrGame scripts/tests/mobile_save_policy_test.cpp -o "$tmp/save_policy"
"$tmp/save_policy"
