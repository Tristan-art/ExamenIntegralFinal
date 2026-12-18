package com.isil.pe.repository;

import com.isil.pe.entity.RevisionPedido;
import com.isil.pe.entity.RevisionPedidoRegistrada;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PedidoRevisionRepository {

  private final JdbcTemplate jdbcTemplate;

  public PedidoRevisionRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public Optional<Boolean> bloquearYConsultarEstado(long pedidoId) {
    return jdbcTemplate.query(
        "SELECT revisado FROM pedido WHERE id = ? FOR UPDATE",
        (rs, rowNum) -> rs.getBoolean("revisado"),
        pedidoId).stream().findFirst();
  }

  public int guardar(long pedidoId, String observacion, Timestamp fechaRevision) {
    return jdbcTemplate.update("""
        INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision)
        VALUES (?, ?, ?)
        """, pedidoId, observacion, fechaRevision);
  }

  public int marcarRevisado(long pedidoId) {
    return jdbcTemplate.update(
        "UPDATE pedido SET revisado = TRUE WHERE id = ? AND revisado = FALSE",
        pedidoId);
  }

  public List<RevisionPedido> listar(Boolean revisado) {
    String filtro = revisado == null ? "" : "WHERE p.revisado = ?";
    String sql = """
        SELECT p.id AS pedido_id, p.cliente, p.producto_codigo, p.total, p.revisado,
               r.observacion, r.fecha_revision
        FROM pedido p
        LEFT JOIN pedido_revision r ON r.pedido_id = p.id
        %s
        ORDER BY p.id
        """.formatted(filtro);
    if (revisado == null) {
      return jdbcTemplate.query(sql, this::mapearRevision);
    }
    return jdbcTemplate.query(sql, this::mapearRevision, revisado);
  }

  private RevisionPedido mapearRevision(java.sql.ResultSet rs, int rowNum)
      throws java.sql.SQLException {
    Timestamp fecha = rs.getTimestamp("fecha_revision");
    return new RevisionPedido(
        rs.getLong("pedido_id"),
        rs.getString("cliente"),
        rs.getString("producto_codigo"),
        rs.getBigDecimal("total"),
        rs.getBoolean("revisado"),
        rs.getString("observacion"),
        fecha == null ? null : fecha.toLocalDateTime());
  }
}
