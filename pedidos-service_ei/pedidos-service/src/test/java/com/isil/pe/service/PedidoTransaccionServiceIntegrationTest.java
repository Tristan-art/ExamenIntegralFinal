package com.isil.pe.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PedidoTransaccionServiceIntegrationTest {

  @Autowired
  private PedidoTransaccionService service;

  @Autowired
  private PedidoRevisionService revisionService;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @Autowired
  private MockMvc mockMvc;

  private long pedidoId;

  @BeforeEach
  void setUp() {
    jdbcTemplate.update("DELETE FROM pedido_revision");
    jdbcTemplate.update("DELETE FROM pedido_revision_precio");
    jdbcTemplate.update("DELETE FROM pedido");
    jdbcTemplate.update("""
        INSERT INTO pedido (
            cliente, producto_codigo, producto_nombre, precio_unitario,
            cantidad, total, fecha, revisado
        ) VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, FALSE)
        """, "Cliente de prueba", "TEC-001", "Teclado",
        new BigDecimal("100.00"), 2, new BigDecimal("200.00"));
    pedidoId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM pedido", Long.class);
  }

  @Test
  void commitActualizaPrecioTotalYRegistraRevision() throws Exception {
    service.actualizarPrecioUnitarioYrecalcularTotal(pedidoId, new BigDecimal("125.00"));

    assertEquals(0, new BigDecimal("125.00").compareTo(valor("precio_unitario")));
    assertEquals(0, new BigDecimal("250.00").compareTo(valor("total")));
    assertEquals(1, jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido_revision_precio WHERE pedido_id = ?", Integer.class, pedidoId));
    mockMvc.perform(get("/internal/v1/pedidos/{id}/revisiones", pedidoId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].numeroRevision").value(1))
        .andExpect(jsonPath("$[0].precioUnitarioNuevo").value(125.00));
  }

  @Test
  void rollbackReviertePrecioTotalYRevisionCuandoFallaElRecalculo() {
    assertThrows(DataAccessException.class, () ->
        service.actualizarPrecioUnitarioYrecalcularTotal(
            pedidoId, new BigDecimal("5000000000.00")));

    assertEquals(0, new BigDecimal("100.00").compareTo(valor("precio_unitario")));
    assertEquals(0, new BigDecimal("200.00").compareTo(valor("total")));
    assertEquals(0, jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido_revision_precio WHERE pedido_id = ?", Integer.class, pedidoId));
  }

  @Test
  void transaccionProgramaticaActualizaYDevuelveFalseParaIdInexistente() {
    assertTrue(service.actualizarPrecioUnitarioYrecalcularTotalProgramatico(
        pedidoId, new BigDecimal("110.00")));
    assertFalse(service.actualizarPrecioUnitarioYrecalcularTotalProgramatico(
        Long.MAX_VALUE, new BigDecimal("110.00")));
  }

  @Test
  void endpointInternoFiltraPedidosPorCliente() throws Exception {
    mockMvc.perform(get("/internal/v1/pedidos").param("cliente", "Cliente"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].cliente").value("Cliente de prueba"));
  }

  @Test
  void endpointHttpActualizaElPrecioYValidaLaEntrada() throws Exception {
    mockMvc.perform(put("/api/v1/pedidos/{id}/precio", pedidoId)
            .contentType("application/json")
            .content("{\"precioUnitario\": 125.00}"))
        .andExpect(status().isNoContent());

    mockMvc.perform(put("/api/v1/pedidos/{id}/precio", pedidoId)
            .contentType("application/json")
            .content("{\"precioUnitario\": -1}"))
        .andExpect(status().isBadRequest());

    mockMvc.perform(put("/api/v1/pedidos/{id}/precio", Long.MAX_VALUE)
            .contentType("application/json")
            .content("{\"precioUnitario\": 125.00}"))
        .andExpect(status().isNotFound());

    mockMvc.perform(put("/api/v1/pedidos/{id}/precio", pedidoId)
            .contentType("application/json")
            .content("{\"precioUnitario\": 1.001}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void registraUnaRevisionYMarcaElPedidoRevisado() throws Exception {
    assertFalse(jdbcTemplate.queryForObject(
        "SELECT revisado FROM pedido WHERE id = ?", Boolean.class, pedidoId));

    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", pedidoId)
            .contentType("application/json")
            .content("{\"observacion\":\"Pedido verificado\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.pedidoId").value(pedidoId))
        .andExpect(jsonPath("$.revisado").value(true))
        .andExpect(jsonPath("$.observacion").value("Pedido verificado"))
        .andExpect(jsonPath("$.fechaRevision").exists());

    assertTrue(jdbcTemplate.queryForObject(
        "SELECT revisado FROM pedido WHERE id = ?", Boolean.class, pedidoId));
  }

  @Test
  void rechazaObservacionVaciaSinCambiarElPedido() throws Exception {
    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", pedidoId)
            .contentType("application/json")
            .content("{\"observacion\":\"  \"}"))
        .andExpect(status().isBadRequest());

    assertFalse(jdbcTemplate.queryForObject(
        "SELECT revisado FROM pedido WHERE id = ?", Boolean.class, pedidoId));
    assertEquals(0, jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido_revision", Integer.class));
  }

  @Test
  void rollbackRevierteElEstadoSiFallaElInsertDeLaRevision() {
    jdbcTemplate.execute("""
        ALTER TABLE pedido_revision
        ADD CONSTRAINT chk_revision_pedido_test
        CHECK (observacion <> 'Forzar fallo INSERT')
        """);

    try {
      assertThrows(DataAccessException.class, () ->
          revisionService.registrar(pedidoId, "Forzar fallo INSERT"));
    } finally {
      jdbcTemplate.execute(
          "ALTER TABLE pedido_revision DROP CONSTRAINT chk_revision_pedido_test");
    }

    assertFalse(jdbcTemplate.queryForObject(
        "SELECT revisado FROM pedido WHERE id = ?", Boolean.class, pedidoId));
    assertEquals(0, jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido_revision WHERE pedido_id = ?", Integer.class, pedidoId));
  }

  @Test
  void devuelve404ParaPedidoInexistenteAlRevisar() throws Exception {
    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", Long.MAX_VALUE)
            .contentType("application/json")
            .content("{\"observacion\":\"No existe\"}"))
        .andExpect(status().isNotFound());
  }

  @Test
  void listadoPendienteIncluyeElContratoYDejaVaciosLosCamposDeRevision() throws Exception {
    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "PENDIENTE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].pedidoId").value(pedidoId))
        .andExpect(jsonPath("$[0].cliente").value("Cliente de prueba"))
        .andExpect(jsonPath("$[0].productoCodigo").value("TEC-001"))
        .andExpect(jsonPath("$[0].total").value(200.00))
        .andExpect(jsonPath("$[0].revisado").value(false))
        .andExpect(jsonPath("$[0].observacion").doesNotExist())
        .andExpect(jsonPath("$[0].fechaRevision").doesNotExist());
  }

  @Test
  void rechazaLaSegundaRevisionCon409YFiltraPorEstado() throws Exception {
    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", pedidoId)
            .contentType("application/json")
            .content("{\"observacion\":\"Primera revisión\"}"))
        .andExpect(status().isCreated());

    mockMvc.perform(post("/api/v1/pedidos/{id}/revisiones", pedidoId)
            .contentType("application/json")
            .content("{\"observacion\":\"Duplicada\"}"))
        .andExpect(status().isConflict());

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "REVISADO"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].pedidoId").value(pedidoId))
        .andExpect(jsonPath("$[0].cliente").value("Cliente de prueba"))
        .andExpect(jsonPath("$[0].productoCodigo").value("TEC-001"))
        .andExpect(jsonPath("$[0].total").value(200.00))
        .andExpect(jsonPath("$[0].revisado").value(true))
        .andExpect(jsonPath("$[0].observacion").value("Primera revisión"))
        .andExpect(jsonPath("$[0].fechaRevision").exists());

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "PENDIENTE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isEmpty());

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "INVALIDO"))
        .andExpect(status().isBadRequest());
  }

  private BigDecimal valor(String columna) {
    return jdbcTemplate.queryForObject(
        "SELECT " + columna + " FROM pedido WHERE id = ?", BigDecimal.class, pedidoId);
  }
}
