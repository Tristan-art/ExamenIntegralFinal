# Ejecuta mvn test en los seis proyectos y muestra el resultado de cada uno.
. "$PSScriptRoot\comun.ps1"
Titulo 'mvn test en los seis proyectos'
$raiz = if ($env:EI_PRUEBAS) { $env:EI_PRUEBAS } else { $Proyecto }
foreach ($m in 'discovery-server_ei\discovery-server', 'api-gateway', 'inventario-service_ei\inventario-service', 'pedidos-service_ei\pedidos-service', 'pedidos-reportes-service_ei\pedidos-reportes-service', 'pedidos-web-client_ei\pedidos-web-client') {
  Paso "$m"
  Set-Location "$raiz\$m"
  $salida = mvn -B -ntp clean test 2>&1
  $salida | Select-String -Pattern '^\[(INFO|ERROR|WARNING)\] Tests run: \d+, Failures: \d+, Errors: \d+, Skipped: \d+$', 'BUILD (SUCCESS|FAILURE)', 'Total time' |
    ForEach-Object { $l = $_.Line -replace '^\[\w+\]\s*', ''; Write-Host "   $l" -ForegroundColor $(if ($l -cmatch 'FAILURE|Errors: [1-9]|Failures: [1-9]') { 'Red' } else { 'Green' }) }
}
