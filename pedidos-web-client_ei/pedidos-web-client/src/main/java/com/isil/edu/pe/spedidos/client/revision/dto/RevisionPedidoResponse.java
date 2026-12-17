package com.isil.edu.pe.spedidos.client.revision.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RevisionPedidoResponse(
        long pedidoId,
        String cliente,
        String productoCodigo,
        BigDecimal total,
        boolean revisado,
        String observacion,
        LocalDateTime fechaRevision
) { }
