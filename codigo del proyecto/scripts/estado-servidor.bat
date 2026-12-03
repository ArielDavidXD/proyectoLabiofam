@echo off
rem Devuelve errorlevel 0 si el servidor responde en el puerto HTTP.
call "%~dp0entorno.bat" || exit /b 1

powershell -NoProfile -ExecutionPolicy Bypass -Command "$ok = 1; try { $r = Invoke-WebRequest -UseBasicParsing -TimeoutSec 3 'http://127.0.0.1:%HTTP_PORT%/api/setup/status'; if ($r.StatusCode -eq 200) { $ok = 0 } } catch { $ok = 1 }; exit $ok"
