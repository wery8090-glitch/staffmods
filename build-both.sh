#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
GRADLE=${GRADLE:-./gradlew}
VERSION=1.21.11
ARTIFACT_VERSION=1.2.0

"$GRADLE" --no-daemon clean build -Pminecraft_version="$VERSION"
built="build/libs/YNG-Staff-Client-${VERSION}-${ARTIFACT_VERSION}.jar"
test -s "$built"
mkdir -p dist
cp "$built" "dist/YNG-Staff-Client-${VERSION}.jar"
echo "Created dist/YNG-Staff-Client-${VERSION}.jar"
