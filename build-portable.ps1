param([string]$JdkPath = $env:JAVA_HOME)

$ErrorActionPreference = 'Stop'
$previousJavaHome = $env:JAVA_HOME
Push-Location $PSScriptRoot
try {
    if (-not $JdkPath) {
        $java = Get-Command java -ErrorAction Stop
        $settings = & $java.Source -XshowSettings:properties -version 2>&1
        $homeSetting = $settings | Select-String '^\s*java.home = ' | Select-Object -First 1
        if (-not $homeSetting) { throw 'Install JDK 22 or pass -JdkPath to its folder.' }
        $JdkPath = ($homeSetting.ToString() -replace '^\s*java.home = ', '').Trim()
    }
    $env:JAVA_HOME = $JdkPath
    $jpackage = Join-Path $JdkPath 'bin/jpackage.exe'
    if (-not (Test-Path -LiteralPath $jpackage)) { throw 'Use a Windows JDK 22 installation with jpackage.' }

    $buildRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot 'target/delete'))
    $portableRoot = [IO.Path]::GetFullPath((Join-Path $buildRoot 'portable'))
    if (Test-Path -LiteralPath $portableRoot) {
        $resolved = (Resolve-Path -LiteralPath $portableRoot).Path
        if ($resolved -ne $portableRoot -or -not $resolved.StartsWith($buildRoot + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
            throw 'Refusing to replace a folder outside target/delete.'
        }
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
    New-Item -ItemType Directory -Path $portableRoot -Force | Out-Null

    & (Join-Path $PSScriptRoot 'mvnw.cmd') '-DskipTests' package javafx:jlink
    if ($LASTEXITCODE -ne 0) { throw 'Maven could not build the application runtime.' }

    & $jpackage @(
        '--type', 'app-image',
        '--name', 'application',
        '--app-version', '1.0.0',
        '--vendor', 'Aniruddho Roy',
        '--description', 'PR Workspace portable desktop client',
        '--dest', $portableRoot,
        '--runtime-image', (Join-Path $buildRoot 'app'),
        '--module', 'com.aniruddho_roy.delete.delete/com.aniruddho_roy.delete.delete.Main'
    )
    if ($LASTEXITCODE -ne 0) { throw 'jpackage could not create application.exe.' }

    $appFolder = Join-Path $portableRoot 'application'
    $constants = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'src/main/java/com/aniruddho_roy/delete/delete/additional/Constants.java') -Raw
    $apiUrl = [regex]::Match($constants, 'API_SERVER_URL\s*=\s*"([^"]+)"').Groups[1].Value
    $instructions = @"
PR Workspace - portable Windows x64 application

1. Extract the entire ZIP to a folder.
2. Open application.exe.
3. Make sure the backend is running, then sign in or create an account.

Backend: $apiUrl
Java is included. No Java installation or installer is needed.
Keep application.exe, app, and runtime together when moving or sharing the app.
"@
    [IO.File]::WriteAllText((Join-Path $appFolder 'README.txt'), $instructions, [Text.UTF8Encoding]::new($false))
    $zip = Join-Path $buildRoot 'PR-Workspace-Windows-x64.zip'
    Compress-Archive -LiteralPath $appFolder -DestinationPath $zip -Force
    $framework = Join-Path $env:WINDIR 'Microsoft.NET/Framework64/v4.0.30319'
    $compiler = Join-Path $framework 'csc.exe'
    if (-not (Test-Path -LiteralPath $compiler)) { throw 'The Windows .NET Framework C# compiler is required to build the single executable.' }
    $singleExe = Join-Path $buildRoot 'application.exe'
    & $compiler @(
        '/nologo', '/target:winexe', '/platform:x64', '/optimize+',
        "/out:$singleExe", "/resource:$zip,workspace.zip",
        "/reference:$(Join-Path $framework 'System.IO.Compression.dll')",
        "/reference:$(Join-Path $framework 'System.IO.Compression.FileSystem.dll')",
        "/reference:$(Join-Path $framework 'System.Windows.Forms.dll')",
        (Join-Path $PSScriptRoot 'packaging/SingleFileLauncher.cs')
    )
    if ($LASTEXITCODE -ne 0) { throw 'Could not build the single-file launcher.' }
    Write-Output "Single distributable executable: $singleExe"
} finally {
    Pop-Location
    $env:JAVA_HOME = $previousJavaHome
}
