package com.isil.pe.controller;

import com.isil.pe.controller.dto.ActualizarPrecioRequest;
import com.isil.pe.exception.PedidoException;
import com.isil.pe.service.PedidoTransaccionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoTransaccionController {

  private final PedidoTransaccionService service;

  public PedidoTransaccionController(PedidoTransaccionService service) {
    this.service = service;
  }

  @PutMapping("/{pedidoId}/precio")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void actualizarPrecio(
      @PathVariable long pedidoId,
      @RequestBody ActualizarPrecioRequest request) {
    if (request == null) {
      throw new PedidoException("Debe enviar un precio unitario.");
    }
    service.actualizarPrecioUnitarioYrecalcularTotal(pedidoId, request.precioUnitario());
  }
}
