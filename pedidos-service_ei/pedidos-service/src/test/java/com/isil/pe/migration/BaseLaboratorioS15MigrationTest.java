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

/**
 * Base pedidosdb como la del laboratorio S15: la tabla pedido existe, pero todavía
 * no tiene la columna revisado. Flyway la toma como línea base 2 y debe completarla.
 */
class BaseLaboratorioS15MigrationTest {

  @Test
  void migraUnaBaseS15SinColumnaRevisadoYConservaLosPedidos() throws Exception {
    String url = "jdbc:h2:mem:s15_" + UUID.randomUUID().toString().replace("-", "")
        + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

    try (Connection connection = DriverManager.getConnection(url, "sa", "");
        Statement statement = connection.createStatement()) {
      statement.execute("""
          CREATE TABLE pedido (
              id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
              cantidad INT NOT NULL,
              cliente VARCHAR(120) NOT NULL,
              fecha TIMESTAMP NOT NULL,
              precio_unitario DECIMAL(12, 2) NOT NULL,
              producto_codigo VARCHAR(30) NOT NULL,
              producto_nombre VARCHAR(120) NOT NULL,
              total DECIMAL(12, 2) NOT NULL
          )
          """);
      statement.execute("""
          INSERT INTO pedido (cantidad, cliente, fecha, precio_unitario,
              producto_codigo, producto_nombre, total)
          VALUES (1, 'Ana Torres', CURRENT_TIMESTAMP, 120.00, 'TEC-001', 'Teclado', 120.00)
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
      assertTrue(hasColumn(connection, "pedido", "revisado"));
      assertEquals(1, count(statement,
          "SELECT COUNT(*) FROM pedido WHERE cliente = 'Ana Torres' AND revisado = FALSE"));
      assertEquals(0, count(statement, "SELECT COUNT(*) FROM pedido_revision"));
      assertTrue(hasColumn(connection, "pedido_revision", "id"));
      assertTrue(hasColumn(connection, "pedido_revision_precio", "numero_revision"));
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
}
