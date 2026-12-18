package com.isil.edu.pe.pedidos.reportes.client;

import com.isil.edu.pe.pedidos.reportes.exception.PedidoServicioNoDisponibleException;
import com.isil.edu.pe.pedidos.reportes.service.domain.Pedido;
import com.isil.edu.pe.pedidos.reportes.service.domain.RevisionPedido;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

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
    return consultar("No fue posible consultar pedidos-service.", () -> restClient.get()
        .uri(baseUrl + "/internal/v1/pedidos")
        .retrieve()
        .body(new ParameterizedTypeReference<List<Pedido>>() { }));
  }

  @Override
  public List<Pedido> buscarPorCliente(String cliente) {
    return consultar("No fue posible consultar pedidos-service.", () -> restClient.get()
        .uri(baseUrl + "/internal/v1/pedidos?cliente={cliente}", cliente)
        .retrieve()
        .body(new ParameterizedTypeReference<List<Pedido>>() { }));
  }

  @Override
  public List<RevisionPedido> listarRevisiones(String estado) {
    return consultar("No fue posible consultar las revisiones en pedidos-service.", () -> restClient.get()
        .uri(baseUrl + "/api/v1/pedidos/revisiones?estado={estado}", estado)
        .retrieve()
        .body(new ParameterizedTypeReference<List<RevisionPedido>>() { }));
  }

  /**
   * Hace la llamada a Pedidos y convierte cualquier falla en "servicio no disponible" (503):
   * error HTTP, conexión rechazada o timeout (RestClientException), o Eureka sin instancias
   * de pedidos-service (el balanceador lanza IllegalStateException).
   */
  private <T> List<T> consultar(String mensaje, Supplier<List<T>> llamada) {
    List<T> resultado;
    try {
      resultado = llamada.get();
    } catch (RestClientException | IllegalStateException e) {
      throw new PedidoServicioNoDisponibleException(mensaje, e);
    }
    if (resultado == null) {
      throw new PedidoServicioNoDisponibleException("pedidos-service devolvió una respuesta vacía.");
    }
    return resultado;
  }
}
