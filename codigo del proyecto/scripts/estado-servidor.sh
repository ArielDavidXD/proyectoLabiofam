#!/usr/bin/env bash
# Devuelve 0 si el servidor responde en el puerto HTTP.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$ROOT/scripts/entorno.sh" || exit 1

if command -v curl >/dev/null 2>&1; then
    curl -fsS --max-time 3 "http://127.0.0.1:$HTTP_PORT/api/setup/status" >/dev/null 2>&1
else
    (exec 3<>"/dev/tcp/127.0.0.1/$HTTP_PORT") 2>/dev/null
fi
