. "$PSScriptRoot\comun.ps1"
Titulo 'C4 - Validaciones del GET de consulta: estado inválido -> 400'

Paso 'Contrato público de Reportes (por Gateway)'
Api GET "$baseGateway/api/v1/reportes/revisiones?estado=ANULADO" | Out-Null

Paso 'Contrato interno de Pedidos (solo diagnóstico directo al puerto 8085; no se publica en el Gateway)'
Api GET 'http://localhost:8085/api/v1/pedidos/revisiones?estado=ANULADO' | Out-Null
Api GET 'http://localhost:8085/api/v1/pedidos/revisiones?estado=REVISADO' | Out-Null
