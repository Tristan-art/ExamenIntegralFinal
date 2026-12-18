. "$PSScriptRoot\comun.ps1"
Titulo 'C7 - Descubrimiento (Eureka), health de las cinco apps Spring y rutas del Gateway'

Paso 'Instancias registradas en Eureka (GET :8761/eureka/apps)'
$apps = (& curl.exe -s -H 'Accept: application/json' 'http://localhost:8761/eureka/apps') | ConvertFrom-Json
foreach ($a in @($apps.applications.application)) {
  foreach ($i in @($a.instance)) {
    Write-Host ("      {0,-26} {1,-45} {2}" -f $a.name, $i.instanceId, $i.status) -ForegroundColor Green
  }
}

Paso 'Actuator health de las cinco aplicaciones Spring'
function Salud([string]$url, [string]$cookies) {
  $extra = if ($cookies) { @('-b', $cookies) } else { @() }
  $r = (& curl.exe -s -w ' %{http_code}' @extra $url) -join ''
  $codigo = [int]$r.Substring($r.Length - 3); $cuerpo = $r.Substring(0, $r.Length - 4)
  $estado = if ($cuerpo -match '"status"\s*:\s*"(\w+)"') { "status: $($Matches[1])" } else { '' }
  Write-Host ("   GET {0,-62} <- HTTP {1}  {2}" -f $url, $codigo, $estado) -ForegroundColor (Color $codigo)
}
foreach ($u in 'http://localhost:8761/actuator/health', "$baseGateway/actuator/health", 'http://localhost:8085/actuator/health',
               'http://localhost:8083/pedidos-reportes-service/actuator/health', "$Web/actuator/health") { Salud $u }
Write-Host '   Web protege su Actuator con Spring Security (sin sesión responde 302 al login). Con la sesión del operador:' -ForegroundColor DarkGray
Salud "$Web/actuator/health" (Login 'operador')

Paso 'APIs por Gateway (lb://pedidos-service y stock público de Inventario)'
Api GET "$baseGateway/api/v1/pedidos" -maximo 1 | Out-Null
Api GET "$baseGateway/api/v1/inventario/productos/codigo/LAP-001/stock" | Out-Null

Paso 'Rutas que el Gateway NO publica: reserva de Inventario y lectura interna de Pedidos'
Api POST "$baseGateway/api/v1/inventario/productos/codigo/LAP-001/reservas" '{"cantidad":1}' | Out-Null
Api GET "$baseGateway/api/v1/pedidos/revisiones?estado=REVISADO" | Out-Null
