$ErrorActionPreference = 'Stop'
$previousJavaHome = $env:JAVA_HOME
Push-Location $PSScriptRoot
try {
    if (-not $env:JAVA_HOME) {
        $java = Get-Command java -ErrorAction Stop
        $settings = & $java.Source -XshowSettings:properties -version 2>&1
        $homeSetting = $settings | Select-String '^\s*java.home = ' | Select-Object -First 1
        if (-not $homeSetting) { throw 'Cannot find the JDK. Install JDK 22 or set JAVA_HOME.' }
        $env:JAVA_HOME = ($homeSetting.ToString() -replace '^\s*java.home = ', '').Trim()
    }
    if (-not (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin/javac.exe'))) {
        throw 'JAVA_HOME must point to a JDK installation, such as C:\Program Files\Java\jdk-22.'
    }
    & (Join-Path $PSScriptRoot 'mvnw.cmd') javafx:run
    if ($LASTEXITCODE -ne 0) { throw 'The frontend could not start. Check the Maven error above.' }
} finally {
    Pop-Location
    $env:JAVA_HOME = $previousJavaHome
}
