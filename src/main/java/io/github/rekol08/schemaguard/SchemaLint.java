package io.github.rekol08.schemaguard;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Reglas de buenas prácticas. Cada método devuelve la lista de problemas (vacía si todo está bien). */
public final class SchemaLint {

    /**
     * Convención snake_case. Acepta todo en minúsculas o todo en mayúsculas, porque algunos motores
     * (H2, Oracle) reportan en mayúsculas los nombres sin comillas; rechaza mezclas como {@code LogEventos}.
     */
    public static final String SNAKE_CASE = "^(?:[a-z][a-z0-9_]*|[A-Z][A-Z0-9_]*)$";

    private SchemaLint() {
    }

    public static List<String> tablesWithoutPrimaryKey(Schema schema) {
        List<String> out = new ArrayList<>();
        for (Table t : schema.tables()) {
            if (!t.hasPrimaryKey()) {
                out.add("La tabla '" + t.name() + "' no tiene llave primaria.");
            }
        }
        return out;
    }

    public static List<String> unindexedForeignKeys(Schema schema) {
        List<String> out = new ArrayList<>();
        for (Table t : schema.tables()) {
            for (ForeignKey fk : t.foreignKeys()) {
                if (!t.isIndexedBy(fk.columns())) {
                    out.add("La llave foránea " + t.name() + fk.columns() + " -> " + fk.referencedTable()
                            + " no tiene índice: los JOIN y los DELETE en " + fk.referencedTable()
                            + " recorrerán toda la tabla.");
                }
            }
        }
        return out;
    }

    /** Tablas que no tienen la columna indicada, salvo las excluidas. */
    public static List<String> tablesMissingColumn(Schema schema, String column, List<String> except) {
        List<String> out = new ArrayList<>();
        for (Table t : schema.tables()) {
            boolean excluded = except.stream().anyMatch(e -> e.equalsIgnoreCase(t.name()));
            if (!excluded && t.column(column).isEmpty()) {
                out.add("La tabla '" + t.name() + "' no tiene la columna obligatoria '" + column + "'.");
            }
        }
        return out;
    }

    public static List<String> badTableNames(Schema schema, Pattern pattern) {
        List<String> out = new ArrayList<>();
        for (Table t : schema.tables()) {
            if (!pattern.matcher(t.name()).matches()) {
                out.add("El nombre de tabla '" + t.name() + "' no cumple la convención " + pattern.pattern() + ".");
            }
        }
        return out;
    }

    public static List<String> badColumnNames(Schema schema, Pattern pattern) {
        List<String> out = new ArrayList<>();
        for (Table t : schema.tables()) {
            for (Column c : t.columns()) {
                if (!pattern.matcher(c.name()).matches()) {
                    out.add("La columna " + t.name() + "." + c.name() + " no cumple la convención "
                            + pattern.pattern() + ".");
                }
            }
        }
        return out;
    }
}
