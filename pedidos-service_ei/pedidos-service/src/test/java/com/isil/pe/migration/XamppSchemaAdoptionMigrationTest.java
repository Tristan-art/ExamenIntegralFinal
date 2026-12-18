package com.isil.pe.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class XamppSchemaAdoptionMigrationTest {

  @Test
  void adoptsLegacySchemaAndPreservesReviewRows() throws Exception {
    String database = "xampp_adoption_" + UUID.randomUUID().toString().replace("-", "");
    String url = "jdbc:h2:mem:" + database
        + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

    try (Connection connection = DriverManager.getConnection(url, "sa", "");
        Statement statement = connection.createStatement()) {
      statement.execute("""
          CREATE TABLE pedido (
              id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
              cliente VARCHAR(120) NOT NULL,
              producto_codigo VARCHAR(30) NOT NULL,
              producto_nombre VARCHAR(120) NOT NULL,
              precio_unitario DECIMAL(12, 2) NOT NULL,
              cantidad INT NOT NULL,
              total DECIMAL(12, 2) NOT NULL,
              fecha TIMESTAMP NOT NULL,
              revisado BOOLEAN NOT NULL DEFAULT FALSE,
              estado_revision VARCHAR(20)
          )
          """);
      statement.execute("""
          CREATE TABLE pedido_revision (
              id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
              fecha_revision TIMESTAMP NOT NULL,
              revisado_por VARCHAR(100) NOT NULL,
              pedido_id BIGINT NOT NULL UNIQUE,
              observacion VARCHAR(500) NOT NULL
          )
          """);
      statement.execute("""
          INSERT INTO pedido (
              cliente, producto_codigo, producto_nombre, precio_unitario,
              cantidad, total, fecha, revisado, estado_revision
          ) VALUES (
              'Cliente de prueba', 'TST-001', 'Producto de prueba',
              10.00, 1, 10.00, CURRENT_TIMESTAMP, FALSE, 'PENDIENTE'
          )
          """);
      statement.execute("""
          INSERT INTO pedido_revision (fecha_revision, revisado_por, pedido_id, observacion)
          VALUES (CURRENT_TIMESTAMP, 'operador de prueba', 1, 'Revisión existente')
          """);
    }

    Flyway flyway = Flyway.configure()
        .dataSource(url, "sa", "")
        .baselineOnMigrate(true)
        .baselineVersion("2")
        .load();
    assertEquals(3, flyway.migrate().migrationsExecuted);

    try (Connection connection = DriverManager.getConnection(url, "sa", "");
        Statement statement = connection.createStatement()) {
      assertEquals(1, count(statement, """
          SELECT COUNT(*) FROM pedido_revision
          WHERE pedido_id = 1 AND observacion = 'Revisión existente' AND id > 0
          """));
      assertEquals(1, count(statement, "SELECT COUNT(*) FROM pedido_revision_legacy"));
      assertEquals(1, count(statement, "SELECT COUNT(*) FROM revision_pedido_legacy"));
      assertEquals(0, count(statement, "SELECT COUNT(*) FROM pedido_revision_precio"));
      assertEquals(1, count(statement, """
          SELECT COUNT(*) FROM pedido WHERE id = 1 AND revisado = TRUE
          """));
      assertEquals(1, count(statement, """
          SELECT COUNT(*) FROM flyway_schema_history
          WHERE version = '2' AND type = 'BASELINE' AND success = TRUE
          """));
      assertTrue(hasColumn(connection, "pedido_revision_precio", "numero_revision"));
      assertTrue(hasColumn(connection, "pedido_revision", "id"));
      assertTrue(hasRevisionForeignKey(connection));
    }
  }

  private int count(Statement statement, String sql) throws Exception {
    try (ResultSet result = statement.executeQuery(sql)) {
      result.next();
      return result.getInt(1);
    }
  }

  private boolean hasColumn(Connection connection, String table, String column)
      throws Exception {
    try (ResultSet columns = connection.getMetaData().getColumns(
        connection.getCatalog(), null, table, column)) {
      return columns.next();
    }
  }

  private boolean hasRevisionForeignKey(Connection connection) throws Exception {
    try (ResultSet keys = connection.getMetaData().getImportedKeys(
        connection.getCatalog(), null, "pedido_revision")) {
      while (keys.next()) {
        if ("pedido_id".equalsIgnoreCase(keys.getString("FKCOLUMN_NAME"))
            && "pedido".equalsIgnoreCase(keys.getString("PKTABLE_NAME"))
            && "id".equalsIgnoreCase(keys.getString("PKCOLUMN_NAME"))) {
          return true;
        }
      }
      return false;
    }
  }
}
