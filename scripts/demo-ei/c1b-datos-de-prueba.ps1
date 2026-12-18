. "$PSScriptRoot\comun.ps1"
Titulo 'C1 (datos) - Dos pedidos más para tener pendientes y revisados'
Paso 'Datos de prueba para los demás casos: dos pedidos más'
Api POST "$baseGateway/api/v1/pedidos" '{"cliente":"Carlos Rojas","productoCodigo":"MON-001","cantidad":1}' | Out-Null
Api POST "$baseGateway/api/v1/pedidos" '{"cliente":"Lucia Ramos","productoCodigo":"TEC-001","cantidad":3}' | Out-Null
