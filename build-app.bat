@echo off
setlocal
echo [EcoPulse 3D] Building standalone Windows desktop app (EcoPulse 3D.exe)...
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0desktop-app\build-desktop.ps1"
if errorlevel 1 (
    echo.
    echo [ERROR] Build failed. Ensure JDK 17+ and Node.js 18+ are installed.
    pause
    exit /b 1
)
echo.
echo [EcoPulse 3D] Ready! You can now launch "EcoPulse 3D" from your Desktop shortcut.
pause
endlocal
