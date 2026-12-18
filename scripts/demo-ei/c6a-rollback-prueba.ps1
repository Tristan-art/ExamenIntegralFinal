# C6, parte A: la prueba de integración fuerza un fallo real en el INSERT (restricción CHECK en H2) después del UPDATE.
. "$PSScriptRoot\comun.ps1"
Titulo 'C6 - Rollback real en la prueba de integración (JUnit + H2)'

$modulo = if ($env:EI_PRUEBAS) { "$env:EI_PRUEBAS\pedidos-service_ei\pedidos-service" } else { "$Proyecto\pedidos-service_ei\pedidos-service" }
Set-Location $modulo
Paso 'mvn test -Dtest=PedidoTransaccionServiceIntegrationTest#rollbackRevierteElEstadoSiFallaElInsertDeLaRevision  (con el log de SQL y de transacciones)'
$opciones = '-Dlogging.level.org.springframework.jdbc.core=DEBUG -Dlogging.level.org.springframework.orm.jpa.JpaTransactionManager=DEBUG -Dlogging.level.org.springframework.jdbc.support.JdbcTransactionManager=DEBUG'
mvn -B -ntp test "-Dtest=PedidoTransaccionServiceIntegrationTest#rollbackRevierteElEstadoSiFallaElInsertDeLaRevision" "-DargLine=$opciones" 2>&1 |
  Select-String -CaseSensitive -Pattern 'Creating new transaction with name \[com|UPDATE pedido|INSERT INTO pedido_revision|Rolling back|CHECK constraint|Check constraint|Tests run:|BUILD' |
  ForEach-Object {
    $linea = ($_.Line -replace '^.*?\s(DEBUG|INFO|ERROR|WARN)\s.*?:\s', '') -replace '\s+', ' '
    if ($linea.Length -gt 118) { $linea = $linea.Substring(0, 118) + '...' }
    $color = if ($linea -match 'Rolling back|onstraint') { 'Magenta' } elseif ($linea -match 'Tests run|BUILD') { 'Green' } else { 'Gray' }
    Write-Host "   $linea" -ForegroundColor $color
  }
