<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Supervisión de pedidos - ISIL</title>
    <c:url var="cssUrl" value="/assets/css/app.css"/>
    <link rel="stylesheet" href="${cssUrl}">
</head>
<body>
<div class="contenedor">
    <header class="cabecera">
        <div>
            <p class="eyebrow">Supervisión transaccional</p>
            <h1>Revisiones de pedidos</h1>
            <p class="subtitulo">Las consultas y el registro se realizan a través del API Gateway.</p>
        </div>
        <div class="acciones-cabecera">
            <c:url var="pedidosUrl" value="/pedidos"/>
            <a href="${pedidosUrl}" class="boton-link boton-link-secundario">Volver a pedidos</a>
            <c:url var="logoutUrl" value="/logout"/>
            <form method="post" action="${logoutUrl}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                <button type="submit">Cerrar sesión</button>
            </form>
        </div>
    </header>

    <c:if test="${not empty exito}">
        <div class="alerta exito"><c:out value="${exito}"/></div>
    </c:if>
    <c:if test="${not empty error}">
        <div class="alerta error"><c:out value="${error}"/></div>
    </c:if>

    <section class="tarjeta">
        <h2>Resumen de supervisión</h2>
        <div class="tabla-scroll">
            <table>
                <thead>
                <tr>
                    <th>Total pedidos</th>
                    <th>Total revisados</th>
                    <th>Total pendientes</th>
                    <th>Porcentaje revisado</th>
                </tr>
                </thead>
                <tbody>
                <tr>
                    <td><c:out value="${resumen.totalPedidos}"/></td>
                    <td><c:out value="${resumen.totalRevisados}"/></td>
                    <td><c:out value="${resumen.totalPendientes}"/></td>
                    <td><c:out value="${resumen.porcentajeRevisado}"/>%</td>
                </tr>
                </tbody>
            </table>
        </div>
    </section>

    <section class="tarjeta">
        <h2>Estado y registro de revisiones</h2>
        <div class="tabla-scroll">
            <table>
                <thead>
                <tr>
                    <th>Pedido</th>
                    <th>Cliente</th>
                    <th>Producto</th>
                    <th>Total</th>
                    <th>Estado</th>
                    <th>Observación</th>
                    <th>Fecha de revisión</th>
                    <th>Acción</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="revision" items="${revisiones}">
                    <tr>
                        <td>#<c:out value="${revision.pedidoId}"/></td>
                        <td><c:out value="${revision.cliente}"/></td>
                        <td><c:out value="${revision.productoCodigo}"/></td>
                        <td><c:out value="${revision.total}"/></td>
                        <td><c:out value="${revision.revisado ? 'REVISADO' : 'PENDIENTE'}"/></td>
                        <td><c:out value="${revision.observacion}"/></td>
                        <td><c:out value="${revision.fechaRevision}"/></td>
                        <td>
                            <%-- El formulario solo se muestra a OPERADOR; el servidor igual rechaza (403) otro rol. --%>
                            <c:choose>
                                <c:when test="${not revision.revisado and pageContext.request.isUserInRole('OPERADOR')}">
                                    <c:url var="revisionUrl"
                                           value="/supervision/pedidos/${revision.pedidoId}/revisar"/>
                                    <form method="post" action="${revisionUrl}">
                                        <input type="hidden"
                                               name="${_csrf.parameterName}"
                                               value="${_csrf.token}">
                                        <label>
                                            Observación
                                            <input name="observacion"
                                                   required
                                                   maxlength="500"
                                                   autocomplete="off">
                                        </label>
                                        <button type="submit">Registrar revisión</button>
                                    </form>
                                </c:when>
                                <c:when test="${not revision.revisado}">
                                    <span>Solo consulta</span>
                                </c:when>
                                <c:otherwise>
                                    <span>Sin acciones</span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty revisiones}">
                    <tr>
                        <td colspan="8" class="sin-datos">No hay pedidos para supervisar.</td>
                    </tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </section>
</div>
</body>
</html>
