@echo off
chcp 65001 >nul
title Base de datos LABIOFAM
echo ============================================
echo   LABIOFAM - Sistema de Bioproductos
echo   POSTGRESQL - Puerto por defecto 5433
echo ============================================
echo.

call "%~dp0scripts\preparar-base.bat"
if errorlevel 1 goto :error

goto :done

:error
echo.
echo [ERROR] No fue posible iniciar la base de datos.

:done
echo.
pause
