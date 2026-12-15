$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem

$root = Split-Path -Parent $PSScriptRoot
$desktopDir = $PSScriptRoot
$jdkBin = 'C:\Program Files\Java\jdk-27\bin'
if (-not (Test-Path "$jdkBin\javac.exe")) {
    $javacCmd = Get-Command javac.exe -ErrorAction Stop
    $jdkBin = Split-Path -Parent $javacCmd.Source
}

Write-Host '[1/4] Building Java OOP backend JAR...' -ForegroundColor Cyan
$backendDir = Join-Path $desktopDir 'resources\backend'
$classesDir = Join-Path $desktopDir 'build-classes'
$jreDir = Join-Path $desktopDir 'resources\jre'
New-Item -ItemType Directory -Force -Path $backendDir, $classesDir | Out-Null

$sources = @(
    Get-ChildItem "$root\src\main\java\com\smarthome\exceptions\*.java",
                  "$root\src\main\java\com\smarthome\model\*.java",
                  "$root\src\main\java\com\smarthome\io\*.java",
                  "$root\src\main\java\com\smarthome\ui\WebBridgeServer.java" |
    ForEach-Object { $_.FullName }
)

& "$jdkBin\javac.exe" -encoding UTF-8 -d $classesDir $sources
if ($LASTEXITCODE -ne 0) { throw 'javac failed' }

& "$jdkBin\jar.exe" --create --file "$backendDir\ecopulse-backend.jar" --main-class com.smarthome.ui.WebBridgeServer -C $classesDir .
if ($LASTEXITCODE -ne 0) { throw 'jar failed' }
Remove-Item $classesDir -Recurse -Force

if (Test-Path "$root\home_data.txt") {
    Copy-Item "$root\home_data.txt" "$backendDir\default_home_data.txt" -Force
}

if (-not (Test-Path "$jreDir\bin\javaw.exe")) {
    Write-Host '[2/4] Building minimal bundled JRE via jlink...' -ForegroundColor Cyan
    if (Test-Path $jreDir) { Remove-Item $jreDir -Recurse -Force }
    & "$jdkBin\jlink.exe" --add-modules java.base,jdk.httpserver --strip-debug --no-man-pages --no-header-files --compress=zip-6 --output $jreDir
    if ($LASTEXITCODE -ne 0) { throw 'jlink failed' }
} else {
    Write-Host '[2/4] Minimal bundled JRE already present (reusing).' -ForegroundColor DarkGray
}

Write-Host '[3/4] Building EcoPulse 3D frontend bundle...' -ForegroundColor Cyan
Push-Location (Join-Path $root 'gui-3d')
try {
    & npm.cmd run build
    if ($LASTEXITCODE -ne 0) { throw 'Vite build failed' }
} finally {
    Pop-Location
}

$webDir = Join-Path $desktopDir 'web'
if (Test-Path $webDir) { Remove-Item $webDir -Recurse -Force }
Copy-Item (Join-Path $root 'gui-3d\dist') $webDir -Recurse -Force

Write-Host '[4/4] Packaging standalone Windows EcoPulse 3D.exe...' -ForegroundColor Cyan
Push-Location $desktopDir
try {
    if (-not (Test-Path 'node_modules')) {
        & npm.cmd install --no-audit --no-fund
        if ($LASTEXITCODE -ne 0) { throw 'npm install failed' }
    }
    $zip = Get-ChildItem "$env:LOCALAPPDATA\electron\Cache" -Recurse -Filter 'electron-v35.7.5-win32-x64.zip' -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $zip) {
        Write-Host 'Downloading Electron v35.7.5 runtime...' -ForegroundColor Cyan
        $zipPath = (node -e "const { downloadArtifact } = require('@electron/get'); downloadArtifact({ version: '35.7.5', artifactName: 'electron', platform: 'win32', arch: 'x64' }).then(p => console.log(p));") | Select-Object -Last 1
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path $zipPath)) { throw 'Failed to download Electron runtime' }
        $zip = Get-Item $zipPath
    }
} finally {
    Pop-Location
}

$outDir = Join-Path $desktopDir 'dist-app\EcoPulse 3D-win32-x64'
if (Test-Path $outDir) { Remove-Item $outDir -Recurse -Force }
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

