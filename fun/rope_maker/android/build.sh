#!/usr/bin/env bash
set -euo pipefail

project="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
: "${ANDROID_PLATFORM_JAR:?Set ANDROID_PLATFORM_JAR to the Android 36 android.jar}"
: "${ANDROID_BUILD_TOOLS:?Set ANDROID_BUILD_TOOLS to the Android 36.0.0 Build-Tools directory}"
: "${ANDROID_ECJ_JAR:?Set ANDROID_ECJ_JAR to ecj-3.42.0.jar}"
output="$(realpath -m -- "${1:-$PWD/rope_maker-v1.2.0.apk}")"
work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
mkdir -p "$work"/{r,dex,classes} "$(dirname -- "$output")"

python3 - "$ANDROID_PLATFORM_JAR" "$work/framework.jar" <<'PY'
import sys
from zipfile import ZipFile, ZIP_DEFLATED

# ECJ uses the JDK's core Java libraries, so keep only the Android API classes.
core = ("java/", "javax/", "org/w3c/dom/", "org/xml/sax/", "org/ietf/jgss/")
with ZipFile(sys.argv[1]) as platform, ZipFile(sys.argv[2], "w", ZIP_DEFLATED) as framework:
    for entry in platform.namelist():
        if entry.endswith(".class") and not entry.startswith(core):
            framework.writestr(entry, platform.read(entry))
PY
"${ANDROID_BUILD_TOOLS}/aapt2" compile --dir "$project/src/main/res" -o "$work/resources.zip"
"${ANDROID_BUILD_TOOLS}/aapt2" link -I "$ANDROID_PLATFORM_JAR" \
  --manifest "$project/src/main/AndroidManifest.xml" --custom-package com.profans.pulseprank \
  --java "$work/r" -o "$work/base.apk" "$work/resources.zip"
mapfile -d '' sources < <(find "$project/src/main/java" "$work/r" -name '*.java' -print0)
java -jar "$ANDROID_ECJ_JAR" -17 -encoding UTF-8 -proc:none -cp "$work/framework.jar" \
  -d "$work/classes" "${sources[@]}"
mapfile -d '' classes < <(find "$work/classes" -name '*.class' -print0)
"${ANDROID_BUILD_TOOLS}/d8" --release --lib "$ANDROID_PLATFORM_JAR" --min-api 28 \
  --output "$work/dex" "${classes[@]}"
touch -t 198001010000 "$work/dex/classes.dex"
(cd "$work/dex" && zip -q -X -0 ../base.apk classes.dex)
"${ANDROID_BUILD_TOOLS}/zipalign" -f -p 4 "$work/base.apk" "$work/aligned.apk"

if [[ -n "${SIGNING_KEYSTORE:-}" ]]; then
  : "${SIGNING_ALIAS:?Set the signing key alias}"
  : "${ARC_SIGNING_PASSWORD:?Export the signing keystore password}"
  "${ANDROID_BUILD_TOOLS}/apksigner" sign --ks "$SIGNING_KEYSTORE" --ks-key-alias "$SIGNING_ALIAS" \
    --ks-pass env:ARC_SIGNING_PASSWORD --v4-signing-enabled false \
    --out "$output" "$work/aligned.apk"
else
  cp "$work/aligned.apk" "$output"
fi
