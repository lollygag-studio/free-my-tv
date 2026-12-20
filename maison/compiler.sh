#!/usr/bin/env bash
# Compile FreeMyTV dans un conteneur jetable, sans réseau et sans droits root.
#   maison/compiler.sh                          produit FreeMyTV.apk
#   maison/compiler.sh tools/check.sh android   compile et lance les tests du projet
set -euo pipefail
cd "$(dirname "$0")/.."
umask 077   # la clé de signature est créée à la première compilation

docker build -q -t freemytv-compilation maison >/dev/null
[ $# -gt 0 ] || set -- ./build.sh
exec docker run --rm --network none --cap-drop ALL --security-opt no-new-privileges \
  --user "$(id -u):$(id -g)" -e HOME=/tmp -v "$PWD:/projet" freemytv-compilation \
  bash -c 'umask 077; exec "$@"' _ "$@"
