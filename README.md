# Evaluación Integral · NRC 4622 · Grupo 04

Supervisión y revisión distribuida de pedidos con microservicios. Pedidos es dueño de MySQL y registra la revisión en una
transacción local; Reportes consulta a Pedidos por HTTP; la Web y Postman usan solo el API Gateway; Inventario (Jakarta EE)
administra SQL Server.

## Requisitos y versiones

| Herramienta | Versión usada |
|---|---|
| JDK | 21 |
| Maven | 3.9 (cada proyecto Spring trae `mvnw.cmd`) |
| Spring Boot / Spring Cloud | 4.1.1 / 2025.1.5 |
| Inventario | Jakarta EE 11 en WildFly 41 (`mvn wildfly:run`) |
| Bases de datos | MySQL 8 (`pedidosdb`) y SQL Server (`InventarioDB`) |
| Pruebas API | Postman o Newman 6 |

## Proyectos

Cada proyecto está dentro de una carpeta `<proyecto>_ei/` (así venían los ZIP del docente), salvo `api-gateway`.

| Proyecto | Puerto / contexto | Datos | Eureka |
|---|---|---|---|
| `discovery-server` | 8761 | — | servidor |
| `api-gateway` | 18080 | — | sí |
| `pedidos-service` | 8085 | MySQL `pedidosdb` | sí |
| `pedidos-reportes-service` | 8083 `/pedidos-reportes-service` | ninguno (consulta a Pedidos) | sí |
| `pedidos-web-client` | 8081 `/sistema-pedidos` | ninguno (todo por Gateway) | no |
| `inventario-service` | 8082 `/inventario-service` | SQL Server `InventarioDB` | no |

## Bases de datos

1. MySQL: ejecutar `scripts/sql/01_crear_pedidosdb.sql`. Las tablas las crea Flyway al arrancar Pedidos.
   - Base vacía: se aplican V1–V5.
   - Base existente (laboratorio S15 o PA4): se toma como línea base 2 y se aplican V3–V5. V3 agrega `pedido.revisado`
     si falta; V5 deja `pedido_revision` (id, pedido_id único con FK, observacion, fecha_revision). Haga un respaldo antes.
2. SQL Server: ejecutar `inventario-service_ei/inventario-service/database/01_crear_inventario.sql` y `03_agregar_precio_catalogo.sql`.
3. Para repetir las pruebas con datos conocidos: `scripts/sql/02_reiniciar_datos_pedidos.sql` y
   `inventario-service_ei/inventario-service/database/02_reset_stock_demo.sql`.

## Orden de arranque

Bases de datos → `inventario-service` y `discovery-server` → `pedidos-service` y `pedidos-reportes-service` →
`api-gateway` → `pedidos-web-client`.

```powershell
cd inventario-service_ei\inventario-service; mvn clean wildfly:run   # ver su README.md
cd discovery-server_ei\discovery-server; .\mvnw.cmd spring-boot:run   # igual para los demás proyectos Spring
```

## Variables de entorno (valores por defecto de laboratorio)

| Variable | Proyecto | Por defecto |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | pedidos-service | `jdbc:mysql://localhost:3306/pedidosdb`, `spedidos_app` |
| `INVENTARIO_URL` | pedidos-service | `http://localhost:8082/inventario-service/api/inventario` |
| `FLYWAY_BASELINE_VERSION` | pedidos-service | `2` |
| `PEDIDOS_API_BASE_URL` | pedidos-reportes-service | `http://pedidos-service` (nombre en Eureka) |
| `PEDIDOS_API_CONNECT_TIMEOUT`, `PEDIDOS_API_READ_TIMEOUT` | pedidos-reportes-service | `1s`, `3s` (menos que los 5 s del Gateway) |
| `INVENTARIO_ORIGIN` | api-gateway | `http://localhost:8082` |
| `GATEWAY_URL` | pedidos-web-client | `http://localhost:18080` |
| `PEDIDOS_OPERADOR_PASSWORD`, `PEDIDOS_CONSULTA_PASSWORD` | pedidos-web-client | claves de demostración |
| `EUREKA_URL` | Spring con Eureka | `http://localhost:8761/eureka/` |

