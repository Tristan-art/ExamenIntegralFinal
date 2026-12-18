package com.isil.edu.pe.pedidos.reportes.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class PedidosHttpConfig {

  // Eureka debe usar la URL fija del registro, no resolver "localhost" como servicio.
  @Bean
  @Primary
  public RestClient.Builder restClientBuilder() {
    return RestClient.builder();
  }

  // Cliente hacia pedidos-service (lb://) con tiempos máximos configurables.
  // Si Pedidos no responde, Reportes devuelve 503 antes de que el Gateway corte a los 5 s.
  @Bean("pedidosRestClientBuilder")
  @LoadBalanced
  public RestClient.Builder pedidosRestClientBuilder(
      @Value("${pedidos.api.connect-timeout:1s}") Duration connectTimeout,
      @Value("${pedidos.api.read-timeout:3s}") Duration readTimeout) {
    return RestClient.builder().requestFactory(fabricaConTimeouts(connectTimeout, readTimeout));
  }

  // Conexión simple: intenta una sola dirección y respeta los dos límites de tiempo.
  public static ClientHttpRequestFactory fabricaConTimeouts(
      Duration connectTimeout, Duration readTimeout) {
    SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
    fabrica.setConnectTimeout(connectTimeout);
    fabrica.setReadTimeout(readTimeout);
    return fabrica;
  }
}
