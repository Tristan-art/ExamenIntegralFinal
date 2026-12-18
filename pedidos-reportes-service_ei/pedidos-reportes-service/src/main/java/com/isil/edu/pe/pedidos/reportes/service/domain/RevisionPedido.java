package com.isil.edu.pe.pedidos.reportes.service.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RevisionPedido(
    long pedidoId,
    String cliente,
    String productoCodigo,
    BigDecimal total,
    boolean revisado,
    String observacion,
    LocalDateTime fechaRevision
) { }
