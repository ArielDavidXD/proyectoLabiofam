@echo off
rem Espera hasta 60 segundos a que el servidor responda.
call "%~dp0entorno.bat" || exit /b 1

echo Esperando al servidor...
set /a INTENTOS=0

:espera
set /a INTENTOS+=1
call "%~dp0estado-servidor.bat"
if not errorlevel 1 (
  echo [OK] Servidor listo.
  exit /b 0
)
if %INTENTOS% GEQ 60 (
  echo [ERROR] El servidor no respondio en el puerto %HTTP_PORT%.
  echo         Revise el archivo "%SERVER_LOG%".
  exit /b 1
)
ping -n 2 127.0.0.1 >nul
goto :espera
