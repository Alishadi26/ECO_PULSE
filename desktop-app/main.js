'use strict';

const { app, BrowserWindow, Menu, dialog, shell } = require('electron');
const { spawn, execFileSync } = require('child_process');
const http = require('http');
const fs = require('fs');
const path = require('path');

const JAVA_PORT = 8080;
const JAVA_BASE_URL = `http://127.0.0.1:${JAVA_PORT}`;

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.wasm': 'application/wasm',
  '.glb': 'model/gltf-binary',
  '.gltf': 'model/gltf+json',
  '.txt': 'text/plain; charset=utf-8',
};

let mainWindow = null;
let staticServer = null;
let staticUrl = null;
let javaProcess = null;
let ownsJavaProcess = false;
let isQuitting = false;
let javaLogs = [];

function getAppRoot() {
  return __dirname;
}

function getDataDir() {
  const dir = path.join(app.getPath('userData'), 'data');
  fs.mkdirSync(dir, { recursive: true });
  return dir;
}

function resolveJavaExecutable() {
  const root = getAppRoot();
  const candidates = [
    path.join(root, 'resources', 'jre', 'bin', 'javaw.exe'),
    path.join(root, 'resources', 'jre', 'bin', 'java.exe'),
    'javaw',
    'java',
  ];
  for (const candidate of candidates) {
    if (candidate === 'javaw' || candidate === 'java') {
      return candidate;
    }
    if (fs.existsSync(candidate)) {
      return candidate;
    }
  }
  return 'java';
}

function resolveBackendJar() {
  return path.join(getAppRoot(), 'resources', 'backend', 'ecopulse-backend.jar');
}

function seedDefaultHomeData(dataDir) {
  const targetSave = path.join(dataDir, 'home_data.txt');
  if (fs.existsSync(targetSave)) {
    return;
  }
  const bundledDefault = path.join(
    getAppRoot(),
    'resources',
    'backend',
    'default_home_data.txt',
  );
  if (fs.existsSync(bundledDefault)) {
    try {
      fs.copyFileSync(bundledDefault, targetSave);
    } catch {
      // WebBridgeServer will generate a fresh default home if copy fails
    }
  }
}

function probeJavaBackend(timeoutMs = 1200) {
  return new Promise((resolve) => {
    const req = http.get(`${JAVA_BASE_URL}/api/state`, { timeout: timeoutMs }, (res) => {
      let body = '';
      res.on('data', (chunk) => {
        body += chunk;
      });
      res.on('end', () => {
        resolve(res.statusCode === 200 && body.includes('"backendMode"'));
      });
    });
    req.on('error', () => resolve(false));
    req.on('timeout', () => {
      req.destroy();
      resolve(false);
    });
  });
}

