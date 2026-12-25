@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

echo ==================================================
echo  Tunevya - Automated Music API Feasibility Audit
echo ==================================================

where python >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Python is not installed or not on PATH.
    pause
    exit /b 1
)

if not exist ".venv\Scripts\python.exe" (
    echo [1/4] Creating isolated virtual environment...
    python -m venv .venv
    if errorlevel 1 (
        echo [ERROR] Failed to create virtual environment.
        pause
        exit /b 1
    )
)

echo [2/4] Installing dependencies...
".venv\Scripts\python.exe" -m pip install --upgrade pip >nul
".venv\Scripts\pip.exe" install -r requirements.txt
if errorlevel 1 (
    echo [ERROR] Dependency installation failed.
    pause
    exit /b 1
)

echo [3/4] Running complete multilingual music API audit...
".venv\Scripts\python.exe" main.py
if errorlevel 1 (
    echo [ERROR] Audit execution failed. Check reports\audit.log.
    pause
    exit /b 1
)

echo [4/4] Opening interactive dashboard...
if exist "reports\dashboard.html" (
    start "" "reports\dashboard.html"
) else (
    echo [WARN] reports\dashboard.html not found.
)

echo Done!
endlocal
