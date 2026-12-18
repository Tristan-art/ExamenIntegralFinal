package com.isil.edu.pe.pedidos.reportes.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PedidoInternoRestClientTest {

  @Test
  void consultaPedidosPorHttpYMapeaRevisionesPendientesYRegistradas() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    PedidoInternoRestClient client = new PedidoInternoRestClient(builder, "http://localhost:8085");
    server.expect(requestTo(
            "http://localhost:8085/api/v1/pedidos/revisiones?estado=TODOS"))
        .andExpect(method(GET))
        .andRespond(withSuccess("""
            [
              {
                "pedidoId": 42,
                "cliente": "Ana Torres",
                "productoCodigo": "TEC-001",
                "total": 100.00,
                "revisado": true,
                "observacion": "Validado",
                "fechaRevision": "2026-12-13T10:00:00"
              },
              {
                "pedidoId": 43,
                "cliente": "Luis Perez",
                "productoCodigo": "MOU-001",
                "total": 50.00,
                "revisado": false,
                "observacion": null,
                "fechaRevision": null
              }
            ]
            """, APPLICATION_JSON));

    var revisiones = client.listarRevisiones("TODOS");

    assertEquals(2, revisiones.size());
    assertEquals("Ana Torres", revisiones.getFirst().cliente());
    assertEquals(0, new BigDecimal("100.00").compareTo(revisiones.getFirst().total()));
    assertTrue(revisiones.getFirst().revisado());
    assertEquals("Validado", revisiones.getFirst().observacion());
    assertFalse(revisiones.get(1).revisado());
    assertNull(revisiones.get(1).observacion());
    assertNull(revisiones.get(1).fechaRevision());
    server.verify();
  }
}
