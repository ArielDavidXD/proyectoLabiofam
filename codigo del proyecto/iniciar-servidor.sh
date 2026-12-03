#!/usr/bin/env bash
# Inicia la base de datos y el servidor en primer plano.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
"$ROOT/scripts/asegurar-clases.sh" || exit 1
"$ROOT/scripts/preparar-base.sh" || exit 1
exec "$ROOT/scripts/servidor.sh"
