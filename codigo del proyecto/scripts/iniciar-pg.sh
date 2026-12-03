#!/usr/bin/env bash
# Inicia PostgreSQL con la base del proyecto si todavia no esta corriendo.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$ROOT/scripts/entorno.sh" || exit 1

if "$PG_CTL" status -D "$DATA_DIR" >/dev/null 2>&1; then
    echo "[OK] PostgreSQL ya esta corriendo en el puerto $PG_PORT."
    exit 0
fi

echo "Iniciando PostgreSQL en el puerto $PG_PORT..."
if ! "$PG_CTL" start -D "$DATA_DIR" -o "-p $PG_PORT" -l "$PG_LOG" -w; then
    echo "[ERROR] No fue posible iniciar PostgreSQL."
    echo "        Revise el archivo $PG_LOG."
    echo "        Si el puerto $PG_PORT esta ocupado, cierre el otro PostgreSQL."
    exit 1
fi
echo "[OK] PostgreSQL iniciado."
