. "$PSScriptRoot\comun.ps1"
Titulo 'C5 - Contrato de consulta: filtros y resumen por Gateway'

Paso 'Filtro PENDIENTE'
Api GET "$baseGateway/api/v1/reportes/revisiones?estado=PENDIENTE" | Out-Null
Paso 'Filtro REVISADO'
Api GET "$baseGateway/api/v1/reportes/revisiones?estado=REVISADO" | Out-Null
Paso 'Sin filtro (todos)'
Api GET "$baseGateway/api/v1/reportes/revisiones" | Out-Null

Paso 'Resumen calculado por Reportes desde la API de Pedidos'
Api GET "$baseGateway/api/v1/reportes/estadisticas/revisiones" | Out-Null

Paso 'Comparación con MySQL'
MySql "SELECT COUNT(*) AS total, SUM(revisado) AS revisados, SUM(1 - revisado) AS pendientes, ROUND(100 * SUM(revisado) / COUNT(*), 2) AS porcentaje FROM pedido"