`config/platform.env.example` sirve de plantilla. No se suben claves reales.

## Rutas

| Ruta pública (Gateway 18080) | Destino |
|---|---|
| `GET`/`POST /api/v1/pedidos` | `lb://pedidos-service` |
| `POST /api/v1/pedidos/{id}/revisiones` | `lb://pedidos-service` |
| `GET /api/v1/reportes/**` | `lb://pedidos-reportes-service`, reescrita a `/pedidos-reportes-service/api/v1/pedidos/**` |
| `GET /api/v1/inventario/productos` y `.../codigo/{codigo}/stock` | Inventario 8082 (la reserva no se publica) |

Internas (sin ruta en el Gateway): `GET :8085/api/v1/pedidos/revisiones?estado=` y `GET :8085/internal/v1/pedidos`.
Web: `/sistema-pedidos/supervision/pedidos` (OPERADOR registra; CONSULTA solo consulta). Actuator: `/actuator/health`.

## Ejemplos JSON

```http
POST http://localhost:18080/api/v1/pedidos/1/revisiones
{"observacion": "Conforme"}

201 {"pedidoId": 1, "revisado": true, "observacion": "Conforme", "fechaRevision": "2026-12-16T10:59:00"}
409 {"title": "Conflict", "status": 409, "detail": "El pedido 1 ya fue revisado."}
```

```http
GET http://localhost:18080/api/v1/reportes/revisiones?estado=PENDIENTE   (PENDIENTE, REVISADO o TODOS)
200 [{"pedidoId": 2, "cliente": "Carlos Rojas", "productoCodigo": "MON-001", "total": 850.00,
      "revisado": false, "observacion": null, "fechaRevision": null}]

GET http://localhost:18080/api/v1/reportes/estadisticas/revisiones
200 {"totalPedidos": 3, "totalRevisados": 1, "totalPendientes": 2, "porcentajeRevisado": 33.33}
503 {"title": "Servicio de pedidos no disponible", "status": 503, "detail": "No se pudo consultar la fuente de pedidos."}
```

## Pruebas

- **Maven:** `.\scripts\test-safe.ps1` ejecuta `mvn test` en los proyectos Spring (en `inventario-service`, `mvn test`).
  Las pruebas de Pedidos usan H2 en memoria: commit real, rollback real, contrato MockMvc (409/400) y migración de una
  base S15. Reportes prueba sus contratos y el tiempo máximo hacia Pedidos.
- **Postman:** importar `postman/NRC4622.postman_collection.json` y el entorno `NRC4622.local.postman_environment.json`
  (variable `baseGateway=http://localhost:18080`). Son 22 solicitudes con aserciones; guardan el ID creado, así que se
  pueden repetir. Con Newman: `.\scripts\demo-ei\postman-runner.ps1`. Usar solo una instalación local: crear pedidos
  reserva stock.
- **Casos C1–C7:** `scripts/demo-ei/c1-...ps1` a `c7-...ps1` muestran solicitud, respuesta y datos antes/después en MySQL
  y SQL Server (requieren `mysql` y `sqlcmd` en el PATH; `MYSQL_EXE` permite indicar otra ruta).

## Limitaciones

- La reserva de stock (SQL Server, por HTTP) y el guardado del pedido (MySQL) son dos transacciones. Si la reserva se
  confirma y falla MySQL, `@Transactional` no revierte la reserva remota. No hay compensación automática; se propone
  idempotencia de la reserva y conciliación periódica.
- No se repite automáticamente un POST de reserva ni de revisión tras un timeout (`spring.cloud.loadbalancer.retry.enabled=false`).
  El cliente HTTP del Gateway sí repite una vez un GET que recibe 503.
- Con Pedidos detenido, las rutas del Gateway que van directo a Pedidos responden error tras el tiempo de conexión;
  los reportes responden 503 con mensaje.
- Las cuentas de la Web son de demostración y viven en memoria.
