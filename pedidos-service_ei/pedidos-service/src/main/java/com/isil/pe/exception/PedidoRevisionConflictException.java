package com.isil.pe.exception;

public class PedidoRevisionConflictException extends RuntimeException {

  public PedidoRevisionConflictException(long pedidoId) {
    super("El pedido " + pedidoId + " ya fue revisado.");
  }
}
