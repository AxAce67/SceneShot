#!/usr/bin/env bash
# Some jars run on several Minecraft versions (games in build.gradle.kts). Builds those with each version and checks that
# the code in the jar comes out the same every time.
set -euo pipefail
cd "$(dirname "$0")/.."
OUT=build/same-jars
rm -rf "$OUT" && mkdir -p "$OUT"
bad=0
VERSION="$(sed -n 's/^version=//p' gradle.properties)" # build/libs may hold older jars too
code() { # <jar>: a line for each class
  python3 -c 'import sys, zipfile, zlib
z = zipfile.ZipFile(sys.argv[1])
for n in sorted(z.namelist()):
    if n.endswith((".class", ".accesswidener")): print(n, zlib.crc32(z.read(n)))' "$1"
}
while IFS=: read -r jar games; do
  for game in $games; do
    ./gradlew ":fabric-$jar:assemble" "-Pgame=$game" --console=plain -q
    code "fabric-$jar/build/libs/SceneShot-$VERSION+$jar.jar" >"$OUT/$jar-$game"
    if cmp -s "$OUT/$jar-${games%% *}" "$OUT/$jar-$game"; then echo "$jar on $game: same"; else echo "$jar on $game: DIFFERENT"; bad=1; fi
  done
done < <(sed -n 's/^    "\([0-9.]*\)" to listOf(\(.*\)),$/\1:\2/p' build.gradle.kts | tr -d '",')
exit $bad
