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

    public TableAssert and() {
        return parent;
    }

    private void fail(String what) {
        throw new SchemaAssertionError("La columna " + table.name() + "." + column.name() + " " + what + ".");
    }
}
