package com.isil.edu.pe.spedidos.client.revision;

import com.isil.edu.pe.spedidos.client.revision.dto.RevisionPedidoResponse;
import com.isil.edu.pe.spedidos.client.revision.dto.RevisionPedidoRegistradaResponse;
import com.isil.edu.pe.spedidos.client.revision.dto.ResumenRevisionesResponse;
import java.util.List;

public interface PedidoRevisionClient {

    List<RevisionPedidoResponse> listarRevisiones(String estado);

    ResumenRevisionesResponse obtenerResumen();

    RevisionPedidoRegistradaResponse registrarRevision(long pedidoId, String observacion);
}
