package com.isil.pe.repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import com.isil.pe.entity.PedidoRevision;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Repositorio JDBC para operaciones relacionadas con pedidos.
 * Proporciona métodos para actualizar el precio unitario y recalcular el total de un pedido.
 */
@Repository
public class PedidoOperacionJdbcRepository {

  private final JdbcTemplate jdbcTemplate;

  public PedidoOperacionJdbcRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * Actualiza el precio unitario de un pedido específico.
   *
   * @param pedidoId          El ID del pedido a actualizar.
   * @param nuevoPrecioUnitario El nuevo precio unitario a establecer.
   * @return El número de filas afectadas por la actualización.
   */
  public int actualizarPrecioUnitario(long pedidoId, BigDecimal nuevoPrecioUnitario) {
    String sql = "UPDATE pedido SET precio_unitario = ? WHERE id = ?";
    return jdbcTemplate.update(sql, nuevoPrecioUnitario, pedidoId);
  }

  /**
   * Recalcula el total de un pedido específico basado en el precio unitario y la cantidad.
   *
   * @param pedidoId El ID del pedido a recalcular.
   * @return El número de filas afectadas por la actualización.
   */
  public int recalcularTotalPedido(long pedidoId) {
    String sql = "UPDATE pedido SET total = precio_unitario * cantidad WHERE id = ?";
    return jdbcTemplate.update(sql, pedidoId);
  }

  public Optional<PedidoEstado> buscarBloqueado(long pedidoId) {
    String sql = """
        SELECT precio_unitario, cantidad, total
        FROM pedido
        WHERE id = ?
        FOR UPDATE
        """;
    return jdbcTemplate.query(sql, (rs, rowNum) -> new PedidoEstado(
        rs.getBigDecimal("precio_unitario"),
        rs.getInt("cantidad"),
        rs.getBigDecimal("total")), pedidoId).stream().findFirst();
  }

  public long siguienteNumeroRevision(long pedidoId) {
    Long revision = jdbcTemplate.queryForObject(
        "SELECT COALESCE(MAX(numero_revision), 0) + 1 FROM pedido_revision_precio WHERE pedido_id = ?",
        Long.class,
        pedidoId);
    return revision == null ? 1 : revision;
  }

  public int registrarRevision(long pedidoId, long numeroRevision, PedidoEstado anterior,
      BigDecimal precioNuevo, BigDecimal totalNuevo) {
    return jdbcTemplate.update("""
        INSERT INTO pedido_revision_precio (
            pedido_id, numero_revision, precio_unitario_anterior,
            precio_unitario_nuevo, total_anterior, total_nuevo
        ) VALUES (?, ?, ?, ?, ?, ?)
        """, pedidoId, numeroRevision, anterior.precioUnitario(), precioNuevo,
        anterior.total(), totalNuevo);
  }

  public boolean existePedido(long pedidoId) {
    Integer count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido WHERE id = ?", Integer.class, pedidoId);
    return count != null && count > 0;
  }

  public List<PedidoRevision> listarRevisiones(long pedidoId) {
    return jdbcTemplate.query("""
        SELECT pedido_id, numero_revision, precio_unitario_anterior,
               precio_unitario_nuevo, total_anterior, total_nuevo, fecha
        FROM pedido_revision_precio
        WHERE pedido_id = ?
        ORDER BY numero_revision
        """, (rs, rowNum) -> new PedidoRevision(
            rs.getLong("pedido_id"),
            rs.getLong("numero_revision"),
            rs.getBigDecimal("precio_unitario_anterior"),
            rs.getBigDecimal("precio_unitario_nuevo"),
            rs.getBigDecimal("total_anterior"),
            rs.getBigDecimal("total_nuevo"),
            Optional.ofNullable(rs.getTimestamp("fecha"))
                .map(Timestamp::toLocalDateTime)
                .orElse(null)), pedidoId);
  }

  public record PedidoEstado(BigDecimal precioUnitario, int cantidad, BigDecimal total) { }

}
