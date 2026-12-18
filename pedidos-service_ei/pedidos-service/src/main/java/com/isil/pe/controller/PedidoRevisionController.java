package com.isil.pe.controller;

import com.isil.pe.controller.dto.CrearRevisionPedidoRequest;
import com.isil.pe.entity.RevisionPedido;
import com.isil.pe.entity.RevisionPedidoRegistrada;
import com.isil.pe.exception.PedidoException;
import com.isil.pe.service.PedidoRevisionService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoRevisionController {

  private final PedidoRevisionService service;

  public PedidoRevisionController(PedidoRevisionService service) {
    this.service = service;
  }

  @PostMapping("/{pedidoId}/revisiones")
  @ResponseStatus(HttpStatus.CREATED)
  public RevisionPedidoRegistrada registrar(
      @PathVariable long pedidoId,
      @RequestBody(required = false) CrearRevisionPedidoRequest request) {
    if (request == null) {
      throw new PedidoException("Debe enviar una observación.");
    }
    return service.registrar(pedidoId, request.observacion());
  }

  @GetMapping("/revisiones")
  public List<RevisionPedido> listar(
      @RequestParam(defaultValue = "TODOS") String estado) {
    return service.listar(estado);
  }
}
