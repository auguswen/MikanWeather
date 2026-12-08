#!/usr/bin/env bash
# Build the MikanWeather v2.2 2.5D runtime frames, master scenes and hashed manifest.
# Requires JDK 17+ on PATH. Outputs to upgrade/assets (bulk PNGs are git-ignored).
set -euo pipefail
cd "$(dirname "$0")/.."
build="$(mktemp -d)"
trap 'rm -rf "$build"' EXIT
mapfile -t files < <(find upgrade/src upgrade/preview -name '*.java')
javac --release 8 -encoding UTF-8 -d "$build" "${files[@]}"
java -cp "$build" tw.mikan.weather.upgrade.WidgetAssets upgrade/assets/drawable upgrade/assets/meta masters
echo 'Assets + manifest written to upgrade/assets.'
