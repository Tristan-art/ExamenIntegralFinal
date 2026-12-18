package com.isil.edu.pe.pedidos.reportes.client;

import com.isil.edu.pe.pedidos.reportes.service.domain.Pedido;
import com.isil.edu.pe.pedidos.reportes.service.domain.RevisionPedido;
import java.util.List;

public interface PedidoInternoClient {

  List<Pedido> listarPedidos();

  List<Pedido> buscarPorCliente(String cliente);

  List<RevisionPedido> listarRevisiones(String estado);
}
