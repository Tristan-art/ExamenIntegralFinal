param([int]$Id = 1)
. "$PSScriptRoot\comun.ps1"
Titulo "C2 - Revisión válida del pedido $Id por Gateway"
$estado = "SELECT p.id, p.revisado, (SELECT COUNT(*) FROM pedido_revision r WHERE r.pedido_id = p.id) AS filas_revision FROM pedido p WHERE p.id = $Id"

Paso 'MySQL antes: pedido pendiente y sin fila de revisión'
MySql $estado

Paso 'Registrar la revisión (contrato público por Gateway)'
Api POST "$baseGateway/api/v1/pedidos/$Id/revisiones" '{"observacion":"Conforme"}' | Out-Null

Paso 'MySQL después: revisado = 1 y una sola fila en pedido_revision'
MySql $estado
MySql "SELECT id, pedido_id, observacion, fecha_revision FROM pedido_revision WHERE pedido_id = $Id"

Paso "Reportes por Gateway: el pedido $Id aparece como REVISADO y cuenta en el resumen"
Api GET "$baseGateway/api/v1/reportes/revisiones?estado=REVISADO" | Out-Null
Api GET "$baseGateway/api/v1/reportes/estadisticas/revisiones" | Out-Null
