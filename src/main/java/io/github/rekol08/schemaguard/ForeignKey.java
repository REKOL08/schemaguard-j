package io.github.rekol08.schemaguard;

import java.util.List;

/**
 * Llave foránea.
 *
 * @param columns           columnas locales, en orden
 * @param referencedTable   tabla referenciada
 * @param referencedColumns columnas referenciadas, en orden
 */
public record ForeignKey(List<String> columns, String referencedTable, List<String> referencedColumns) {
    public ForeignKey {
        columns = List.copyOf(columns);
        referencedColumns = List.copyOf(referencedColumns);
    }
}
