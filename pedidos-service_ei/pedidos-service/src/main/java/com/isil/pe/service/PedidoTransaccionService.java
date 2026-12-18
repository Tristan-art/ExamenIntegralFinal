package com.isil.pe.service;

import com.isil.pe.exception.PedidoException;
import com.isil.pe.exception.PedidoNoEncontradoException;
import com.isil.pe.entity.PedidoRevision;
import com.isil.pe.repository.PedidoOperacionJdbcRepository;
import com.isil.pe.repository.PedidoOperacionJdbcRepository.PedidoEstado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Servicio para manejar transacciones relacionadas con pedidos.
 * Proporciona métodos para actualizar el precio unitario y recalcular el total de un
 * pedido dentro de una transacción.
 */
@Service
public class PedidoTransaccionService {

  private final PedidoOperacionJdbcRepository pedidoOperacionJdbcRepository;
  private final TransactionTemplate transactionTemplate;

  public PedidoTransaccionService(PedidoOperacionJdbcRepository pedidoOperacionJdbcRepository,
    TransactionTemplate transactionTemplate) {
    this.pedidoOperacionJdbcRepository = pedidoOperacionJdbcRepository;
    this.transactionTemplate = transactionTemplate;
  }

  /**
   * Actualiza el precio unitario de un pedido y recalcula su total dentro de una transacción.
   *
   * @param pedidoId          El ID del pedido a actualizar.
   * @param nuevoPrecioUnitario El nuevo precio unitario a establecer.
   * @throws PedidoException Si ocurre algún error durante la actualización o recalculación.
   */
  @Transactional
  public void actualizarPrecioUnitarioYrecalcularTotal(long pedidoId, BigDecimal nuevoPrecioUnitario) {
    validarEntrada(pedidoId, nuevoPrecioUnitario);
    if (!actualizarEnTransaccion(pedidoId, nuevoPrecioUnitario)) {
      throw new PedidoNoEncontradoException(pedidoId);
    }
  }

  /**
   * Actualiza el precio unitario de un pedido y recalcula su total dentro de una transacción programática.
   *
   * @param pedidoId          El ID del pedido a actualizar.
   * @param nuevoPrecioUnitario El nuevo precio unitario a establecer.
   * @return true si la operación fue exitosa, false en caso contrario.
   */
  public boolean actualizarPrecioUnitarioYrecalcularTotalProgramatico(long pedidoId, BigDecimal nuevoPrecioUnitario) {
    validarEntrada(pedidoId, nuevoPrecioUnitario);

    Boolean resultado = transactionTemplate.execute(status -> {
      if (!actualizarEnTransaccion(pedidoId, nuevoPrecioUnitario)) {
        status.setRollbackOnly();
        return false;
      }
      return true;
    });

    return Boolean.TRUE.equals(resultado);
  }

  @Transactional(readOnly = true)
  public List<PedidoRevision> obtenerRevisiones(long pedidoId) {
    if (pedidoId <= 0) {
      throw new PedidoException("El ID del pedido debe ser mayor que cero.");
    }
    if (!pedidoOperacionJdbcRepository.existePedido(pedidoId)) {
      throw new PedidoNoEncontradoException(pedidoId);
    }
    return pedidoOperacionJdbcRepository.listarRevisiones(pedidoId);
  }

  private boolean actualizarEnTransaccion(long pedidoId, BigDecimal nuevoPrecioUnitario) {
    PedidoEstado anterior = pedidoOperacionJdbcRepository.buscarBloqueado(pedidoId).orElse(null);
    if (anterior == null) {
      return false;
    }

    if (anterior.precioUnitario().compareTo(nuevoPrecioUnitario) == 0) {
      return true;
    }

    long numeroRevision = pedidoOperacionJdbcRepository.siguienteNumeroRevision(pedidoId);
    BigDecimal totalNuevo = nuevoPrecioUnitario.multiply(BigDecimal.valueOf(anterior.cantidad()))
        .setScale(2, RoundingMode.UNNECESSARY);

    pedidoOperacionJdbcRepository.actualizarPrecioUnitario(pedidoId, nuevoPrecioUnitario);
    pedidoOperacionJdbcRepository.recalcularTotalPedido(pedidoId);
    if (pedidoOperacionJdbcRepository.registrarRevision(
        pedidoId, numeroRevision, anterior, nuevoPrecioUnitario, totalNuevo) != 1) {
      throw new IllegalStateException("No se pudo registrar la revisión del pedido.");
    }
    return true;
  }

  /**
   * Valida los parámetros de entrada para la actualización del precio unitario.
   *
   * @param pedidoId          El ID del pedido a actualizar.
   * @param nuevoPrecioUnitario El nuevo precio unitario a establecer.
   * @throws PedidoException si el ID o el precio unitario son inválidos.
   */
  private void validarEntrada(long pedidoId, BigDecimal nuevoPrecioUnitario) {
    if (pedidoId <= 0) {
      throw new PedidoException("El ID del pedido debe ser mayor que cero.");
    }
    if (nuevoPrecioUnitario == null || nuevoPrecioUnitario.signum() <= 0) {
      throw new PedidoException("El precio unitario debe ser mayor que cero.");
    }
    try {
      if (nuevoPrecioUnitario.setScale(2, RoundingMode.UNNECESSARY).precision() > 12) {
        throw new PedidoException("El precio unitario excede el máximo permitido.");
      }
    } catch (ArithmeticException e) {
      throw new PedidoException("El precio unitario admite como máximo dos decimales.", e);
    }
  }

}
