package com.isil.pe.controller;

import com.isil.pe.exception.PedidoException;
import com.isil.pe.exception.PedidoNoEncontradoException;
import com.isil.pe.exception.PedidoRevisionConflictException;
import com.isil.pe.inventario.InventarioNoDisponibleException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class PedidoApiAdvice {

  @ExceptionHandler(PedidoException.class)
  ProblemDetail negocio(PedidoException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
  }

  @ExceptionHandler(PedidoNoEncontradoException.class)
  ProblemDetail pedidoNoEncontrado(PedidoNoEncontradoException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
  }

  @ExceptionHandler(PedidoRevisionConflictException.class)
  ProblemDetail pedidoYaRevisado(PedidoRevisionConflictException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
  }

  @ExceptionHandler(InventarioNoDisponibleException.class)
  ProblemDetail inventario(InventarioNoDisponibleException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
        "Inventario no disponible; si se inició una reserva, comprobar su resultado antes de repetir.");
  }

}
