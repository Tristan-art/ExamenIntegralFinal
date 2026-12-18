package com.isil.pe.entity;

import java.time.LocalDateTime;

public record RevisionPedidoRegistrada(
    long pedidoId,
    boolean revisado,
    String observacion,
    LocalDateTime fechaRevision
) { }
