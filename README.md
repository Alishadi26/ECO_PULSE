# ECO_PULSE

🏆 Best Project Award, Object-Oriented Programming course, AASTMT (December 2026)

Smart Home Energy & Solar Manager aligned with **UN SDG 7 (Affordable and Clean Energy)**, featuring a Java OOP simulation core, text persistence (`home_data.txt`), UN SDG 7 reporting (`sdg7-energy-report.txt`), JUnit 5 unit tests, a console CLI, and the **EcoPulse 3D GUI** (`gui-3d/`).

## Prerequisites

- **JDK 17+** (`java` and `javac` on `PATH`)
- **Apache Maven 3.9+** (`mvn`)
- **Node.js 18+ & npm** (for the EcoPulse 3D GUI)

## 1. Console Mode (`Launcher` / `MainApp`)

Compile the project and launch the interactive console menu:

```bash
mvn compile
java -cp target/classes com.smarthome.Launcher
```

## 2. JUnit 5 Unit Tests

Run all 16 unit tests:

```bash
mvn clean test
```

## 3. EcoPulse 3D GUI (`run-3d.bat`)

### One-Click Launch (Windows)

Double-click **`run-3d.bat`** (or run `.\run-3d.bat` from the repository root). It automatically:
1. Compiles the Java backend (`mvn compile`, or `javac` fallback)
2. Starts `com.smarthome.ui.WebBridgeServer` on `http://127.0.0.1:8080`
3. Runs `npm install` inside `gui-3d/` if `gui-3d\node_modules` does not exist yet
4. Launches the Vite 3D GUI at `http://localhost:5173`

### Manual Launch

```bash
# Terminal 1 — Start Java HTTP bridge (from repository root)
mvn compile
java -cp target/classes com.smarthome.ui.WebBridgeServer

# Terminal 2 — Start EcoPulse 3D frontend
cd gui-3d
npm install
npm run dev
```
