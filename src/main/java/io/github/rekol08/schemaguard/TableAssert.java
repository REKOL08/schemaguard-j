package io.github.rekol08.schemaguard;

import java.util.Arrays;
import java.util.List;

/** Aserciones sobre una tabla. */
public final class TableAssert {

    private final SchemaAssert parent;
    private final Table table;

    TableAssert(SchemaAssert parent, Table table) {
        this.parent = parent;
        this.table = table;
    }

    public Table table() {
        return table;
    }

    public ColumnAssert hasColumn(String name) {
        Column column = table.column(name).orElseThrow(() -> new SchemaAssertionError(
                "La tabla '" + table.name() + "' no tiene la columna '" + name + "'. Columnas: "
                        + table.columns().stream().map(Column::name).toList()));
        return new ColumnAssert(this, table, column);
    }

    public TableAssert doesNotHaveColumn(String name) {
        if (table.column(name).isPresent()) {
            throw new SchemaAssertionError("La tabla '" + table.name() + "' no debería tener la columna '" + name + "'.");
        }
        return this;
    }

    public TableAssert hasColumns(String... names) {
        for (String n : names) {
            hasColumn(n);
        }
        return this;
    }

    public TableAssert hasPrimaryKey(String... columns) {
        if (!sameColumns(table.primaryKey(), Arrays.asList(columns))) {
            throw new SchemaAssertionError("La llave primaria de '" + table.name() + "' es " + table.primaryKey()
                    + ", se esperaba " + Arrays.toString(columns) + ".");
        }
        return this;
    }

    public TableAssert hasForeignKey(String column, String referencedTable) {
        boolean found = table.foreignKeys().stream().anyMatch(fk ->
                fk.columns().size() == 1 && fk.columns().get(0).equalsIgnoreCase(column)
                        && fk.referencedTable().equalsIgnoreCase(referencedTable));
        if (!found) {
            throw new SchemaAssertionError("Se esperaba una llave foránea " + table.name() + "." + column
                    + " -> " + referencedTable + ". Llaves foráneas: " + describe(table.foreignKeys()));
        }
        return this;
    }

    /**
     * Llave foránea de varias columnas, en orden: {@code hasCompositeForeignKey("pedidos", "pais", "numero")}.
     */
    public TableAssert hasCompositeForeignKey(String referencedTable, String... columns) {
        List<String> wanted = Arrays.asList(columns);
        if (wanted.isEmpty()) {
            throw new IllegalArgumentException("Indica al menos una columna");
        }
        boolean found = table.foreignKeys().stream().anyMatch(fk ->
                fk.referencedTable().equalsIgnoreCase(referencedTable) && sameColumns(fk.columns(), wanted));
        if (!found) {
            throw new SchemaAssertionError("Se esperaba una llave foránea " + table.name() + wanted
                    + " -> " + referencedTable + ". Llaves foráneas: " + describe(table.foreignKeys()));
        }
        return this;
    }

    public TableAssert hasIndexOn(String... columns) {
        if (!table.isIndexedBy(Arrays.asList(columns))) {
            throw new SchemaAssertionError("La tabla '" + table.name() + "' no tiene un índice que empiece por "
                    + Arrays.toString(columns) + ".");
        }
        return this;
    }

    public TableAssert hasUniqueIndexOn(String... columns) {
        List<String> wanted = Arrays.asList(columns);
        boolean pk = sameColumns(table.primaryKey(), wanted);
        boolean idx = table.indexes().stream().anyMatch(i -> i.unique() && sameColumns(i.columns(), wanted));
        if (!pk && !idx) {
            throw new SchemaAssertionError("La tabla '" + table.name() + "' no tiene un índice único sobre "
                    + wanted + ".");
        }
        return this;
    }

    public SchemaAssert and() {
        return parent;
    }

    static boolean sameColumns(List<String> a, List<String> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!a.get(i).equalsIgnoreCase(b.get(i))) {
                return false;
            }
        }
        return true;
    }

    private static String describe(List<ForeignKey> fks) {
        return fks.stream().map(fk -> fk.columns() + "->" + fk.referencedTable()).toList().toString();
    }
}
