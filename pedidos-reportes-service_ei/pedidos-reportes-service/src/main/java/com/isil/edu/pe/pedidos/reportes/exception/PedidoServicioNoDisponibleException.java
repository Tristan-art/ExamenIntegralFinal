package com.isil.edu.pe.pedidos.reportes.exception;

public class PedidoServicioNoDisponibleException extends RuntimeException {

  public PedidoServicioNoDisponibleException(String message) {
    super(message);
  }

  public PedidoServicioNoDisponibleException(String message, Throwable cause) {
    super(message, cause);
  }
}
