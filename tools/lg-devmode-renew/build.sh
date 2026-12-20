#!/bin/sh
# Builds lg_renew.dex from LgRenew.java (needs a JDK and Android build-tools d8).
# Usage: ./build.sh   -> writes build/lg_renew.dex
set -e
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
D8="$(ls -d "$SDK"/build-tools/*/d8 | sort -V | tail -n 1)"
rm -rf build && mkdir -p build/classes
javac --release 8 -nowarn -d build/classes LgRenew.java
"$D8" --min-api 21 --output build build/classes/*.class
mv build/classes.dex build/lg_renew.dex
rm -rf build/classes
echo "build/lg_renew.dex"
