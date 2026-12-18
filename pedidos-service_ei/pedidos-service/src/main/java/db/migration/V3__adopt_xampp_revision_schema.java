package db.migration;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V3__adopt_xampp_revision_schema extends BaseJavaMigration {

  @Override
  public void migrate(Context context) throws Exception {
    Connection connection = context.getConnection();
    Map<String, Set<String>> columnsByTable = readColumns(connection);
    ensurePedidoWithRevisado(connection, columnsByTable.get("pedido"));
    Set<String> priceColumns = columnsByTable.get("pedido_revision");
    boolean legacyReviews = false;

    if (priceColumns != null) {
      if (priceColumns.contains("numero_revision")) {
        if (columnsByTable.containsKey("pedido_revision_precio")) {
          throw new FlywayException(
              "Both pedido_revision and pedido_revision_precio exist; refusing to merge price history automatically.");
        }
        execute(connection, "ALTER TABLE pedido_revision RENAME TO pedido_revision_precio");
      } else if (priceColumns.containsAll(
          Set.of("pedido_id", "observacion", "fecha_revision"))) {
        legacyReviews = true;
      } else {
        throw new FlywayException(
            "Unrecognized pedido_revision schema; no tables or rows were changed.");
      }
    }

    execute(connection, """
        CREATE TABLE IF NOT EXISTS pedido_revision_precio (
            pedido_id BIGINT NOT NULL,
            numero_revision BIGINT NOT NULL,
            precio_unitario_anterior DECIMAL(12, 2) NOT NULL,
            precio_unitario_nuevo DECIMAL(12, 2) NOT NULL,
            total_anterior DECIMAL(12, 2) NOT NULL,
            total_nuevo DECIMAL(12, 2) NOT NULL,
            fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
            PRIMARY KEY (pedido_id, numero_revision)
        )
        """);
    execute(connection, """
        CREATE TABLE IF NOT EXISTS revision_pedido (
            pedido_id BIGINT NOT NULL PRIMARY KEY,
            observacion VARCHAR(500) NOT NULL,
            fecha_revision TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        )
        """);

    if (legacyReviews) {
      execute(connection, """
          INSERT INTO revision_pedido (pedido_id, observacion, fecha_revision)
          SELECT anterior.pedido_id, anterior.observacion, anterior.fecha_revision
          FROM pedido_revision anterior
          WHERE NOT EXISTS (
              SELECT 1
              FROM revision_pedido actual
              WHERE actual.pedido_id = anterior.pedido_id
          )
          """);
    }
  }

  /**
   * Con baseline-version=2 una base existente se salta V2. En la base del laboratorio S15
   * la tabla pedido no tiene "revisado", así que aquí se completa lo que hacía V2.
   */
  private void ensurePedidoWithRevisado(Connection connection, Set<String> pedidoColumns)
      throws SQLException {
    if (pedidoColumns == null) {
      execute(connection, """
          CREATE TABLE pedido (
              id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
              cliente VARCHAR(120) NOT NULL,
              producto_codigo VARCHAR(30) NOT NULL,
              producto_nombre VARCHAR(120) NOT NULL,
              precio_unitario DECIMAL(12, 2) NOT NULL,
              cantidad INT NOT NULL,
              total DECIMAL(12, 2) NOT NULL,
              fecha TIMESTAMP NOT NULL,
              revisado BOOLEAN NOT NULL DEFAULT FALSE
          )
          """);
    } else if (!pedidoColumns.contains("revisado")) {
      execute(connection, "ALTER TABLE pedido ADD COLUMN revisado BOOLEAN NOT NULL DEFAULT FALSE");
    }
  }

  private Map<String, Set<String>> readColumns(Connection connection) throws SQLException {
    DatabaseMetaData metadata = connection.getMetaData();
    List<String> tableNames = new ArrayList<>();
    try (ResultSet tables = metadata.getTables(
        connection.getCatalog(), null, "%", new String[] {"TABLE"})) {
      while (tables.next()) {
        tableNames.add(tables.getString("TABLE_NAME"));
      }
    }

    Map<String, Set<String>> columnsByTable = new HashMap<>();
    for (String tableName : tableNames) {
      Set<String> columns = new HashSet<>();
      try (ResultSet tableColumns = metadata.getColumns(
          connection.getCatalog(), null, tableName, "%")) {
        while (tableColumns.next()) {
          columns.add(tableColumns.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
        }
      }
      columnsByTable.put(tableName.toLowerCase(Locale.ROOT), columns);
    }
    return columnsByTable;
  }

  private void execute(Connection connection, String sql) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }
}
