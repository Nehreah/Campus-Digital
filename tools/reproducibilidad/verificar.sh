#!/usr/bin/env bash
# Verifica que dos compilaciones completas producen el mismo APK.
# Uso: tools/reproducibilidad/verificar.sh [carpeta-de-salida]
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SALIDA="${1:-$RAIZ/build/reproducibilidad}"
cd "$RAIZ"

mkdir -p "$SALIDA"
rm -f "$SALIDA/apk-1.apk" "$SALIDA/apk-2.apk"

echo "[1/3] Primera compilación (sin caché)…"
./gradlew :app:assembleDebug --rerun-tasks --no-build-cache --console=plain
cp app/build/outputs/apk/debug/app-debug.apk "$SALIDA/apk-1.apk"

echo "[2/3] Segunda compilación (sin caché)…"
./gradlew :app:assembleDebug --rerun-tasks --no-build-cache --console=plain
cp app/build/outputs/apk/debug/app-debug.apk "$SALIDA/apk-2.apk"

echo "[3/3] Comparación…"
sha256sum "$SALIDA/apk-1.apk" "$SALIDA/apk-2.apk"

if cmp -s "$SALIDA/apk-1.apk" "$SALIDA/apk-2.apk"; then
    echo "OK: los dos APK son idénticos byte a byte."
else
    echo "ERROR: los APK difieren." >&2
    if command -v diffoscope >/dev/null 2>&1; then
        diffoscope "$SALIDA/apk-1.apk" "$SALIDA/apk-2.apk" || true
    else
        echo "Instala diffoscope para ver el detalle de las diferencias." >&2
    fi
    exit 1
fi
