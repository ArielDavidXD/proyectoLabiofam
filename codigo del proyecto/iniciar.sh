#!/usr/bin/env bash
# Lanzador de LABIOFAM para Linux.
# Enciende PostgreSQL, el servidor y el cliente; al cerrar el cliente
# detiene el servidor y la base de datos.
set -u
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT" || exit 1

"$ROOT/scripts/asegurar-clases.sh" || exit 1

source "$ROOT/scripts/entorno.sh" || { echo "[ERROR] No fue posible preparar el entorno."; exit 1; }

echo "============================================"
echo "  LABIOFAM - Sistema de Bioproductos"
echo "  Instituto de Investigaciones"
echo "============================================"
echo

"$ROOT/scripts/preparar-base.sh" || exit 1
"$ROOT/scripts/iniciar-pg.sh" || exit 1

if ! "$ROOT/scripts/estado-servidor.sh"; then
    echo "Iniciando servidor..."
    "$ROOT/scripts/servidor.sh" &
    SERVER_PID=$!
    if ! "$ROOT/scripts/esperar-servidor.sh"; then
        echo "[ERROR] No fue posible iniciar el servidor."
        tail -n 20 "$SERVER_LOG" 2>/dev/null
        kill "$SERVER_PID" 2>/dev/null
        exit 1
    fi
else
    echo "[OK] El servidor ya estaba en ejecucion."
fi

export LABIOFAM_API_URL="${LABIOFAM_API_URL:-http://127.0.0.1:$HTTP_PORT}"

echo
echo "Abriendo el cliente. Cierre la ventana del cliente"
echo "para detener el sistema."
echo
"$JAVA_EXE" -cp "$CP" cu.labiofam.client.app.ClientMain

echo
echo "Deteniendo el sistema..."
"$ROOT/scripts/detener-servidor.sh"
"$ROOT/scripts/detener-pg.sh"
echo
echo "============================================"
echo "  Sistema detenido."
echo "============================================"
