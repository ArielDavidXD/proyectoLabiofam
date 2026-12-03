@echo off
title Servidor LABIOFAM
chcp 65001 >nul
echo ============================================
echo   LABIOFAM - Sistema de Bioproductos
echo   SERVIDOR HTTP - Puerto 8080
echo ============================================
echo.

call "%~dp0scripts\asegurar-clases.bat"
if errorlevel 1 goto :error

call "%~dp0scripts\entorno.bat"
if errorlevel 1 goto :error

call "%~dp0scripts\preparar-base.bat"
if errorlevel 1 goto :error

cd /d "%~dp0"
if not defined LABIOFAM_DB_URL set "LABIOFAM_DB_URL=jdbc:postgresql://127.0.0.1:%PG_PORT%/labiofam"
if not defined LABIOFAM_PORT set "LABIOFAM_PORT=%HTTP_PORT%"

echo.
echo Iniciando servidor Java en http://localhost:%HTTP_PORT%
echo Presione Ctrl+C para detener.
echo.
"%JAVA_EXE%" -cp "%CP%" cu.labiofam.server.app.ServerMain
goto :done

:error
echo.
echo [ERROR] No fue posible iniciar el servidor.
if exist "%SERVER_LOG%" powershell -NoProfile -Command "Get-Content '%SERVER_LOG%' -Tail 20" 2>nul

:done
echo.
pause
