. "$PSScriptRoot\comun.ps1"
Titulo 'C1 - Registro integrado (Gateway -> Pedidos -> Inventario Jakarta EE)'

Paso 'Stock antes en Jakarta (SQL Server) y por Gateway'
SqlServer "SELECT codigo, nombre, precio, stock FROM dbo.producto_inventario WHERE codigo = 'LAP-001'"
Api GET "$baseGateway/api/v1/inventario/productos/codigo/LAP-001/stock" | Out-Null

Paso 'Registrar el pedido por Gateway (Pedidos reserva stock en Inventario y guarda en MySQL)'
$pedido = Api POST "$baseGateway/api/v1/pedidos" '{"cliente":"Ana Torres","productoCodigo":"LAP-001","cantidad":2}'

Paso "MySQL: el mismo ID y el mismo total, con revisado = 0 (pendiente)"
MySql "SELECT id, cliente, producto_codigo, cantidad, precio_unitario, total, revisado FROM pedido WHERE id = $($pedido.id)"

Paso 'Stock después: bajó en 2 unidades'
SqlServer "SELECT codigo, nombre, precio, stock FROM dbo.producto_inventario WHERE codigo = 'LAP-001'"
Api GET "$baseGateway/api/v1/inventario/productos/codigo/LAP-001/stock" | Out-Null
