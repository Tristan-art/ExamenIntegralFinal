package com.isil.edu.pe.spedidos.client.revision;

import com.isil.edu.pe.spedidos.client.revision.dto.CrearRevisionPedidoRequest;
import com.isil.edu.pe.spedidos.client.revision.dto.RevisionPedidoResponse;
import com.isil.edu.pe.spedidos.client.revision.dto.RevisionPedidoRegistradaResponse;
import com.isil.edu.pe.spedidos.client.revision.dto.ResumenRevisionesResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class PedidoRevisionRestClient implements PedidoRevisionClient {

    private final RestClient restClient;
    private final String gatewayBaseUrl;
    private final String reportesBaseUrl;

    public PedidoRevisionRestClient(
            @Qualifier("pedidoReporteHttpClient") RestClient restClient,
            @Value("${services.gateway.base-url}") String gatewayBaseUrl,
            @Value("${pedido-reportes.api.base-url}") String reportesBaseUrl) {
        this.restClient = restClient;
        this.gatewayBaseUrl = gatewayBaseUrl;
        this.reportesBaseUrl = reportesBaseUrl;
    }

    @Override
    public List<RevisionPedidoResponse> listarRevisiones(String estado) {
        try {
            List<RevisionPedidoResponse> response = restClient.get()
                    .uri(reportesBaseUrl + "/revisiones?estado={estado}", estado)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<RevisionPedidoResponse>>() { });
            if (response == null) {
                throw new PedidoSupervisionNoDisponibleException(
                        "El servicio de reportes devolvió una respuesta vacía.", null);
            }
            return response;
        } catch (RestClientResponseException | ResourceAccessException e) {
            throw noDisponible(e);
        }
    }

    @Override
    public ResumenRevisionesResponse obtenerResumen() {
        try {
            ResumenRevisionesResponse response = restClient.get()
                    .uri(reportesBaseUrl + "/estadisticas/revisiones")
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(ResumenRevisionesResponse.class);
            if (response == null) {
                throw new PedidoSupervisionNoDisponibleException(
                        "El servicio de reportes devolvió un resumen vacío.", null);
            }
            return response;
        } catch (RestClientResponseException | ResourceAccessException e) {
            throw noDisponible(e);
        }
    }

    @Override
    public RevisionPedidoRegistradaResponse registrarRevision(long pedidoId, String observacion) {
        try {
            RevisionPedidoRegistradaResponse response = restClient.post()
                    .uri(gatewayBaseUrl + "/api/v1/pedidos/{pedidoId}/revisiones", pedidoId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(new CrearRevisionPedidoRequest(observacion))
                    .retrieve()
                    .body(RevisionPedidoRegistradaResponse.class);
            if (response == null) {
                throw new PedidoSupervisionNoDisponibleException(
                        "El servicio de pedidos devolvió una respuesta vacía.", null);
            }
            return response;
        } catch (ResourceAccessException e) {
            throw noDisponible(e);
        }
    }

    private PedidoSupervisionNoDisponibleException noDisponible(Exception e) {
        return new PedidoSupervisionNoDisponibleException(
                "No se pudo conectar con el Gateway o los servicios de pedidos/reportes.", e);
    }
}
