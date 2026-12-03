#!/usr/bin/env bash
# Detiene el servidor Java de este proyecto.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$ROOT/scripts/entorno.sh" || exit 1

detener_pid() {
    local pid="$1"
    kill "$pid" 2>/dev/null || return 1
    for _ in $(seq 1 20); do
        kill -0 "$pid" 2>/dev/null || return 0
        sleep 0.2
    done
    kill -9 "$pid" 2>/dev/null || true
    return 0
}

if [ -f "$SERVER_PID_FILE" ]; then
    PID="$(cat "$SERVER_PID_FILE" 2>/dev/null)"
    if [ -n "$PID" ] && kill -0 "$PID" 2>/dev/null; then
        detener_pid "$PID"
        echo "[OK] Servidor detenido."
    else
        echo "[OK] El servidor no estaba en ejecucion."
    fi
    rm -f "$SERVER_PID_FILE"
    exit 0
fi

PIDS=""
if command -v lsof >/dev/null 2>&1; then
    PIDS="$(lsof -ti tcp:"$HTTP_PORT" 2>/dev/null)"
elif command -v fuser >/dev/null 2>&1; then
    PIDS="$(fuser -n tcp "$HTTP_PORT" 2>/dev/null | tr ' ' '\n' | sed 's#/.*##')"
elif command -v ss >/dev/null 2>&1; then
    PIDS="$(ss -ltnp "sport = :$HTTP_PORT" 2>/dev/null | sed -n 's/.*pid=\([0-9]*\).*/\1/p')"
fi

DETENIDO=0
for PID in $PIDS; do
    if tr '\0' ' ' < "/proc/$PID/cmdline" 2>/dev/null | grep -q 'cu.labiofam.server.app.ServerMain'; then
        detener_pid "$PID"
        DETENIDO=1
    fi
done

if [ "$DETENIDO" = "1" ]; then
    echo "[OK] Servidor detenido."
else
    echo "[OK] El servidor no estaba en ejecucion."
fi
