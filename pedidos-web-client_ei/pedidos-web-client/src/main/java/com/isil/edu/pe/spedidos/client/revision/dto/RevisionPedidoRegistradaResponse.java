package com.isil.edu.pe.spedidos.client.revision.dto;

import java.time.LocalDateTime;

public record RevisionPedidoRegistradaResponse(
        long pedidoId,
        boolean revisado,
        String observacion,
        LocalDateTime fechaRevision
) { }
