$ErrorActionPreference = 'Stop'

$javaHome = $env:JAVA_HOME
if (-not $javaHome) {
    $jdkDirectory = Join-Path $HOME '.jdks'
    if (Test-Path $jdkDirectory) {
        $javaHome = Get-ChildItem $jdkDirectory -Directory |
            Where-Object {
                $_.Name -match '(^|[-_])21([.-]|$)' -and
                    (Test-Path (Join-Path $_.FullName 'bin\java.exe'))
            } |
            Select-Object -First 1 -ExpandProperty FullName
    }
}

if (-not $javaHome) {
    throw 'JDK 21 is required. Set JAVA_HOME to a JDK 21 installation.'
}
$javaVersion = (& $env:ComSpec /c "`"$(Join-Path $javaHome 'bin\java.exe')`" -version 2>&1" | Select-Object -First 1 | Out-String)
if ($javaVersion -notmatch 'version "21') {
    throw "JDK 21 is required. Detected: $($javaVersion.Trim())"
}
$env:JAVA_HOME = $javaHome
$env:PATH = "$(Join-Path $javaHome 'bin');$env:PATH"

$modules = @(
    'pedidos-service_ei\pedidos-service',
    'pedidos-reportes-service_ei\pedidos-reportes-service',
    'api-gateway',
    'discovery-server_ei\discovery-server',
    'pedidos-web-client_ei\pedidos-web-client'
)

foreach ($module in $modules) {
    Push-Location (Join-Path $PSScriptRoot "..\$module")
    try {
        Write-Host "Running isolated Maven tests: $module"
        & $env:ComSpec /c 'call ".\mvnw.cmd" -B -ntp test 2>&1'
        if ($LASTEXITCODE -ne 0) {
            throw "Tests failed in $module (exit code $LASTEXITCODE)."
        }
    }
    finally {
        Pop-Location
    }
}

Push-Location (Join-Path $PSScriptRoot '..\inventario-service_ei\inventario-service')
try {
    Write-Host 'Running isolated Maven tests: inventario-service'
    & $env:ComSpec /c 'call "..\..\pedidos-service_ei\pedidos-service\mvnw.cmd" -B -ntp test 2>&1'
    if ($LASTEXITCODE -ne 0) {
        throw "Tests failed in inventario-service (exit code $LASTEXITCODE)."
    }
}
finally {
    Pop-Location
}
