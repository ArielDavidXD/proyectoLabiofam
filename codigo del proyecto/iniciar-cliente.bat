@echo off
title Cliente LABIOFAM
chcp 65001 >nul
echo ============================================
echo   LABIOFAM - Sistema de Bioproductos
echo   CLIENTE ESCRITORIO
echo ============================================
echo.
echo IMPORTANTE: El servidor debe estar corriendo
echo antes de iniciar el cliente.
echo.

call "%~dp0scripts\asegurar-clases.bat"
if errorlevel 1 goto :error

call "%~dp0scripts\entorno.bat"
if errorlevel 1 goto :error

cd /d "%~dp0"
if not defined LABIOFAM_API_URL set "LABIOFAM_API_URL=http://127.0.0.1:%HTTP_PORT%"

"%JAVA_EXE%" -cp "%CP%" cu.labiofam.client.app.ClientMain
goto :done

:error
echo.
echo [ERROR] No fue posible iniciar el cliente.

:done
echo.
pause
