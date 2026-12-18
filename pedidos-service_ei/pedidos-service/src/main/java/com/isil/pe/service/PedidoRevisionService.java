package com.isil.pe.service;

import com.isil.pe.entity.RevisionPedido;
import com.isil.pe.entity.RevisionPedidoRegistrada;
import com.isil.pe.exception.PedidoException;
import com.isil.pe.exception.PedidoNoEncontradoException;
import com.isil.pe.exception.PedidoRevisionConflictException;
import com.isil.pe.repository.PedidoRevisionRepository;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoRevisionService {

  private static final int OBSERVACION_MAXIMA = 500;

  private final PedidoRevisionRepository repository;

  public PedidoRevisionService(PedidoRevisionRepository repository) {
    this.repository = repository;
  }

  @Transactional
  public RevisionPedidoRegistrada registrar(long pedidoId, String observacion) {
    validar(pedidoId, observacion);

    boolean revisado = repository.bloquearYConsultarEstado(pedidoId)
        .orElseThrow(() -> new PedidoNoEncontradoException(pedidoId));
    if (revisado) {
      throw new PedidoRevisionConflictException(pedidoId);
    }

    String observacionNormalizada = observacion.trim();
    LocalDateTime fechaRevision = LocalDateTime.now();
    if (repository.marcarRevisado(pedidoId) != 1) {
      throw new PedidoRevisionConflictException(pedidoId);
    }
    if (repository.guardar(pedidoId, observacionNormalizada, Timestamp.valueOf(fechaRevision)) != 1) {
      throw new PedidoRevisionConflictException(pedidoId);
    }
    return new RevisionPedidoRegistrada(
        pedidoId, true, observacionNormalizada, fechaRevision);
  }

  @Transactional(readOnly = true)
  public List<RevisionPedido> listar(String estado) {
    return repository.listar(estadoABoolean(estado));
  }

  private void validar(long pedidoId, String observacion) {
    if (pedidoId <= 0) {
      throw new PedidoException("El ID del pedido debe ser mayor que cero.");
    }
    if (observacion == null || observacion.isBlank()) {
      throw new PedidoException("La observación es obligatoria.");
    }
    if (observacion.trim().length() > OBSERVACION_MAXIMA) {
      throw new PedidoException("La observación excede 500 caracteres.");
    }
  }

  private Boolean estadoABoolean(String estado) {
    if (estado == null || estado.isBlank() || "TODOS".equalsIgnoreCase(estado.trim())) {
      return null;
    }
    return switch (estado.trim().toUpperCase(Locale.ROOT)) {
      case "REVISADO" -> true;
      case "PENDIENTE" -> false;
      default -> throw new PedidoException("El estado debe ser REVISADO, PENDIENTE o TODOS.");
    };
  }
}
