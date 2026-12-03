package io.github.rekol08.schemaguard;

import static io.github.rekol08.schemaguard.SchemaAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** SQLite, como PostgreSQL, no crea índices automáticos para las llaves foráneas. */
class SqliteForeignKeyTest {

    @TempDir
    Path dir;

    private Connection open() throws SQLException {
        Connection c = DriverManager.getConnection("jdbc:sqlite:" + dir.resolve("app.db"));
        try (Statement st = c.createStatement()) {
            st.execute("CREATE TABLE clientes (id INTEGER PRIMARY KEY, nombre VARCHAR(60) NOT NULL)");
            st.execute("CREATE TABLE pedidos (id INTEGER PRIMARY KEY, "
                    + "cliente_id INTEGER NOT NULL REFERENCES clientes(id), total DECIMAL(12,2))");
        }
        return c;
    }

    @Test
    void llaveForaneaSinIndiceFalla() throws SQLException {
        try (Connection c = open()) {
            var e = assertThrows(SchemaAssertionError.class, () -> assertThat(c).everyForeignKeyIsIndexed());
            assertTrue(e.getMessage().contains("pedidos[cliente_id] -> clientes"), e.getMessage());
            assertThat(c).hasTable("pedidos").hasForeignKey("cliente_id", "clientes");
        }
    }

    @Test
    void conIndiceLaReglaPasa() throws SQLException {
        try (Connection c = open(); Statement st = c.createStatement()) {
            st.execute("CREATE INDEX ix_pedidos_cliente ON pedidos (cliente_id, total)");
            assertThat(c).everyForeignKeyIsIndexed().hasTable("pedidos").hasIndexOn("cliente_id");
        }
    }

    @Test
    void llaveForaneaCompuesta() throws SQLException {
        try (Connection c = open(); Statement st = c.createStatement()) {
            st.execute("CREATE TABLE a (x INTEGER, y INTEGER, PRIMARY KEY (x, y))");
            st.execute("CREATE TABLE b (id INTEGER PRIMARY KEY, x INTEGER, y INTEGER, "
                    + "FOREIGN KEY (x, y) REFERENCES a (x, y))");
            Table b = SchemaReader.read(c).table("b").orElseThrow();
            assertEquals(1, b.foreignKeys().size());
            assertEquals(java.util.List.of("x", "y"), b.foreignKeys().get(0).columns());
            assertThat(c).hasTable("b").hasCompositeForeignKey("a", "x", "y");
            var e = assertThrows(SchemaAssertionError.class,
                    () -> assertThat(c).hasTable("b").hasCompositeForeignKey("a", "y", "x"));
            assertTrue(e.getMessage().contains("b[y, x] -> a"), e.getMessage());
            assertThrows(IllegalArgumentException.class, () -> assertThat(c).hasTable("b").hasCompositeForeignKey("a"));
        }
    }
}
