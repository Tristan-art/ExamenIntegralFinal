package db.migration;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V5__canonical_pedido_revision_table extends BaseJavaMigration {

  private static final String LEGACY_REVIEW_TABLE = "pedido_revision_legacy";
  private static final String LEGACY_CURRENT_TABLE = "revision_pedido_legacy";
  private static final String NEW_TABLE = "pedido_revision_ei_new";

  @Override
  public void migrate(Context context) throws Exception {
    Connection connection = context.getConnection();
    Map<String, Set<String>> columnsByTable = readColumns(connection);

    Set<String> oldReviewColumns = columnsByTable.get("pedido_revision");
    boolean legacyReviewTable = oldReviewColumns != null;
    if (oldReviewColumns != null) {
      if (!oldReviewColumns.containsAll(Set.of("pedido_id", "observacion", "fecha_revision"))) {
        throw new FlywayException(
            "Unexpected pedido_revision schema after V4; refusing to rename or replace it.");
      }
      requireTableAvailable(columnsByTable, LEGACY_REVIEW_TABLE);
    }

    requireTableAvailable(columnsByTable, LEGACY_CURRENT_TABLE);
    requireTableAvailable(columnsByTable, NEW_TABLE);
    if (!columnsByTable.containsKey("revision_pedido")) {
      throw new FlywayException("Expected revision_pedido after V4; no data was changed.");
    }
    ensureNoOrphanRows(connection, "revision_pedido");
    if (legacyReviewTable) {
      ensureNoOrphanRows(connection, "pedido_revision");
    }

    if (legacyReviewTable) {
      execute(connection, "ALTER TABLE pedido_revision RENAME TO " + LEGACY_REVIEW_TABLE);
    }
    execute(connection, """
        CREATE TABLE pedido_revision_ei_new (
            id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
            pedido_id BIGINT NOT NULL UNIQUE,
            observacion VARCHAR(500) NOT NULL,
            fecha_revision TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
            CONSTRAINT fk_pedido_revision_ei_canonical
                FOREIGN KEY (pedido_id) REFERENCES pedido (id)
        )
        """);
    copyRows(connection, "revision_pedido");
    if (legacyReviewTable) {
      copyLegacyRows(connection);
    }

    execute(connection, "ALTER TABLE revision_pedido RENAME TO " + LEGACY_CURRENT_TABLE);
    execute(connection, "ALTER TABLE " + NEW_TABLE + " RENAME TO pedido_revision");
    execute(connection, """
        UPDATE pedido
        SET revisado = TRUE
        WHERE id IN (SELECT pedido_id FROM pedido_revision)
        """);
  }

  private Map<String, Set<String>> readColumns(Connection connection) throws SQLException {
    Map<String, Set<String>> columnsByTable = new HashMap<>();
    try (ResultSet tables = connection.getMetaData().getTables(
        connection.getCatalog(), null, "%", new String[] {"TABLE"})) {
      while (tables.next()) {
        String tableName = tables.getString("TABLE_NAME").toLowerCase(Locale.ROOT);
        Set<String> columns = new HashSet<>();
        try (ResultSet tableColumns = connection.getMetaData().getColumns(
            connection.getCatalog(), null, tables.getString("TABLE_NAME"), "%")) {
          while (tableColumns.next()) {
            columns.add(tableColumns.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
          }
        }
        columnsByTable.put(tableName, columns);
      }
    }
    return columnsByTable;
  }

  private void requireTableAvailable(Map<String, Set<String>> columnsByTable, String tableName) {
    if (columnsByTable.containsKey(tableName)) {
      throw new FlywayException(
          "Cannot preserve migration data because table " + tableName + " already exists.");
    }
  }

  private void ensureNoOrphanRows(Connection connection, String sourceTable) throws SQLException {
    try (Statement statement = connection.createStatement();
        ResultSet result = statement.executeQuery("""
            SELECT COUNT(*)
            FROM %s revision
            LEFT JOIN pedido ON pedido.id = revision.pedido_id
            WHERE pedido.id IS NULL
            """.formatted(sourceTable))) {
      result.next();
      int orphanCount = result.getInt(1);
      if (orphanCount > 0) {
        throw new FlywayException(
            "Cannot migrate " + sourceTable + ": found " + orphanCount
                + " revision row(s) without a matching pedido.");
      }
    }
  }

  private void copyRows(Connection connection, String sourceTable) throws SQLException {
    execute(connection, """
        INSERT INTO pedido_revision_ei_new (pedido_id, observacion, fecha_revision)
        SELECT revision.pedido_id, revision.observacion, revision.fecha_revision
        FROM %s revision
        """.formatted(sourceTable));
  }

  private void copyLegacyRows(Connection connection) throws SQLException {
    execute(connection, """
        INSERT INTO pedido_revision_ei_new (pedido_id, observacion, fecha_revision)
        SELECT legacy.pedido_id, legacy.observacion, legacy.fecha_revision
        FROM pedido_revision_legacy legacy
        WHERE NOT EXISTS (
            SELECT 1
            FROM pedido_revision_ei_new current_revision
            WHERE current_revision.pedido_id = legacy.pedido_id
        )
        """);
  }

  private void execute(Connection connection, String sql) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }
}
