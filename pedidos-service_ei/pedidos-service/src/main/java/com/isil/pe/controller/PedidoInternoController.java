package com.isil.pe.controller;

import com.isil.pe.controller.dto.PedidoDto;
import com.isil.pe.entity.PedidoRevision;
import com.isil.pe.service.PedidoService;
import com.isil.pe.service.PedidoTransaccionService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/pedidos")
public class PedidoInternoController {

  private final PedidoService pedidoService;
  private final PedidoTransaccionService transaccionService;

  public PedidoInternoController(
      PedidoService pedidoService,
      PedidoTransaccionService transaccionService) {
    this.pedidoService = pedidoService;
    this.transaccionService = transaccionService;
  }

  @GetMapping
  public List<PedidoDto> listar(@RequestParam(required = false) String cliente) {
    var pedidos = cliente == null || cliente.isBlank()
        ? pedidoService.listarPedidos()
        : pedidoService.buscarPorCliente(cliente);
    return pedidos.stream().map(PedidoDto::from).toList();
  }

  @GetMapping("/{pedidoId}/revisiones")
  public List<PedidoRevision> listarRevisiones(@PathVariable long pedidoId) {
    return transaccionService.obtenerRevisiones(pedidoId);
  }
}
