#!/usr/bin/env bash
# Detiene el servidor y la base de datos.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
"$ROOT/scripts/detener-servidor.sh"
"$ROOT/scripts/detener-pg.sh"