function wait(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

async function startJavaBackend() {
  const alreadyLive = await probeJavaBackend(800);
  if (alreadyLive) {
    ownsJavaProcess = false;
    return true;
  }

  const jarPath = resolveBackendJar();
  if (!fs.existsSync(jarPath)) {
    throw new Error(`Bundled Java backend JAR not found at:\n${jarPath}`);
  }

  const dataDir = getDataDir();
  seedDefaultHomeData(dataDir);

  const javaExe = resolveJavaExecutable();
  javaLogs = [];

  javaProcess = spawn(javaExe, ['-jar', jarPath, String(JAVA_PORT)], {
    cwd: dataDir,
    windowsHide: true,
    stdio: ['ignore', 'pipe', 'pipe'],
  });
  ownsJavaProcess = true;

  javaProcess.stdout.on('data', (chunk) => {
    javaLogs.push(chunk.toString('utf8'));
    if (javaLogs.length > 50) javaLogs.shift();
  });
  javaProcess.stderr.on('data', (chunk) => {
    javaLogs.push(chunk.toString('utf8'));
    if (javaLogs.length > 50) javaLogs.shift();
  });
  javaProcess.on('exit', () => {
    javaProcess = null;
    ownsJavaProcess = false;
  });

  const deadline = Date.now() + 15000;
  while (Date.now() < deadline) {
    if (!javaProcess) {
      break;
    }
    if (await probeJavaBackend(1000)) {
      return true;
    }
    await wait(250);
  }
  return false;
}

function flushJavaSave(timeoutMs = 350) {
  return new Promise((resolve) => {
    const req = http.request(
      `${JAVA_BASE_URL}/api/save`,
      { method: 'POST', headers: { 'Content-Type': 'application/json' }, timeout: timeoutMs },
      (res) => {
        res.resume();
        res.on('end', () => resolve());
      },
    );
    req.on('error', () => resolve());
    req.on('timeout', () => {
      req.destroy();
      resolve();
    });
    req.end('{}');
  });
}

function stopJavaBackend() {
  if (!ownsJavaProcess || !javaProcess || !javaProcess.pid) {
    return;
  }
  const pid = javaProcess.pid;
  try {
    javaProcess.kill('SIGTERM');
  } catch {
    // ignore
  }
  if (process.platform === 'win32') {
    try {
      execFileSync('taskkill', ['/PID', String(pid), '/T', '/F'], {
        stdio: 'ignore',
        windowsHide: true,
      });
    } catch {
      // process may already have exited cleanly
    }
  }
  javaProcess = null;
  ownsJavaProcess = false;
}

function startStaticWebServer() {
  return new Promise((resolve, reject) => {
    const webRoot = path.join(getAppRoot(), 'web');
    if (!fs.existsSync(path.join(webRoot, 'index.html'))) {
      reject(new Error(`Frontend bundle not found at: ${webRoot}`));
      return;
    }

    staticServer = http.createServer((req, res) => {
      const reqUrl = new URL(req.url || '/', 'http://127.0.0.1');
      let relPath = decodeURIComponent(reqUrl.pathname);
      if (relPath === '/') {
        relPath = '/index.html';
      }

      const safePath = path.normalize(path.join(webRoot, relPath));
      if (!safePath.startsWith(webRoot)) {
        res.writeHead(403);
        res.end('Forbidden');
        return;
      }

      let filePath = safePath;
      if (!fs.existsSync(filePath) || fs.statSync(filePath).isDirectory()) {
        filePath = path.join(webRoot, 'index.html');
      }

      const ext = path.extname(filePath).toLowerCase();
      const contentType = MIME_TYPES[ext] || 'application/octet-stream';

      fs.readFile(filePath, (err, data) => {
        if (err) {
          res.writeHead(500);
          res.end('Failed to load asset');
          return;
        }
        res.writeHead(200, {
          'Content-Type': contentType,
          'Cache-Control': ext === '.html' ? 'no-cache' : 'public, max-age=31536000',
        });
        res.end(data);
      });
    });

    staticServer.on('error', reject);
    staticServer.listen(0, '127.0.0.1', () => {
      const addr = staticServer.address();
      staticUrl = `http://127.0.0.1:${addr.port}`;
      resolve(staticUrl);
    });
  });
}

function buildAppMenu() {
  const dataDir = getDataDir();
  const reportFile = path.join(dataDir, 'sdg7-energy-report.txt');

  const template = [
    {
      label: 'File',
      submenu: [
        {
          label: 'Open Saved Data Folder',
          click: () => {
            shell.openPath(dataDir);
          },
        },
        {
          label: 'Open SDG 7 Report (sdg7-energy-report.txt)',
          click: () => {
            if (fs.existsSync(reportFile)) {
              shell.openPath(reportFile);
            } else {
              dialog.showMessageBox(mainWindow, {
                type: 'info',
                title: 'SDG 7 Report Not Exported Yet',
                message: 'Export the SDG 7 report from inside EcoPulse 3D first.',
                detail: `Reports are saved automatically to:\n${reportFile}`,
              });
            }
          },
        },
        { type: 'separator' },
        {
          label: 'Restart Java Engine',
          click: async () => {
            stopJavaBackend();
            await wait(300);
            const ok = await startJavaBackend();
            if (mainWindow && staticUrl) {
              mainWindow.loadURL(staticUrl);
            }
            if (!ok && mainWindow) {
              dialog.showMessageBox(mainWindow, {
                type: 'warning',
                title: 'Java Engine Status',
                message: 'Java backend did not respond on port 8080; running in Standalone Mode.',
              });
            }
          },
        },
        { type: 'separator' },
        { role: 'quit', label: 'Exit' },
      ],
    },
    {
      label: 'View',
      submenu: [
        { role: 'reload' },
        { role: 'forceReload' },
        { type: 'separator' },
        { role: 'resetZoom' },
        { role: 'zoomIn' },
        { role: 'zoomOut' },
        { type: 'separator' },
        { role: 'togglefullscreen' },
        { role: 'toggleDevTools' },
      ],
    },
    {
      label: 'Help',
      submenu: [
        {
          label: 'About EcoPulse 3D',
          click: () => {
            dialog.showMessageBox(mainWindow, {
              type: 'info',
              title: 'About EcoPulse 3D',
              message: 'EcoPulse 3D — Smart Home Energy & Solar Manager',
              detail:
                'Version 1.0.0\n' +
                'Standalone Windows Desktop Edition\n\n' +
                `Java OOP Engine: ${JAVA_BASE_URL} (${ownsJavaProcess ? 'Bundled Active' : 'External / Standby'})\n` +
                `Data Folder: ${dataDir}\n\n` +
                'Team EcoPulse · Ali, Adham, Youssef & Ahmed\n' +
                'UN SDG 7 — Affordable and Clean Energy',
            });
          },
        },
      ],
    },
  ];

  Menu.setApplicationMenu(Menu.buildFromTemplate(template));
}

async function createWindow() {
  const iconPath = path.join(getAppRoot(), 'assets', 'icon.ico');

  mainWindow = new BrowserWindow({
    width: 1440,
    height: 900,
    minWidth: 1024,
    minHeight: 680,
    title: 'EcoPulse 3D — Smart Home Energy & Solar Manager',
    backgroundColor: '#0c1412',
    icon: fs.existsSync(iconPath) ? iconPath : undefined,
    show: false,
    webPreferences: {
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
    },
  });

  mainWindow.webContents.setWindowOpenHandler(({ url }) => {
    shell.openExternal(url);
    return { action: 'deny' };
  });

  mainWindow.webContents.on('render-process-gone', (_event, details) => {
    if (!isQuitting && details.reason !== 'clean-exit' && mainWindow && staticUrl) {
      mainWindow.loadURL(staticUrl);
    }
  });

  mainWindow.once('ready-to-show', () => {
    mainWindow.show();
  });

  mainWindow.on('closed', () => {
    mainWindow = null;
  });

  // Show instant splash while the bundled Java OOP engine boots (~400ms)
  await mainWindow.loadFile(path.join(getAppRoot(), 'splash.html'));

  try {
    const [uiUrl, javaReady] = await Promise.all([
      startStaticWebServer(),
      startJavaBackend(),
    ]);
    buildAppMenu();

    if (!javaReady) {
      console.warn('Java backend did not respond in time; UI will use Standalone fallback.', javaLogs.join(''));
    }

    if (mainWindow) {
      await mainWindow.loadURL(uiUrl);
    }
  } catch (err) {
    dialog.showErrorBox(
      'EcoPulse 3D Startup Error',
      `${err.message}\n\n${javaLogs.join('')}`.trim(),
    );
    app.quit();
  }
}

function focusMainWindow() {
  if (!mainWindow) return;
  if (mainWindow.isMinimized()) {
    mainWindow.restore();
  }
  mainWindow.show();
  // Brief always-on-top pulse guarantees Windows brings the app above Chrome when launched via ecopulse://
  mainWindow.setAlwaysOnTop(true);
  mainWindow.focus();
  mainWindow.setAlwaysOnTop(false);
}

const gotSingleInstanceLock = app.requestSingleInstanceLock();
if (!gotSingleInstanceLock) {
  app.quit();
} else {
  if (app.isPackaged) {
    app.setAsDefaultProtocolClient('ecopulse');
  }

  app.on('second-instance', () => {
    focusMainWindow();
  });

  app.whenReady().then(() => {
    buildAppMenu();
    createWindow();
  });

  app.on('before-quit', (event) => {
    if (isQuitting) return;
    isQuitting = true;
    if (ownsJavaProcess && javaProcess) {
      event.preventDefault();
      flushJavaSave(350).finally(() => {
        stopJavaBackend();
        if (staticServer) {
          try {
            staticServer.close();
          } catch {
            // ignore
          }
          staticServer = null;
        }
        app.exit(0);
      });
      return;
    }
    stopJavaBackend();
    if (staticServer) {
      try {
        staticServer.close();
      } catch {
        // ignore
      }
      staticServer = null;
    }
  });

  app.on('window-all-closed', () => {
    app.quit();
  });
}
