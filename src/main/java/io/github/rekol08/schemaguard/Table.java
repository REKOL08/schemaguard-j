package io.github.rekol08.schemaguard;

import java.util.List;
import java.util.Optional;

/** Tabla con sus columnas, llave primaria, llaves foráneas e índices. */
public record Table(String name, List<Column> columns, List<String> primaryKey,
                    List<ForeignKey> foreignKeys, List<Index> indexes) {

    public Table {
        columns = List.copyOf(columns);
        primaryKey = List.copyOf(primaryKey);
        foreignKeys = List.copyOf(foreignKeys);
        indexes = List.copyOf(indexes);
    }

    public Optional<Column> column(String columnName) {
        return columns.stream().filter(c -> c.name().equalsIgnoreCase(columnName)).findFirst();
    }

    public boolean hasPrimaryKey() {
        return !primaryKey.isEmpty();
    }

    /** {@code true} si alguna estructura (PK o índice) permite buscar por esas columnas como prefijo. */
    public boolean isIndexedBy(List<String> cols) {
        if (new Index("pk", primaryKey, true).startsWith(cols)) {
            return true;
        }
        return indexes.stream().anyMatch(i -> i.startsWith(cols));
    }
}
