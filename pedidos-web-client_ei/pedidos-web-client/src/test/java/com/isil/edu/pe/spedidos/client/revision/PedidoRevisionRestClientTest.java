package com.isil.edu.pe.spedidos.client.revision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PedidoRevisionRestClientTest {

    @Test
    void registraLaRevisionATravesDelGateway() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        PedidoRevisionRestClient client = new PedidoRevisionRestClient(
                builder.build(), "http://localhost:18080", "http://localhost:18080/api/v1/reportes");
        server.expect(requestTo("http://localhost:18080/api/v1/pedidos/42/revisiones"))
                .andExpect(method(POST))
                .andExpect(content().json("{\"observacion\":\"Revisión aprobada\"}"))
                .andRespond(withSuccess("""
            {
              "pedidoId": 42,
              "revisado": true,
              "observacion": "Revisión aprobada",
              "fechaRevision": "2026-12-13T10:00:00"
            }
            """, APPLICATION_JSON));

        var revision = client.registrarRevision(42, "Revisión aprobada");

        assertEquals(42, revision.pedidoId());
        assertEquals(true, revision.revisado());
        assertEquals("Revisión aprobada", revision.observacion());
        server.verify();
    }
}
