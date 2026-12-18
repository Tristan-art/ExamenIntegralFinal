# Funciones compartidas por los casos C1-C7 de la Evaluación Integral (grupo 04).
# Requisitos: la solución arrancada (MySQL 3306, SQL Server 1433, Inventario 8082, Eureka 8761, Pedidos 8085,
# Reportes 8083, Gateway 18080 y Web 8081). EI_PROYECTO: carpeta con los seis proyectos (por defecto, la raíz del repositorio).
# Las claves de laboratorio se leen de variables de entorno o de los application.properties; no se muestran.

[Console]::OutputEncoding = [Text.Encoding]::UTF8
$OutputEncoding = [Text.Encoding]::UTF8

$baseGateway = 'http://localhost:18080'
$Web = 'http://localhost:8081/sistema-pedidos'
$Proyecto = if ($env:EI_PROYECTO) { $env:EI_PROYECTO } else { (Resolve-Path "$PSScriptRoot\..\..").Path }
$PropPedidos = Get-Content "$Proyecto\pedidos-service_ei\pedidos-service\src\main\resources\application.properties" -Raw -Encoding UTF8
$PropWeb = Get-Content "$Proyecto\pedidos-web-client_ei\pedidos-web-client\src\main\resources\application.properties" -Raw -Encoding UTF8
$MySqlExe = if ($env:MYSQL_EXE) { $env:MYSQL_EXE } else { 'mysql' }

try {
  $maximo = $Host.UI.RawUI.MaxPhysicalWindowSize
  $ancho = [Math]::Min(125, $maximo.Width)
  $Host.UI.RawUI.BufferSize = New-Object Management.Automation.Host.Size($ancho, 3000)
  $Host.UI.RawUI.WindowSize = New-Object Management.Automation.Host.Size($ancho, [Math]::Min(58, $maximo.Height - 1))
} catch { }

function ClaveLab([string]$variable, [string]$propiedad, [string]$texto) {
  $valor = [Environment]::GetEnvironmentVariable($variable)
  if ($valor) { return $valor }
  return [regex]::Match($texto, [regex]::Escape($propiedad) + '=\$\{[A-Z_]+:(.+?)\}').Groups[1].Value
}

function Titulo([string]$texto) {
  $Host.UI.RawUI.WindowTitle = $texto
  Write-Host ('=' * 100) -ForegroundColor Cyan
  Write-Host "  $texto" -ForegroundColor Cyan
  Write-Host ('=' * 100) -ForegroundColor Cyan
}

function Paso([string]$texto) {
  Write-Host ''
  Write-Host ">> $texto" -ForegroundColor Yellow
}

function Color([int]$codigo) {
  if ($codigo -ge 200 -and $codigo -lt 400) { return 'Green' }
  if ($codigo -ge 500) { return 'Magenta' }
  return 'Red'
}

# Escribe un texto largo partido por palabras para que la consola no corte palabras a la mitad.
function Escribir([string]$texto, [string]$color = 'Gray', [string]$sangria = '      ', [string]$sangria2 = '        ') {
  $linea = $sangria
  foreach ($palabra in ($texto -split ' ')) {
    if (($linea.Length + $palabra.Length + 1) -gt 121 -and $linea.Trim()) {
      Write-Host $linea -ForegroundColor $color
      $linea = $sangria2 + $palabra
    } elseif ($linea.Trim()) { $linea = "$linea $palabra" } else { $linea = "$linea$palabra" }
  }
  if ($linea.Trim()) { Write-Host $linea -ForegroundColor $color }
}

function Valor($v) { if ($null -eq $v) { 'null' } else { "$v" } }

function MostrarJson([string]$texto, [int]$maximo = 8) {
  try { $datos = $texto | ConvertFrom-Json } catch { Write-Host "      $texto" -ForegroundColor Gray; return $null }
  $lista = @($datos)
  if ($lista.Count -eq 0) { Write-Host '      [] (lista vacía)' -ForegroundColor Gray; return $datos }
  if ($texto.TrimStart().StartsWith('[')) { Write-Host "      lista con $($lista.Count) elemento(s):" -ForegroundColor Gray }
  foreach ($o in ($lista | Select-Object -First $maximo)) {
    $props = $o.PSObject.Properties | Where-Object { $_.Name -notin @('instance', 'type', 'productoNombre') }
    $pares = $props | ForEach-Object { "$($_.Name): $(Valor $_.Value)" }
    Escribir ('{ ' + ($pares -join ', ') + ' }')
  }
  return $datos
}

# Llamada HTTP a una API (por defecto, vía Gateway). Muestra método, URL, body, código y JSON de respuesta.
function Api([string]$metodo, [string]$url, [string]$cuerpo, [int]$maximo = 8, [string]$cookies) {
  Write-Host "   $metodo $url" -ForegroundColor White
  $argumentos = @('-s', '-g', '-o', ($salida = [IO.Path]::GetTempFileName()), '-w', '%{http_code} %{time_total}', '--max-time', '15', '-X', $metodo,
                  '-H', 'Accept: application/json')
  if ($cookies) { $argumentos += @('-b', $cookies); Write-Host '   (con la sesión web iniciada)' -ForegroundColor DarkGray }
  if ($cuerpo) {
    Write-Host "   body $cuerpo" -ForegroundColor White
    $archivo = [IO.Path]::GetTempFileName()
    [IO.File]::WriteAllText($archivo, $cuerpo, (New-Object Text.UTF8Encoding $false))
    $argumentos += @('-H', 'Content-Type: application/json', '--data-binary', "@$archivo")
  }
  $codigo, $segundos = "$(& curl.exe @argumentos $url)".Split(' ')
  $codigo = [int]$codigo
  if ($codigo -eq 0) { Write-Host '   <- Sin respuesta: conexión rechazada' -ForegroundColor Magenta; return $null }
  $tiempo = if ([double]::Parse($segundos, [Globalization.CultureInfo]::InvariantCulture) -ge 1) { "  (en $([Math]::Round([double]::Parse($segundos, [Globalization.CultureInfo]::InvariantCulture), 1)) s)" } else { '' }
  Write-Host "   <- HTTP $codigo$tiempo" -ForegroundColor (Color $codigo)
  $texto = [IO.File]::ReadAllText($salida, [Text.Encoding]::UTF8)
  if ($texto.Trim()) { return (MostrarJson $texto $maximo) }
  return $null
}

