# Ejecuta la colección de Postman con Newman (runner de Postman por consola) contra el Gateway y guarda el reporte JSON.
param([string]$Reporte = "$env:TEMP\newman-ei.json")
. "$PSScriptRoot\comun.ps1"
Titulo 'Postman Runner (Newman) - colección NRC4622 contra baseGateway http://localhost:18080'
$newman = if ($env:NEWMAN_EXE) { $env:NEWMAN_EXE } else { 'newman' }
& $newman run "$Proyecto\postman\NRC4622.postman_collection.json" -e "$Proyecto\postman\NRC4622.local.postman_environment.json" `
  --reporters 'cli,json' --reporter-json-export $Reporte --reporter-cli-no-assertions --reporter-cli-no-console --disable-unicode
