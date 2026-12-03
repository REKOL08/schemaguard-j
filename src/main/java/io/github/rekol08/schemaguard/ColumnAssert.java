package io.github.rekol08.schemaguard;

/** Aserciones sobre una columna. */
public final class ColumnAssert {

    private final TableAssert parent;
    private final Table table;
    private final Column column;

    ColumnAssert(TableAssert parent, Table table, Column column) {
        this.parent = parent;
        this.table = table;
        this.column = column;
    }

    public Column column() {
        return column;
    }

    /** Compara con el tipo normalizado: {@code "varchar"} coincide con {@code CHARACTER VARYING}. */
    public ColumnAssert ofType(String type) {
        String expected = Types.normalize(type);
        if (!expected.equals(column.type())) {
            fail("es de tipo " + column.type() + ", se esperaba " + expected);
        }
        return this;
    }

    public ColumnAssert withSize(int size) {
        if (column.size() != size) {
            fail("tiene tamaño " + column.size() + ", se esperaba " + size);
        }
        return this;
    }

    public ColumnAssert isNotNull() {
        if (column.nullable()) {
            fail("admite NULL y se esperaba NOT NULL");
        }
        return this;
    }

    public ColumnAssert isNullable() {
        if (!column.nullable()) {
            fail("es NOT NULL y se esperaba que admitiera NULL");
        }
        return this;
    }

    public ColumnAssert isAutoIncrement() {
        if (!column.autoIncrement()) {
            fail("no es autoincremental");
        }
        return this;
    }

    /** La columna tiene alguna expresión DEFAULT. */
    public ColumnAssert hasDefaultValue() {
        if (column.defaultValue() == null || column.defaultValue().isBlank()) {
            fail("no tiene valor por defecto");
        }
        return this;
    }

    /**
     * La expresión DEFAULT coincide con la esperada, ignorando mayúsculas, comillas simples y paréntesis
     * externos (los motores reportan {@code 0}, {@code '0'} o {@code (0)} para lo mismo).
     */
    public ColumnAssert hasDefaultValue(String expected) {
        hasDefaultValue();
        if (!normalizeDefault(column.defaultValue()).equals(normalizeDefault(expected))) {
            fail("tiene DEFAULT " + column.defaultValue() + ", se esperaba " + expected);
        }
        return this;
    }

    public ColumnAssert hasNoDefaultValue() {
        if (column.defaultValue() != null && !column.defaultValue().isBlank()) {
            fail("tiene DEFAULT " + column.defaultValue() + " y no se esperaba ninguno");
        }
        return this;
    }

    static String normalizeDefault(String value) {
        String v = value.trim();
        while (v.length() > 1 && v.startsWith("(") && v.endsWith(")")) {
            v = v.substring(1, v.length() - 1).trim();
        }
        if (v.length() > 1 && v.startsWith("'") && v.endsWith("'")) {
            v = v.substring(1, v.length() - 1);
        }
        return v.toUpperCase(java.util.Locale.ROOT);
    }

    public TableAssert and() {
        return parent;
    }

    private void fail(String what) {
        throw new SchemaAssertionError("La columna " + table.name() + "." + column.name() + " " + what + ".");
    }
}
