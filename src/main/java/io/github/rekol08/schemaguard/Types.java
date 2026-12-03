package io.github.rekol08.schemaguard;

import java.util.Locale;
import java.util.Map;

/** Normaliza nombres de tipos para que las aserciones y los snapshots sean portables entre motores. */
public final class Types {

    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("CHARACTER VARYING", "VARCHAR"),
            Map.entry("VARCHAR2", "VARCHAR"),
            Map.entry("NVARCHAR", "VARCHAR"),
            Map.entry("CHARACTER", "CHAR"),
            Map.entry("BPCHAR", "CHAR"),
            Map.entry("INT", "INTEGER"),
            Map.entry("INT4", "INTEGER"),
            Map.entry("SERIAL", "INTEGER"),
            Map.entry("INT8", "BIGINT"),
            Map.entry("BIGSERIAL", "BIGINT"),
            Map.entry("INT2", "SMALLINT"),
            Map.entry("BOOL", "BOOLEAN"),
            Map.entry("BIT", "BOOLEAN"),
            Map.entry("NUMERIC", "DECIMAL"),
            Map.entry("NUMBER", "DECIMAL"),
            Map.entry("DOUBLE PRECISION", "DOUBLE"),
            Map.entry("FLOAT8", "DOUBLE"),
            Map.entry("FLOAT4", "REAL"),
            Map.entry("TIMESTAMP WITHOUT TIME ZONE", "TIMESTAMP"),
            Map.entry("TIMESTAMP WITH TIME ZONE", "TIMESTAMPTZ"),
            Map.entry("DATETIME", "TIMESTAMP"),
            Map.entry("CHARACTER LARGE OBJECT", "CLOB"),
            Map.entry("BINARY LARGE OBJECT", "BLOB"));

    private Types() {
    }

    public static String normalize(String type) {
        if (type == null) {
            return "UNKNOWN";
        }
        String t = type.trim().toUpperCase(Locale.ROOT).replaceAll("\s+", " ");
        int paren = t.indexOf('(');
        if (paren > 0) {
            t = t.substring(0, paren).trim();
        }
        return ALIASES.getOrDefault(t, t);
    }

    static boolean hasLength(String normalized) {
        return normalized.equals("VARCHAR") || normalized.equals("CHAR");
    }

    static boolean hasPrecision(String normalized) {
        return normalized.equals("DECIMAL");
    }
}
