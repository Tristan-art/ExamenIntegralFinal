# Lista las pruebas nuevas de la EI con su resultado, leyendo los reportes de surefire generados por mvn test.
. "$PSScriptRoot\comun.ps1"
Titulo 'Pruebas Java nuevas de la EI (reportes de surefire)'
$raiz = if ($env:EI_PRUEBAS) { $env:EI_PRUEBAS } else { $Proyecto }
foreach ($r in "$raiz\pedidos-service_ei\pedidos-service\target\surefire-reports\TEST-com.isil.pe.service.PedidoTransaccionServiceIntegrationTest.xml",
               "$raiz\pedidos-service_ei\pedidos-service\target\surefire-reports\TEST-com.isil.pe.migration.BaseLaboratorioS15MigrationTest.xml",
               "$raiz\pedidos-reportes-service_ei\pedidos-reportes-service\target\surefire-reports\TEST-com.isil.edu.pe.pedidos.reportes.controller.PedidoRevisionReporteControllerTest.xml",
               "$raiz\pedidos-reportes-service_ei\pedidos-reportes-service\target\surefire-reports\TEST-com.isil.edu.pe.pedidos.reportes.client.PedidoInternoRestClientNoDisponibleTest.xml") {
  [xml]$x = Get-Content $r -Encoding UTF8
  $s = $x.testsuite
  Paso "$($s.name -replace '^.*\.', '')  (tests=$($s.tests), failures=$($s.failures), errors=$($s.errors))"
  foreach ($t in $s.testcase) {
    $ok = -not ($t.failure -or $t.error)
    $marca = if ($ok) { 'OK ' } else { 'FALLA' }
    Write-Host ("   [{0}] {1,-70} {2,6}s" -f $marca, $t.name, $t.time) -ForegroundColor $(if ($ok) { 'Green' } else { 'Red' })
  }
}
