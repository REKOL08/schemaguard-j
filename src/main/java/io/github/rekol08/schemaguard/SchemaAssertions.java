package io.github.rekol08.schemaguard;

import java.sql.Connection;
import javax.sql.DataSource;

/**
 * Punto de entrada de las aserciones.
 *
 * <pre>{@code
 * import static io.github.rekol08.schemaguard.SchemaAssertions.assertThat;
 *
 * assertThat(dataSource)
 *     .hasTable("clientes")
 *         .hasPrimaryKey("id")
 *         .hasColumn("email").ofType("VARCHAR").withSize(120).isNotNull().and()
 *         .hasUniqueIndexOn("email")
 *     .and()
 *     .everyTableHasPrimaryKey()
 *     .everyForeignKeyIsIndexed();
 * }</pre>
 */
public final class SchemaAssertions {

    private SchemaAssertions() {
    }

    public static SchemaAssert assertThat(Schema schema) {
        return new SchemaAssert(schema);
    }

    public static SchemaAssert assertThat(Connection connection) {
        return new SchemaAssert(SchemaReader.read(connection));
    }

    public static SchemaAssert assertThat(DataSource dataSource) {
        return new SchemaAssert(SchemaReader.read(dataSource));
    }
}
