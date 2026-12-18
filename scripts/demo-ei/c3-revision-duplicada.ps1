param([int]$Id = 1)
. "$PSScriptRoot\comun.ps1"
Titulo "C3 - Revisión duplicada del pedido $Id"
$filas = "SELECT id, pedido_id, observacion, fecha_revision FROM pedido_revision WHERE pedido_id = $Id"

Paso 'MySQL antes del segundo intento'
MySql $filas

Paso 'Repetir la revisión del mismo ID'
Api POST "$baseGateway/api/v1/pedidos/$Id/revisiones" '{"observacion":"Segunda revisión"}' | Out-Null

Paso 'MySQL después: la misma fila, la misma observación y la misma fecha'
MySql $filas
MySql "SELECT COUNT(*) AS total_filas_revision FROM pedido_revision"
