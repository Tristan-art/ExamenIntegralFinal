package db.migration;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V4__enforce_revision_pedido_foreign_key extends BaseJavaMigration {

  @Override
  public void migrate(Context context) throws Exception {
    Connection connection = context.getConnection();
    ensureNoOrphanRevisions(connection);
    ensureForeignKey(connection);
    execute(connection, """
        UPDATE pedido
        SET revisado = TRUE
        WHERE id IN (SELECT pedido_id FROM revision_pedido)
        """);
  }

  private void ensureNoOrphanRevisions(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement();
        ResultSet result = statement.executeQuery("""
            SELECT COUNT(*)
            FROM revision_pedido revision
            LEFT JOIN pedido ON pedido.id = revision.pedido_id
            WHERE pedido.id IS NULL
            """)) {
      result.next();
      int orphanCount = result.getInt(1);
      if (orphanCount > 0) {
        throw new FlywayException(
            "Cannot add the revision foreign key: found " + orphanCount
                + " revision_pedido row(s) without a matching pedido.");
      }
    }
  }

  private void ensureForeignKey(Connection connection) throws SQLException {
    try (ResultSet keys = connection.getMetaData().getImportedKeys(
        connection.getCatalog(), null, "revision_pedido")) {
      while (keys.next()) {
        if ("pedido_id".equalsIgnoreCase(keys.getString("FKCOLUMN_NAME"))) {
          boolean referencesPedido = "pedido".equalsIgnoreCase(keys.getString("PKTABLE_NAME"))
              && "id".equalsIgnoreCase(keys.getString("PKCOLUMN_NAME"));
          if (!referencesPedido) {
            throw new FlywayException(
                "revision_pedido.pedido_id already references an unexpected table.");
          }
          return;
        }
      }
    }

    execute(connection, """
        ALTER TABLE revision_pedido
        ADD CONSTRAINT fk_revision_pedido_pedido
        FOREIGN KEY (pedido_id) REFERENCES pedido (id)
        """);
  }

  private void execute(Connection connection, String sql) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }
}
