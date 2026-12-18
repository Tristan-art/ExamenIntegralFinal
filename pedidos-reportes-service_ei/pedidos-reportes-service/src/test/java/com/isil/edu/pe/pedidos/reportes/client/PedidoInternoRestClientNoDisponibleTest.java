package com.isil.edu.pe.pedidos.reportes.client;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.isil.edu.pe.pedidos.reportes.config.PedidosHttpConfig;
import com.isil.edu.pe.pedidos.reportes.exception.PedidoServicioNoDisponibleException;
import java.net.ServerSocket;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Si Pedidos no está disponible, el cliente debe terminar en 503 (PedidoServicioNoDisponibleException). */
class PedidoInternoRestClientNoDisponibleTest {

  @Test
  void respondeNoDisponibleSiPedidosAceptaLaConexionPeroNoContesta() throws Exception {
    // Servidor "mudo": acepta la conexión TCP pero nunca envía respuesta.
    try (ServerSocket servidorMudo = new ServerSocket(0)) {
      RestClient.Builder builder = RestClient.builder().requestFactory(
          PedidosHttpConfig.fabricaConTimeouts(Duration.ofMillis(500), Duration.ofMillis(500)));
      PedidoInternoRestClient client = new PedidoInternoRestClient(
          builder, "http://127.0.0.1:" + servidorMudo.getLocalPort());

      // Sin read-timeout esta llamada quedaría esperando para siempre.
      assertTimeoutPreemptively(Duration.ofSeconds(3), () ->
          assertThrows(PedidoServicioNoDisponibleException.class,
              () -> client.listarRevisiones("TODOS")));
    }
  }

  @Test
  void respondeNoDisponibleSiEurekaYaNoTieneInstanciasDePedidos() {
    // Así responde el balanceador (@LoadBalanced) cuando Eureka ya no lista pedidos-service.
    RestClient.Builder builder = RestClient.builder().requestInterceptor((request, body, execution) -> {
      throw new IllegalStateException("No instances available for pedidos-service");
    });
    PedidoInternoRestClient client = new PedidoInternoRestClient(builder, "http://pedidos-service");

    assertThrows(PedidoServicioNoDisponibleException.class, () -> client.listarRevisiones("TODOS"));
    assertThrows(PedidoServicioNoDisponibleException.class, client::listarPedidos);
  }
}
