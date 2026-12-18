package com.isil.edu.pe.pedidos.reportes.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.isil.edu.pe.pedidos.reportes.client.PedidoInternoClient;
import com.isil.edu.pe.pedidos.reportes.exception.PedidoNoEncontradoException;
import com.isil.edu.pe.pedidos.reportes.service.domain.Pedido;
import com.isil.edu.pe.pedidos.reportes.service.domain.RevisionPedido;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PedidoReporteServiceImplTest {

  @Mock
  private PedidoInternoClient pedidoClient;

  private PedidoReporteServiceImpl service;

  @BeforeEach
  void setUp() {
    service = new PedidoReporteServiceImpl(pedidoClient);
  }

  @Test
  void filtraPedidosYCalculaResumenDesdeLaRespuestaRemota() {
    when(pedidoClient.listarPedidos()).thenReturn(pedidos());
    when(pedidoClient.buscarPorCliente("aNa")).thenReturn(pedidos());

    assertEquals(2, service.buscarPorCliente("  aNa ").size());
    assertEquals(0, service.buscarPorCliente(" ").size());
    assertEquals(3L, service.obtenerResumen().totalUnidades());
    assertEquals(0, new BigDecimal("250.00")
        .compareTo(service.obtenerResumen().importeAcumulado()));
    assertEquals(0, new BigDecimal("125.00")
        .compareTo(service.obtenerResumen().ticketPromedio()));
  }

  @Test
  void agrupaProductosYOrdenaPorUnidadesVendidas() {
    when(pedidoClient.listarPedidos()).thenReturn(pedidos());

    var productos = service.listarProductosMasVendidos();

    assertEquals(2, productos.size());
    assertEquals("TEC-001", productos.getFirst().productoCodigo());
    assertEquals(2L, productos.getFirst().totalUnidades());
  }

  @Test
  void devuelveNotFoundParaPedidoQueNoExisteEnElServicioRemoto() {
    when(pedidoClient.listarPedidos()).thenReturn(pedidos());

    assertThrows(PedidoNoEncontradoException.class, () -> service.obtenerPorId(999));
  }

  @Test
  void agregaRevisionesYCalculaSusEstadisticas() {
    List<RevisionPedido> revisiones = List.of(
        new RevisionPedido(1, "Ana", "TEC-001", new BigDecimal("100.00"), true,
            "Validado", LocalDateTime.of(2026, 12, 1, 10, 0)),
        new RevisionPedido(2, "Luis", "MOU-001", new BigDecimal("50.00"), false, null, null));
    when(pedidoClient.listarRevisiones("REVISADO")).thenReturn(List.of(revisiones.getFirst()));
    when(pedidoClient.listarRevisiones("TODOS")).thenReturn(revisiones);

    assertEquals(1, service.listarRevisiones("REVISADO").size());
    assertEquals(2, service.obtenerResumenRevisiones().totalPedidos());
    assertEquals(1, service.obtenerResumenRevisiones().totalRevisados());
    assertEquals(1, service.obtenerResumenRevisiones().totalPendientes());
    assertEquals(0, new BigDecimal("50.00")
        .compareTo(service.obtenerResumenRevisiones().porcentajeRevisado()));
  }

  @Test
  void porcentajeDeRevisionesEsCeroCuandoNoHayPedidos() {
    when(pedidoClient.listarRevisiones("TODOS")).thenReturn(List.of());

    var resumen = service.obtenerResumenRevisiones();

    assertEquals(0, resumen.totalPedidos());
    assertEquals(0, BigDecimal.ZERO.compareTo(resumen.porcentajeRevisado()));
  }

  @Test
  void rechazaUnFiltroDeEstadoDesconocidoAntesDeConsultarPedidos() {
    assertThrows(org.springframework.web.server.ResponseStatusException.class,
        () -> service.listarRevisiones("desconocido"));
  }

  private List<Pedido> pedidos() {
    LocalDateTime fecha = LocalDateTime.of(2026, 12, 1, 10, 0);
    return List.of(
        new Pedido(1L, "Ana Torres", "TEC-001", "Teclado",
            new BigDecimal("100.00"), 2, new BigDecimal("200.00"), fecha),
        new Pedido(2L, "Ana Torres", "MOU-001", "Mouse",
            new BigDecimal("50.00"), 1, new BigDecimal("50.00"), fecha));
  }
}
