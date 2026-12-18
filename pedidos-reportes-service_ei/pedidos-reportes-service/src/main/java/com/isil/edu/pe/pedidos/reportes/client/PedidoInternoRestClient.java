package com.isil.edu.pe.pedidos.reportes.client;

import com.isil.edu.pe.pedidos.reportes.exception.PedidoServicioNoDisponibleException;
import com.isil.edu.pe.pedidos.reportes.service.domain.Pedido;
import com.isil.edu.pe.pedidos.reportes.service.domain.RevisionPedido;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class PedidoInternoRestClient implements PedidoInternoClient {

  private final RestClient restClient;
  private final String baseUrl;

  public PedidoInternoRestClient(
      @Qualifier("pedidosRestClientBuilder") RestClient.Builder builder,
      @Value("${pedidos.api.base-url}") String baseUrl) {
    this.restClient = builder.build();
    this.baseUrl = baseUrl;
  }

  @Override
  public List<Pedido> listarPedidos() {
    return consultar("/internal/v1/pedidos");
  }

  @Override
  public List<Pedido> buscarPorCliente(String cliente) {
    try {
      List<Pedido> pedidos = restClient.get()
          .uri(baseUrl + "/internal/v1/pedidos?cliente={cliente}", cliente)
          .retrieve()
          .body(new ParameterizedTypeReference<>() { });
      if (pedidos == null) {
        throw new PedidoServicioNoDisponibleException(
            "pedidos-service devolvió una respuesta vacía.");
      }
      return pedidos;
    } catch (RestClientResponseException | ResourceAccessException e) {
      throw new PedidoServicioNoDisponibleException(
          "No fue posible consultar pedidos-service.", e);
    }
  }

  @Override
  public List<RevisionPedido> listarRevisiones(String estado) {
    try {
      List<RevisionPedido> revisiones = restClient.get()
          .uri(baseUrl + "/api/v1/pedidos/revisiones?estado={estado}", estado)
          .retrieve()
          .body(new ParameterizedTypeReference<>() { });
      if (revisiones == null) {
        throw new PedidoServicioNoDisponibleException(
            "pedidos-service devolvió una respuesta vacía.");
      }
      return revisiones;
    } catch (RestClientResponseException | ResourceAccessException e) {
      throw new PedidoServicioNoDisponibleException(
          "No fue posible consultar las revisiones en pedidos-service.", e);
    }
  }

  private List<Pedido> consultar(String uri) {
    try {
      List<Pedido> pedidos = restClient.get()
          .uri(baseUrl + uri)
          .retrieve()
          .body(new ParameterizedTypeReference<>() { });
      if (pedidos == null) {
        throw new PedidoServicioNoDisponibleException(
            "pedidos-service devolvió una respuesta vacía.");
      }
      return pedidos;
    } catch (RestClientResponseException | ResourceAccessException e) {
      throw new PedidoServicioNoDisponibleException(
          "No fue posible consultar pedidos-service.", e);
    }
  }
}
