# EcoPulse 3D — Windows Desktop App

Standalone Windows `.exe` wrapper for **EcoPulse 3D** that bundles the real Java OOP backend (`SmartHome`, `SolarPanel`, `BatteryBank`, `GridConnection`, `HomeFileManager`, `WebBridgeServer`) together with a minimal `jlink` JRE and the production Three.js/React 3D UI — no terminal or browser tab required.

## Build Standalone `EcoPulse 3D.exe`

Requires **JDK 17+** (with `javac`, `jar`, `jlink`) and **Node.js 18+**.

```powershell
powershell -ExecutionPolicy Bypass -File desktop-app\build-desktop.ps1
```

Output executable:
```text
desktop-app\dist-app\EcoPulse 3D-win32-x64\EcoPulse 3D.exe
```

## Features
- Auto-starts bundled `javaw.exe` + `ecopulse-backend.jar` on `127.0.0.1:8080` (zero console popup).
- Saves persistent `home_data.txt` and `sdg7-energy-report.txt` under `%APPDATA%\EcoPulse 3D\data\` (accessible from **File → Open Saved Data Folder**).
- Flushes `POST /api/save` and cleanly stops the Java backend on exit.
