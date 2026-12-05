#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
c++ -std=c++17 -Wall -Wextra -Werror -Isrc/xrScriptEngine scripts/tests/mobile_lua_policy_test.cpp -o "$tmp/lua_policy"
"$tmp/lua_policy"
