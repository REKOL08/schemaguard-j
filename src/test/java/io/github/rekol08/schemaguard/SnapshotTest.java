package io.github.rekol08.schemaguard;

import static io.github.rekol08.schemaguard.SchemaAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SnapshotTest {

    @TempDir
    Path dir;

    @Test
    void creaComparaYDetectaCambios() throws Exception {
        Path snap = dir.resolve("snapshots/esquema.txt");
        try (Connection c = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID());
             Statement st = c.createStatement()) {
            st.execute(H2SchemaTest.DDL);

            assertThat(c).matchesSnapshot(snap);              // primera vez: lo crea
            assertTrue(Files.exists(snap));
            String text = Files.readString(snap);
            assertTrue(text.contains("table clientes"), text);
            assertTrue(text.contains("  column cedula VARCHAR(10) not null"), text);
            assertTrue(text.contains("  column saldo DECIMAL(12,2) not null"), text);
            assertTrue(text.contains("  foreign key (cliente_id) -> clientes (id)"), text);
            assertTrue(text.contains("  unique index (cedula)"), text);
            assertFalse(text.toUpperCase().contains("CONSTRAINT_"), "no debe incluir nombres generados");

            assertThat(c).matchesSnapshot(snap);              // sin cambios: pasa

            st.execute("ALTER TABLE clientes ADD COLUMN telefono VARCHAR(10)");
            st.execute("ALTER TABLE clientes DROP COLUMN email");
            var e = assertThrows(SchemaAssertionError.class, () -> assertThat(c).matchesSnapshot(snap));
            assertTrue(e.getMessage().contains("+ column telefono VARCHAR(10) null"), e.getMessage());
            assertTrue(e.getMessage().contains("- column email VARCHAR(120) null"), e.getMessage());

            System.setProperty(SchemaSnapshot.UPDATE_PROPERTY, "true");
            try {
                assertThat(c).matchesSnapshot(snap);          // actualización explícita
            } finally {
                System.clearProperty(SchemaSnapshot.UPDATE_PROPERTY);
            }
            assertThat(c).matchesSnapshot(snap);
        }
    }

    @Test
    void diffIgnoraComentariosYEspacios() {
        assertEquals(List.of(), SchemaSnapshot.diff("# x\ntable a\n  column id INTEGER not null\n",
                "table a  \n\n  column id INTEGER not null"));
        assertEquals(List.of("- column b TEXT null"), SchemaSnapshot.diff("table a\n  column b TEXT null", "table a"));
    }

    @Test
    void tiposNormalizados() {
        assertEquals("VARCHAR", Types.normalize("character varying(20)"));
        assertEquals("INTEGER", Types.normalize("int4"));
        assertEquals("BOOLEAN", Types.normalize("bool"));
        assertEquals("TIMESTAMP", Types.normalize("timestamp without time zone"));
        assertEquals("DECIMAL", Types.normalize("NUMERIC"));
        assertEquals("UNKNOWN", Types.normalize(null));
    }
}
