#!/usr/bin/env bash
# Detiene PostgreSQL si esta corriendo.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$ROOT/scripts/entorno.sh" || exit 1

if ! "$PG_CTL" status -D "$DATA_DIR" >/dev/null 2>&1; then
    echo "[OK] PostgreSQL no estaba en ejecucion."
    exit 0
fi

echo "Deteniendo PostgreSQL..."
if ! "$PG_CTL" stop -D "$DATA_DIR" -m fast -w >/dev/null 2>&1; then
    echo "[AVISO] No se pudo detener PostgreSQL de forma ordenada."
    exit 1
fi
echo "[OK] PostgreSQL detenido."
