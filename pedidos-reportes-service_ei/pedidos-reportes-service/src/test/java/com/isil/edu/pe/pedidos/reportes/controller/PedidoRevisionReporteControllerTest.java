package com.isil.edu.pe.pedidos.reportes.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.isil.edu.pe.pedidos.reportes.service.PedidoReporteService;
import com.isil.edu.pe.pedidos.reportes.service.domain.RevisionPedido;
import com.isil.edu.pe.pedidos.reportes.service.domain.ResumenRevisiones;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

class PedidoRevisionReporteControllerTest {

  private PedidoReporteService service;
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    service = mock(PedidoReporteService.class);
    mockMvc = MockMvcBuilders.standaloneSetup(new PedidoReporteController(service)).build();
  }

  @Test
  void publicaLaListaDeRevisionesPorEstado() throws Exception {
    when(service.listarRevisiones("REVISADO")).thenReturn(List.of(
        new RevisionPedido(42, "Ana Torres", "TEC-001", new BigDecimal("100.00"), true,
            "Validado", LocalDateTime.of(2026, 12, 1, 10, 0))));

    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "REVISADO"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].pedidoId").value(42))
        .andExpect(jsonPath("$[0].cliente").value("Ana Torres"))
        .andExpect(jsonPath("$[0].productoCodigo").value("TEC-001"))
        .andExpect(jsonPath("$[0].total").value(100.00))
        .andExpect(jsonPath("$[0].revisado").value(true))
        .andExpect(jsonPath("$[0].observacion").value("Validado"))
        .andExpect(jsonPath("$[0].fechaRevision").exists());
  }

  @Test
  void publicaElResumenDeRevisiones() throws Exception {
    when(service.obtenerResumenRevisiones()).thenReturn(
        new ResumenRevisiones(5, 3, 2, new BigDecimal("60.00")));

    mockMvc.perform(get("/api/v1/pedidos/estadisticas/revisiones"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalPedidos").value(5))
        .andExpect(jsonPath("$.totalRevisados").value(3))
        .andExpect(jsonPath("$.totalPendientes").value(2))
        .andExpect(jsonPath("$.porcentajeRevisado").value(60.00));
  }

  @Test
  void rechazaUnFiltroDeEstadoInvalidoCon400() throws Exception {
    when(service.listarRevisiones("INVALIDO")).thenThrow(
        new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado inválido"));
    mockMvc.perform(get("/api/v1/pedidos/revisiones").param("estado", "INVALIDO"))
        .andExpect(status().isBadRequest());
  }
}
