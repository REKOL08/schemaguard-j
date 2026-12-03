package io.github.rekol08.schemaguard;

/**
 * Columna de una tabla tal como la reporta el driver JDBC.
 *
 * @param name          nombre de la columna
 * @param type          tipo normalizado (por ejemplo {@code VARCHAR}, {@code INTEGER})
 * @param size          longitud o precisión; {@code 0} si no aplica
 * @param scale         escala de tipos decimales; {@code 0} si no aplica
 * @param nullable      si admite {@code NULL}
 * @param autoIncrement si el motor genera el valor
 * @param defaultValue  expresión DEFAULT tal como la reporta el driver, o {@code null}
 */
public record Column(String name, String type, int size, int scale, boolean nullable, boolean autoIncrement,
                     String defaultValue) {

    /** Columna sin valor por defecto. */
    public Column(String name, String type, int size, int scale, boolean nullable, boolean autoIncrement) {
        this(name, type, size, scale, nullable, autoIncrement, null);
    }

    /** Tipo con longitud cuando es relevante y portable: {@code VARCHAR(120)}, {@code DECIMAL(12,2)}. */
    public String typeWithSize() {
        if (size > 0 && Types.hasLength(type)) {
            return type + "(" + size + ")";
        }
        if (size > 0 && Types.hasPrecision(type)) {
            return type + "(" + size + "," + scale + ")";
        }
        return type;
    }
}
