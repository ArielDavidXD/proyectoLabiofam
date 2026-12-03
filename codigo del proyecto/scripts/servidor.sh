#!/usr/bin/env bash
# Arranca el servidor HTTP en primer plano (lo usa el lanzador).
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$ROOT/scripts/entorno.sh" || exit 1
cd "$ROOT" || exit 1

export LABIOFAM_DB_URL="${LABIOFAM_DB_URL:-jdbc:postgresql://127.0.0.1:$PG_PORT/labiofam}"
export LABIOFAM_PORT="${LABIOFAM_PORT:-$HTTP_PORT}"

echo "Servidor iniciado el $(date '+%Y-%m-%d %H:%M:%S')" > "$SERVER_LOG"
exec "$JAVA_EXE" -cp "$CP" cu.labiofam.server.app.ServerMain >> "$SERVER_LOG" 2>&1
