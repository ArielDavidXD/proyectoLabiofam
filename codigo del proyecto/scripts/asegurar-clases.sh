#!/usr/bin/env bash
# Compila las clases si todavia no existen.
# No carga entorno.sh: el script que lo llama lo hace despues, para
# descargar un JRE solo cuando de verdad hace falta.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

if [ -f "$ROOT/build/classes/cu/labiofam/server/app/ServerMain.class" ]; then
    exit 0
fi
if [ -f "$ROOT/lib/labiofam.jar" ]; then
    exit 0
fi
if [ ! -f "$ROOT/scripts/compilar.sh" ]; then
    echo "[ERROR] Faltan las clases compiladas del programa."
    exit 1
fi
echo "Compilando el proyecto por primera vez..."
"$ROOT/scripts/compilar.sh"
exit $?
