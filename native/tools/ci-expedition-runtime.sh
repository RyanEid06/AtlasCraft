#!/usr/bin/env bash
# Install only the pinned builder and Android library in the runner's scratch space.
set -euo pipefail
tmp="${RUNNER_TEMP:?}/atlas-expedition-4.8"
release='https://github.com/godotengine/godot-builds/releases/download/4.8-stable'
runtime='https://maven-central.storage-download.googleapis.com/maven2/org/godotengine/godot/4.8.0.stable'
editor='Godot_v4.8-stable_linux.x86_64'
maven="$tmp/maven"
artifact="$maven/org/godotengine/godot/4.8.0.stable"
mkdir -p "$tmp" "$artifact"
curl -fsSL --retry 2 --max-time 200 --max-filesize 80000000 "$release/$editor.zip" -o "$tmp/$editor.zip"
curl -fsSL --retry 2 --max-time 200 --max-filesize 115000000 "$release/godot-lib.4.8.stable.template_release.aar" -o "$artifact/godot-4.8.0.stable.aar"
curl -fsSL --retry 2 --max-time 60 --max-filesize 100000 "$runtime/godot-4.8.0.stable.pom" -o "$artifact/godot-4.8.0.stable.pom"
printf '%s  %s\n' \
  df6cc1aa1dab73ae61bfe9607a4cbcd8e9d8312f1c2792bc7234c2c3bb3b8893 "$tmp/$editor.zip" \
  a7e308917ebb6e39ef584d4d36b06cd7b5c8cd8b74bb42e9973eb1c079a9c6d9 "$artifact/godot-4.8.0.stable.aar" \
  ff06478ec3fb0e96d3636414b3c8992eb05b42217af55063311bd0a5b90fccaa "$artifact/godot-4.8.0.stable.pom" | sha256sum -c -
unzip -qo "$tmp/$editor.zip" -d "$tmp"
chmod +x "$tmp/$editor"
touch "$tmp/._sc_"
printf 'ATLAS_GODOT_4_8=%s\nATLAS_GODOT_LOCAL_MAVEN=%s\n' "$tmp/$editor" "$maven" >> "${GITHUB_ENV:?}"