# Inicia sesión con el formulario real de Spring Security y devuelve el archivo de cookies.
function Login([string]$usuario) {
  $clave = if ($usuario -eq 'operador') { ClaveLab 'PEDIDOS_OPERADOR_PASSWORD' 'demo.security.operador-password' $PropWeb }
           else { ClaveLab 'PEDIDOS_CONSULTA_PASSWORD' 'demo.security.consulta-password' $PropWeb }
  $cookies = [IO.Path]::GetTempFileName()
  $pagina = (& curl.exe -s -c $cookies -b $cookies "$Web/login") -join ''
  $token = [regex]::Match($pagina, 'name="_csrf"[^>]*value="([^"]+)"').Groups[1].Value
  $codigo = & curl.exe -s -o NUL -w '%{http_code}' -c $cookies -b $cookies -X POST "$Web/login" `
    --data-urlencode "username=$usuario" --data-urlencode "password=$clave" --data-urlencode "_csrf=$token"
  Write-Host "   Sesión web iniciada como $usuario (POST /login -> HTTP $codigo)" -ForegroundColor DarkGray
  return $cookies
}

function TokenCsrf([string]$cookies) {
  $pagina = (& curl.exe -s -c $cookies -b $cookies "$Web/supervision/pedidos") -join ''
  return [regex]::Match($pagina, 'name="_csrf"[^>]*value="([^"]+)"').Groups[1].Value
}

function MensajePantalla([string]$html) {
  $m = [regex]::Match($html, 'class="(?:alerta (?:error|exito)|error)"[^>]*>\s*(.*?)\s*</', 'Singleline')
  if ($m.Success) { return ($m.Groups[1].Value -replace '<[^>]+>', '' -replace '\s+', ' ').Trim() }
  return $null
}

# POST /supervision/pedidos/{id}/revisar desde la Web (con sesión y token CSRF).
function RevisarWeb([string]$cookies, [string]$token, [string]$id, [string]$observacion) {
  Write-Host "   POST $Web/supervision/pedidos/$id/revisar  observacion='$observacion'" -ForegroundColor White
  $salida = [IO.Path]::GetTempFileName()
  $r = & curl.exe -s -g -o $salida -w '%{http_code} %{redirect_url}' --max-time 10 -b $cookies -X POST `
    "$Web/supervision/pedidos/$id/revisar" --data-urlencode "observacion=$observacion" --data-urlencode "_csrf=$token"
  $http, $destino = "$r".Split(' ', 2)
  if ([int]$http -eq 302) { Write-Host "   <- HTTP 302 -> $destino  (Post/Redirect/Get)" -ForegroundColor Green; return }
  Write-Host "   <- HTTP $http" -ForegroundColor (Color ([int]$http))
  $mensaje = MensajePantalla ([IO.File]::ReadAllText($salida, [Text.Encoding]::UTF8))
  if ($mensaje) { Write-Host "      Mensaje en la pantalla: $mensaje" -ForegroundColor Gray }
}

# Consulta directa a MySQL (pedidosdb) para comparar con lo que responde la API.
function MySql([string]$sql) {
  Escribir "[MySQL pedidosdb] $sql" 'DarkGray' '   ' '      ' 
  $env:MYSQL_PWD = ClaveLab 'DB_PASSWORD' 'spring.datasource.password' $PropPedidos
  $filas = & $MySqlExe -h 127.0.0.1 -u spedidos_app -D pedidosdb --default-character-set=utf8mb4 -t -e $sql
  Remove-Item Env:\MYSQL_PWD
  if ($filas) { $filas | ForEach-Object { Write-Host "      $_" -ForegroundColor Green } } else { Write-Host '      (sin filas)' -ForegroundColor Green }
}

# Consulta directa a SQL Server (InventarioDB) con autenticación de Windows; se muestra como tabla.
function SqlServer([string]$sql) {
  Escribir "[SQL Server InventarioDB] $sql" 'DarkGray' '   ' '      ' 
  $lineas = & sqlcmd -S localhost -E -d InventarioDB -W -s '|' -Q "SET NOCOUNT ON; $sql" | Where-Object { $_ -and $_ -notmatch '^[-|]+$' }
  $filas = @($lineas | ForEach-Object { , ($_ -split '\|') })
  $anchos = 0..($filas[0].Count - 1) | ForEach-Object { $c = $_; ($filas | ForEach-Object { $_[$c].Length } | Measure-Object -Maximum).Maximum }
  $borde = '+' + (($anchos | ForEach-Object { '-' * ($_ + 2) }) -join '+') + '+'
  $linea = { param($f) '| ' + ((0..($f.Count - 1) | ForEach-Object { $f[$_].PadRight($anchos[$_]) }) -join ' | ') + ' |' }
  Write-Host "      $borde" -ForegroundColor Green
  Write-Host ('      ' + (& $linea $filas[0])) -ForegroundColor Green
  Write-Host "      $borde" -ForegroundColor Green
  $filas | Select-Object -Skip 1 | ForEach-Object { Write-Host ('      ' + (& $linea $_)) -ForegroundColor Green }
  Write-Host "      $borde" -ForegroundColor Green
}
