. "$PSScriptRoot\comun.ps1"
Titulo 'C5 (error) - Pedidos detenido: respuesta de Reportes, del Gateway y de la Web'

Paso 'pedidos-service está detenido'
Api GET 'http://localhost:8085/actuator/health' | Out-Null

Paso 'Diagnóstico directo a Reportes (puerto 8083): 503 con mensaje; el connect-timeout de 1 s corta la espera'
Api GET 'http://localhost:8083/pedidos-reportes-service/api/v1/pedidos/estadisticas/revisiones' | Out-Null

Paso 'Contrato público por Gateway: 503 con el mismo mensaje, antes del límite de 5 s del Gateway'
Api GET "$baseGateway/api/v1/reportes/revisiones?estado=PENDIENTE" | Out-Null
Api GET "$baseGateway/api/v1/reportes/estadisticas/revisiones" | Out-Null

Paso 'Pantalla de supervisión: mensaje comprensible, sin trazas técnicas'
$operador = Login 'operador'
$html = (& curl.exe -s -b $operador "$Web/supervision/pedidos") -join "`n"
Write-Host "   GET $Web/supervision/pedidos" -ForegroundColor White
Write-Host "      Mensaje en la pantalla: $(MensajePantalla $html)" -ForegroundColor Gray
