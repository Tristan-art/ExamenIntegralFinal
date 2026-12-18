package com.isil.edu.pe.pedidos.reportes.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

@Configuration
public class PedidosHttpConfig {

  // Eureka debe usar la URL fija del registro, no resolver "localhost" como servicio.
  @Bean
  @Primary
  public RestClient.Builder restClientBuilder() {
    return RestClient.builder();
  }

  @Bean("pedidosRestClientBuilder")
  @LoadBalanced
  public RestClient.Builder pedidosRestClientBuilder() {
    return RestClient.builder();
  }
}
