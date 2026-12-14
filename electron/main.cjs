const { app, BrowserWindow, dialog } = require('electron');
const { spawn } = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');

const isDev = !app.isPackaged;
let backendProcess;

function backendJarPath() {
  return isDev
    ? path.join(__dirname, '..', 'backend', 'target', 'coding-gateway-1.0.0.jar')
    : path.join(process.resourcesPath, 'backend', 'coding-gateway.jar');
}

function startBackend() {
  const jar = backendJarPath();
  if (!fs.existsSync(jar)) {
    if (isDev) {
      backendProcess = spawn('mvn', ['spring-boot:run'], {
        cwd: path.join(__dirname, '..', 'backend'),
        env: { ...process.env, GATEWAY_PORT: '8080' },
        windowsHide: true,
        stdio: 'ignore',
      });
      return backendProcess;
    }
    throw new Error(`找不到后端程序：${jar}`);
  }
  backendProcess = spawn('java', ['-jar', jar], {
    cwd: path.dirname(jar),
    env: { ...process.env, GATEWAY_PORT: '8080' },
    windowsHide: true,
    stdio: 'ignore',
  });
  backendProcess.on('error', (error) => console.error('后端启动失败', error));
  return backendProcess;
}

async function createWindow() {
  const win = new BrowserWindow({
    width: 1280,
    height: 820,
    minWidth: 1024,
    minHeight: 700,
    show: false,
    backgroundColor: '#f5f7fb',
    webPreferences: { contextIsolation: true, sandbox: true },
  });
  win.once('ready-to-show', () => win.show());
  if (isDev) await win.loadURL('http://localhost:5173');
  else await win.loadFile(path.join(__dirname, '..', 'frontend', 'dist', 'index.html'));
}

app.whenReady().then(async () => {
  try {
    startBackend();
    await createWindow();
  } catch (error) {
    dialog.showErrorBox('启动失败', error.message);
    app.quit();
  }
});

app.on('window-all-closed', () => { if (process.platform !== 'darwin') app.quit(); });
app.on('before-quit', () => { if (backendProcess && !backendProcess.killed) backendProcess.kill(); });
