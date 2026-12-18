package com.isil.pe.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PedidoRevision(
    long pedidoId,
    long numeroRevision,
    BigDecimal precioUnitarioAnterior,
    BigDecimal precioUnitarioNuevo,
    BigDecimal totalAnterior,
    BigDecimal totalNuevo,
    LocalDateTime fecha
) { }
