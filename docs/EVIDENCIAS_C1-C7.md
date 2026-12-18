# Casos C1–C7: cómo reproducirlos

Con la solución arrancada y los datos reiniciados (`scripts/sql/02_reiniciar_datos_pedidos.sql` y
`inventario-service_ei/inventario-service/database/02_reset_stock_demo.sql`), ejecutar los scripts en este orden. Las capturas y el resultado
PASS/FAIL de cada caso están en el informe `4622_GRUPO_04_EI.pdf`.

| Caso | Script | Qué se comprueba |
|---|---|---|
| C1 Registro integrado | `c1-registro-integrado.ps1`, `c1b-datos-de-prueba.ps1` | POST por Gateway 201; mismo ID y total en MySQL; stock antes/después en SQL Server |
| C2 Revisión válida | `c2-revision-valida.ps1` | 201; `revisado = 1` y una fila; el mismo ID en el listado y el resumen de Reportes |
| C3 Revisión duplicada | `c3-revision-duplicada.ps1` | 409; la observación y el número de filas no cambian |
| C4 Validaciones | `c4-validaciones.ps1`, `c4b-estado-invalido.ps1` | Observación vacía 400, ID inexistente 404, estado inválido 400, sin cambios parciales |
| C5 Contrato de consulta | `c5-contrato-consulta.ps1`, `c5b-pedidos-no-disponible.ps1` | Filtros, totales y porcentaje iguales a MySQL; 503 con Pedidos detenido |
| C6 Rollback local | `c6a-rollback-prueba.ps1`, `c6b-rollback-mysql.ps1` | Falla el INSERT después del UPDATE: el pedido sigue pendiente y sin fila |
| C7 Descubrimiento | `c7-descubrimiento.ps1` | Instancias UP en Eureka, health de las 5 apps Spring, stock público y reserva no publicada (404) |

Pruebas automatizadas: `postman-runner.ps1` (Newman) y `mvn-test.ps1` (los seis proyectos).
