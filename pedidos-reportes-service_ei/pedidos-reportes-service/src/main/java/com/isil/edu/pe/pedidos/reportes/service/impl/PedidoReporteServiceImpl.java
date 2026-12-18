package com.isil.edu.pe.pedidos.reportes.service.impl;

import com.isil.edu.pe.pedidos.reportes.client.PedidoInternoClient;
import com.isil.edu.pe.pedidos.reportes.exception.PedidoNoEncontradoException;
import com.isil.edu.pe.pedidos.reportes.service.PedidoReporteService;
import com.isil.edu.pe.pedidos.reportes.service.domain.Pedido;
import com.isil.edu.pe.pedidos.reportes.service.domain.ProductoVendido;
import com.isil.edu.pe.pedidos.reportes.service.domain.ResumenPedidos;
import com.isil.edu.pe.pedidos.reportes.service.domain.RevisionPedido;
import com.isil.edu.pe.pedidos.reportes.service.domain.ResumenRevisiones;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PedidoReporteServiceImpl implements PedidoReporteService {

  private final PedidoInternoClient pedidoClient;

  public PedidoReporteServiceImpl(PedidoInternoClient pedidoClient) {
    this.pedidoClient = pedidoClient;
  }

  @Override
  public Pedido obtenerPorId(long id) {
    return listarTodos().stream()
        .filter(pedido -> pedido.id() == id)
        .findFirst()
        .orElseThrow(() -> new PedidoNoEncontradoException(id));
  }

  @Override
  public List<Pedido> listarTodos() {
    return pedidoClient.listarPedidos();
  }

  @Override
  public ResumenPedidos obtenerResumen() {
    List<Pedido> pedidos = listarTodos();
    long totalUnidades = pedidos.stream().mapToLong(Pedido::cantidad).sum();
    BigDecimal importe = pedidos.stream()
        .map(Pedido::total)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal promedio = pedidos.isEmpty()
        ? BigDecimal.ZERO.setScale(2)
        : importe.divide(BigDecimal.valueOf(pedidos.size()), 2, RoundingMode.HALF_UP);
    return new ResumenPedidos(pedidos.size(), totalUnidades, importe, promedio);
  }

  @Override
  public List<Pedido> buscarPorCliente(String cliente) {
    if (cliente == null || cliente.isBlank()) {
      return List.of();
    }
    return pedidoClient.buscarPorCliente(cliente.trim());
  }

  @Override
  public List<ProductoVendido> listarProductosMasVendidos() {
    Map<ProductoKey, ProductoAcumulado> acumulados = new HashMap<>();
    for (Pedido pedido : listarTodos()) {
      ProductoKey key = new ProductoKey(pedido.productoCodigo(), pedido.productoNombre());
      ProductoAcumulado acumulado = acumulados.computeIfAbsent(key, ignored -> new ProductoAcumulado());
      acumulado.totalPedidos++;
      acumulado.totalUnidades += pedido.cantidad();
      acumulado.importe = acumulado.importe.add(pedido.total());
    }
    return acumulados.entrySet().stream()
        .map(entry -> new ProductoVendido(
            entry.getKey().codigo(),
            entry.getKey().nombre(),
            entry.getValue().totalPedidos,
            entry.getValue().totalUnidades,
            entry.getValue().importe))
        .sorted(Comparator.comparingLong(ProductoVendido::totalUnidades).reversed()
            .thenComparing(ProductoVendido::importeAcumulado, Comparator.reverseOrder()))
        .toList();
  }

  @Override
  public List<RevisionPedido> listarRevisiones(String estado) {
    String estadoNormalizado = estado == null || estado.isBlank()
        ? "TODOS"
        : estado.trim().toUpperCase(Locale.ROOT);
    if (!List.of("TODOS", "REVISADO", "PENDIENTE").contains(estadoNormalizado)) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "El estado debe ser REVISADO, PENDIENTE o TODOS.");
    }
    return pedidoClient.listarRevisiones(estadoNormalizado);
  }

  @Override
  public ResumenRevisiones obtenerResumenRevisiones() {
    List<RevisionPedido> revisiones = listarRevisiones("TODOS");
    long revisados = revisiones.stream()
        .filter(RevisionPedido::revisado)
        .count();
    long totalPedidos = revisiones.size();
    BigDecimal porcentaje = totalPedidos == 0
        ? BigDecimal.ZERO
        : BigDecimal.valueOf(revisados)
            .multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(totalPedidos), 2, RoundingMode.HALF_UP);
    return new ResumenRevisiones(
        totalPedidos, revisados, totalPedidos - revisados, porcentaje);
  }

  private record ProductoKey(String codigo, String nombre) { }

  private static final class ProductoAcumulado {
    private long totalPedidos;
    private long totalUnidades;
    private BigDecimal importe = BigDecimal.ZERO;
  }
}
