@echo off
rem Detiene el servidor Java que se inicio desde este proyecto.
rem Primero usa logs\servidor.pid (lo escribe ServerMain). Si no existe,
rem busca el proceso que escucha en el puerto HTTP.
call "%~dp0entorno.bat" || exit /b 1

if not exist "%SERVER_PID_FILE%" goto :por_puerto
set /p PID=<"%SERVER_PID_FILE%"
if not defined PID goto :por_puerto

powershell -NoProfile -ExecutionPolicy Bypass -Command "$p=%PID%; $x=Get-CimInstance Win32_Process -Filter ('ProcessId=' + $p) -ErrorAction SilentlyContinue; if ($x -and $x.CommandLine -like '*cu.labiofam.server.app.ServerMain*') { Stop-Process -Id $p -Force -ErrorAction SilentlyContinue; Write-Output '[OK] Servidor detenido.' } else { Write-Output '[OK] El servidor no estaba en ejecucion.' }"
del /q "%SERVER_PID_FILE%" >nul 2>&1
exit /b 0

:por_puerto
powershell -NoProfile -ExecutionPolicy Bypass -Command "$c = Get-NetTCPConnection -LocalPort %HTTP_PORT% -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1; if ($c) { $p = Get-Process -Id $c.OwningProcess -ErrorAction SilentlyContinue; if ($p -and $p.ProcessName -eq 'java') { Stop-Process -Id $p.Id -Force; Write-Output '[OK] Servidor detenido.' } else { Write-Output '[AVISO] El puerto %HTTP_PORT% esta ocupado por otro programa.' } } else { Write-Output '[OK] El servidor no estaba en ejecucion.' }"
exit /b 0
