#!/usr/bin/env bash
# Espera hasta 60 segundos a que el servidor responda.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$ROOT/scripts/entorno.sh" || exit 1

echo "Esperando al servidor..."
for _ in $(seq 1 60); do
    if command -v curl >/dev/null 2>&1; then
        if curl -fsS --max-time 2 "http://127.0.0.1:$HTTP_PORT/api/setup/status" >/dev/null 2>&1; then
            echo "[OK] Servidor listo."
            exit 0
        fi
    else
        if (exec 3<>"/dev/tcp/127.0.0.1/$HTTP_PORT") 2>/dev/null; then
            echo "[OK] Servidor listo."
            exit 0
        fi
    fi
    sleep 1
done

echo "[ERROR] El servidor no respondio en el puerto $HTTP_PORT."
echo "        Revise el archivo $SERVER_LOG."
exit 1
