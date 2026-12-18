# C6, parte B: el mismo fallo en MySQL real. Una restricción CHECK temporal (creada con root de laboratorio) hace que el
# INSERT de pedido_revision falle después del UPDATE del pedido. Al final se elimina la restricción.
param([int]$Id = 3, [string]$LogPedidos)
. "$PSScriptRoot\comun.ps1"
Titulo "C6 - Rollback real en MySQL (pedido $Id)"

$falla = 'FORZAR FALLO EN INSERT'
$estado = "SELECT p.id, p.revisado, (SELECT COUNT(*) FROM pedido_revision r WHERE r.pedido_id = p.id) AS filas_revision FROM pedido p WHERE p.id = $Id"

Paso 'Agregar una restricción temporal que rechaza esa observación (usuario root de laboratorio)'
$sqlCheck = "ALTER TABLE pedido_revision ADD CONSTRAINT ck_forzar_fallo CHECK (observacion <> '$falla')"
Write-Host "   [MySQL root] $sqlCheck" -ForegroundColor DarkGray
& $MySqlExe -h 127.0.0.1 -u root -D pedidosdb -e $sqlCheck

Paso 'MySQL antes'
MySql $estado

Paso 'Revisar el pedido: el UPDATE se ejecuta y el INSERT falla'
$inicio = if ($LogPedidos -and (Test-Path $LogPedidos)) { (Get-Content $LogPedidos).Count } else { 0 }
Api POST "$baseGateway/api/v1/pedidos/$Id/revisiones" "{`"observacion`":`"$falla`"}" | Out-Null
Start-Sleep 1

if ($LogPedidos -and (Test-Path $LogPedidos)) {
  Paso 'Log de pedidos-service: lo que pasó dentro de la transacción'
  Get-Content $LogPedidos -Encoding UTF8 | Select-Object -Skip $inicio |
    Select-String -CaseSensitive -Pattern 'Creating new transaction with name \[com|UPDATE pedido|INSERT INTO pedido_revision|Rolling back|onstraint' |
    Select-Object -First 6 | ForEach-Object {
      $linea = ($_.Line -replace '^.*?\s(DEBUG|INFO|ERROR|WARN)\s.*?:\s', '') -replace '\s+', ' '
      if ($linea.Length -gt 118) { $linea = $linea.Substring(0, 118) + '...' }
      Write-Host "   $linea" -ForegroundColor $(if ($linea -match 'Rolling back|onstraint') { 'Magenta' } else { 'Gray' })
    }
}

Paso 'MySQL después: revisado sigue en 0 y no hay fila de revisión'
MySql $estado

Paso 'Quitar la restricción temporal'
Write-Host "   [MySQL root] ALTER TABLE pedido_revision DROP CHECK ck_forzar_fallo" -ForegroundColor DarkGray
& $MySqlExe -h 127.0.0.1 -u root -D pedidosdb -e 'ALTER TABLE pedido_revision DROP CHECK ck_forzar_fallo'
