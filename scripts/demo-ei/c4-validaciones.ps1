param([int]$Id = 2)
. "$PSScriptRoot\comun.ps1"
Titulo 'C4 - Validaciones del POST de revisión: observación vacía, ID inexistente e ID no positivo'
$estado = "SELECT COUNT(*) AS pedidos, SUM(revisado) AS revisados, (SELECT COUNT(*) FROM pedido_revision) AS filas_revision, (SELECT revisado FROM pedido WHERE id = $Id) AS revisado_pedido_$Id FROM pedido"

Paso 'MySQL antes'
MySql $estado

Paso "Observación vacía (pedido $Id pendiente) -> 400"
Api POST "$baseGateway/api/v1/pedidos/$Id/revisiones" '{"observacion":"   "}' | Out-Null

Paso 'ID inexistente -> 404   e   ID no positivo -> 400'
Api POST "$baseGateway/api/v1/pedidos/999999/revisiones" '{"observacion":"Conforme"}' | Out-Null
Api POST "$baseGateway/api/v1/pedidos/0/revisiones" '{"observacion":"Conforme"}' | Out-Null

Paso 'MySQL después: sin cambios parciales'
MySql $estado