[System.IO.Compression.ZipFile]::ExtractToDirectory($zip.FullName, $outDir)
Remove-Item (Join-Path $outDir 'resources\default_app.asar') -ErrorAction SilentlyContinue

$exe = Join-Path $outDir 'EcoPulse 3D.exe'
Rename-Item (Join-Path $outDir 'electron.exe') 'EcoPulse 3D.exe'

$appDir = Join-Path $outDir 'resources\app'
New-Item -ItemType Directory -Force -Path $appDir | Out-Null
Copy-Item (Join-Path $desktopDir 'main.js'), (Join-Path $desktopDir 'splash.html'), (Join-Path $desktopDir 'package.json') $appDir -Force
Copy-Item (Join-Path $desktopDir 'web') (Join-Path $appDir 'web') -Recurse -Force
Copy-Item (Join-Path $desktopDir 'assets') (Join-Path $appDir 'assets') -Recurse -Force
Copy-Item (Join-Path $desktopDir 'resources') (Join-Path $appDir 'resources') -Recurse -Force

Push-Location $desktopDir
try {
    node -e "const fs=require('fs'),ResEdit=require('resedit'),p='dist-app/EcoPulse 3D-win32-x64/EcoPulse 3D.exe',exe=ResEdit.NtExecutable.from(fs.readFileSync(p)),res=ResEdit.NtExecutableResource.from(exe),ic=ResEdit.Data.IconFile.from(fs.readFileSync('assets/icon.ico'));ResEdit.Resource.IconGroupEntry.replaceIconsForResource(res.entries,1,1033,ic.icons.map(i=>i.data));const vi=ResEdit.Resource.VersionInfo.fromEntries(res.entries)[0];if(vi){vi.setFileVersion(1,0,0,0,1033);vi.setProductVersion(1,0,0,0,1033);vi.setStringValues({lang:1033,codepage:1200},{ProductName:'EcoPulse 3D',FileDescription:'EcoPulse 3D - Smart Home Energy & Solar Manager',CompanyName:'Team EcoPulse',OriginalFilename:'EcoPulse 3D.exe',InternalName:'EcoPulse 3D'});vi.outputToResourceEntries(res.entries);}res.outputResource(exe);fs.writeFileSync(p,Buffer.from(exe.generate()));"
    if ($LASTEXITCODE -ne 0) { throw 'resedit icon/metadata stamping failed' }
} finally {
    Pop-Location
}

Write-Host 'Registering Windows ecopulse:// URL protocol handler...' -ForegroundColor Cyan
$protoRoot = 'HKCU:\Software\Classes\ecopulse'
New-Item -Path "$protoRoot\DefaultIcon" -Force | Out-Null
New-Item -Path "$protoRoot\shell\open\command" -Force | Out-Null
Set-ItemProperty -Path $protoRoot -Name '(Default)' -Value 'URL:EcoPulse 3D Protocol'
New-ItemProperty -Path $protoRoot -Name 'URL Protocol' -Value '' -PropertyType String -Force | Out-Null
Set-ItemProperty -Path "$protoRoot\DefaultIcon" -Name '(Default)' -Value "`"$exe`",0"
Set-ItemProperty -Path "$protoRoot\shell\open\command" -Name '(Default)' -Value "`"$exe`" `"%1`""

Write-Host 'Creating Desktop shortcut...' -ForegroundColor Cyan
try {
    $desktopPath = [Environment]::GetFolderPath('Desktop')
    $wsh = New-Object -ComObject WScript.Shell
    $lnk = $wsh.CreateShortcut((Join-Path $desktopPath 'EcoPulse 3D.lnk'))
    $lnk.TargetPath = $exe
    $lnk.WorkingDirectory = $outDir
    $lnk.IconLocation = "$exe,0"
    $lnk.Description = 'EcoPulse 3D - Smart Home Energy & Solar Manager'
    $lnk.Save()
} catch {
    Write-Warning "Could not create Desktop shortcut: $($_.Exception.Message)"
}

Write-Host 'Done! Packaged app:' $exe -ForegroundColor Green
