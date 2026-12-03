@echo off
setlocal EnableExtensions
chcp 65001 >nul
title LABIOFAM - Sistema de Bioproductos
cd /d "%~dp0"

call "%~dp0scripts\asegurar-clases.bat"
if errorlevel 1 goto :fin_error

call "%~dp0scripts\entorno.bat"
if errorlevel 1 goto :fin_error

echo ============================================
echo   LABIOFAM - Sistema de Bioproductos
echo   Instituto de Investigaciones
echo ============================================
echo.

call "%~dp0scripts\preparar-base.bat"
if errorlevel 1 goto :fin_error

call "%~dp0scripts\estado-servidor.bat"
if errorlevel 1 (
  echo Iniciando servidor...
  start "LABIOFAM Servidor" /min cmd /c "%~dp0scripts\servidor.bat"
  call "%~dp0scripts\esperar-servidor.bat"
  if errorlevel 1 goto :fin_error
) else (
  echo [OK] El servidor ya estaba en ejecucion.
)

if not defined LABIOFAM_API_URL set "LABIOFAM_API_URL=http://127.0.0.1:%HTTP_PORT%"

echo.
echo Abriendo el cliente. Cierre la ventana del cliente
echo para detener el sistema.
echo.
"%JAVA_EXE%" -cp "%CP%" cu.labiofam.client.app.ClientMain

echo.
echo Deteniendo el sistema...
call "%~dp0scripts\detener-servidor.bat"
call "%~dp0scripts\detener-pg.bat"

echo.
echo ============================================
echo   Sistema detenido.
echo ============================================
echo.
pause
exit /b 0

:fin_error
echo.
echo ============================================
echo   No fue posible iniciar el sistema.
echo   Revise los mensajes anteriores y la carpeta
echo   "logs".
echo ============================================
if exist "%SERVER_LOG%" (
  echo.
  echo --- Ultimas lineas del servidor ---
  powershell -NoProfile -Command "Get-Content '%SERVER_LOG%' -Tail 20" 2>nul
)
if exist "%PG_LOG%" (
  echo.
  echo --- Ultimas lineas de PostgreSQL ---
  powershell -NoProfile -Command "Get-Content '%PG_LOG%' -Tail 10" 2>nul
)
echo.
pause
exit /b 1
