#!/usr/bin/env bash
# Inicia solo el cliente. El servidor debe estar corriendo.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
"$ROOT/scripts/asegurar-clases.sh" || exit 1
source "$ROOT/scripts/entorno.sh" || exit 1
export LABIOFAM_API_URL="${LABIOFAM_API_URL:-http://127.0.0.1:$HTTP_PORT}"
exec "$JAVA_EXE" -cp "$CP" cu.labiofam.client.app.ClientMain
