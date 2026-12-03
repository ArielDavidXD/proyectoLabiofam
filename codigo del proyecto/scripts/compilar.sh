#!/usr/bin/env bash
# Compila shared, server y client en build/classes.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LABIOFAM_MODO=build
source "$ROOT/scripts/entorno.sh" || exit 1

if [ ! -x "$JAVAC_EXE" ]; then
    echo "[ERROR] No se encontro javac. Se necesita un JDK 21 o superior."
    exit 1
fi

cd "$ROOT" || exit 1
rm -rf build/classes
mkdir -p build/classes

mapfile -t FILES < <(find shared/src/main/java server/src/main/java client/src/main/java -name '*.java')
if [ ${#FILES[@]} -eq 0 ]; then
    echo "[ERROR] No se encontraron archivos .java."
    exit 1
fi

if ! "$JAVAC_EXE" -encoding UTF-8 -cp "$CP" -d build/classes "${FILES[@]}"; then
    echo "[ERROR] La compilacion fallo."
    exit 1
fi

JAR_TOOL="$(dirname "$JAVAC_EXE")/jar"
if [ -x "$JAR_TOOL" ]; then
    if ! "$JAR_TOOL" --create --file "$ROOT/lib/labiofam.jar" -C "$ROOT/build/classes" .; then
        echo "[AVISO] No fue posible actualizar lib/labiofam.jar."
    fi
else
    echo "[AVISO] No se encontro jar; lib/labiofam.jar no se actualizo."
fi
echo "[OK] Compilacion completada sin errores."
