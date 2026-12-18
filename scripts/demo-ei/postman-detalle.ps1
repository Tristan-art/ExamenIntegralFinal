# Muestra, desde el reporte JSON de Newman, cada solicitud con su código HTTP y sus aserciones.
param([string]$Reporte = "$env:TEMP\newman-ei.json")
. "$PSScriptRoot\comun.ps1"
Titulo 'Postman Runner (Newman) - detalle por solicitud y aserciones'
$r = Get-Content $Reporte -Raw -Encoding UTF8 | ConvertFrom-Json
foreach ($e in $r.run.executions) {
  $total = @($e.assertions).Count
  $fallas = @($e.assertions | Where-Object { $_.error }).Count
  $ok = $fallas -eq 0
  $nombre = $e.item.name; if ($nombre.Length -gt 52) { $nombre = $nombre.Substring(0, 52) }
  Write-Host ("   [{0}] {1,-52} {2,-6} HTTP {3}   aserciones {4}/{5}" -f $(if ($ok) { 'OK' } else { 'XX' }), $nombre,
    $e.request.method, $e.response.code, ($total - $fallas), $total) -ForegroundColor $(if ($ok) { 'Green' } else { 'Red' })
}
$s = $r.run.stats
Paso ("Totales: solicitudes {0} (fallidas {1}), aserciones {2} (fallidas {3})" -f $s.requests.total, $s.requests.failed, $s.assertions.total, $s.assertions.failed)
