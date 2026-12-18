package com.isil.edu.pe.pedidos.reportes.controller.dto;

import com.isil.edu.pe.pedidos.reportes.service.domain.RevisionPedido;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RevisionPedidoDto(
    long pedidoId,
    String cliente,
    String productoCodigo,
    BigDecimal total,
    boolean revisado,
    String observacion,
    LocalDateTime fechaRevision
) {

  public static RevisionPedidoDto from(RevisionPedido revision) {
    return new RevisionPedidoDto(
        revision.pedidoId(),
        revision.cliente(),
        revision.productoCodigo(),
        revision.total(),
        revision.revisado(),
        revision.observacion(),
        revision.fechaRevision());
  }
}
