@echo off
rem Arranca el servidor HTTP de LABIOFAM con el Java detectado.
rem Se usa desde el lanzador del paquete portable (ventana minimizada).
title Servidor LABIOFAM
chcp 65001 >nul
call "%~dp0entorno.bat" || exit /b 1
cd /d "%ROOT%"

rem Mantiene sincronizados el puerto de PostgreSQL y el del servidor.
if not defined LABIOFAM_DB_URL set "LABIOFAM_DB_URL=jdbc:postgresql://127.0.0.1:%PG_PORT%/labiofam"
if not defined LABIOFAM_PORT set "LABIOFAM_PORT=%HTTP_PORT%"

echo Servidor iniciado el %DATE% a las %TIME% > "%SERVER_LOG%"
"%JAVA_EXE%" -cp "%CP%" cu.labiofam.server.app.ServerMain >> "%SERVER_LOG%" 2>&1
