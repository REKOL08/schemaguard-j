package io.github.rekol08.schemaguard;

import java.util.List;

/**
 * Índice de una tabla.
 *
 * @param name    nombre asignado por el usuario o por el motor
 * @param columns columnas en orden
 * @param unique  si es único
 */
public record Index(String name, List<String> columns, boolean unique) {
    public Index {
        columns = List.copyOf(columns);
    }

    /** {@code true} si las columnas dadas son un prefijo (sin importar mayúsculas) de las del índice. */
    public boolean startsWith(List<String> prefix) {
        if (prefix.isEmpty() || prefix.size() > columns.size()) {
            return false;
        }
        for (int i = 0; i < prefix.size(); i++) {
            if (!columns.get(i).equalsIgnoreCase(prefix.get(i))) {
                return false;
            }
        }
        return true;
    }
}
