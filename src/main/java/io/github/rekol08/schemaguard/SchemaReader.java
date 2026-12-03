package io.github.rekol08.schemaguard;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.sql.DataSource;

/** Lee el esquema de una base de datos usando solo {@link DatabaseMetaData} (cualquier driver JDBC). */
public final class SchemaReader {

    private static final Set<String> SYSTEM_SCHEMAS = Set.of(
            "INFORMATION_SCHEMA", "PG_CATALOG", "SYS", "SYSTEM", "MYSQL", "PERFORMANCE_SCHEMA");

    private SchemaReader() {
    }

    /** Lee el esquema actual de la conexión ({@code connection.getSchema()}). */
    public static Schema read(Connection connection) {
        try {
            return read(connection, connection.getSchema());
        } catch (SQLException e) {
            throw new SchemaReadException("No se pudo leer el esquema", e);
        }
    }

    public static Schema read(DataSource dataSource) {
        try (Connection c = dataSource.getConnection()) {
            return read(c);
        } catch (SQLException e) {
            throw new SchemaReadException("No se pudo abrir la conexión", e);
        }
    }

    /**
     * Lee las tablas de un esquema concreto.
     *
     * @param schemaPattern nombre del esquema, o {@code null} para todos los esquemas que no sean del sistema
     */
    public static Schema read(Connection connection, String schemaPattern) {
        try {
            DatabaseMetaData md = connection.getMetaData();
            String catalog = connection.getCatalog();
            List<Table> tables = new ArrayList<>();
            try (ResultSet rs = md.getTables(catalog, schemaPattern, "%", null)) {
                while (rs.next()) {
                    String type = String.valueOf(rs.getString("TABLE_TYPE")).toUpperCase(Locale.ROOT);
                    String schema = rs.getString("TABLE_SCHEM");
                    String name = rs.getString("TABLE_NAME");
                    if (!type.contains("TABLE") || type.contains("SYSTEM") || type.contains("TEMP")
                            || (schema != null && SYSTEM_SCHEMAS.contains(schema.toUpperCase(Locale.ROOT)))
                            || name.toLowerCase(Locale.ROOT).startsWith("sqlite_")) {
                        continue;
                    }
                    tables.add(new TableRef(rs.getString("TABLE_CAT"), schema, name).load(md));
                }
            }
            return new Schema(tables);
        } catch (SQLException e) {
            throw new SchemaReadException("No se pudo leer el esquema", e);
        }
    }

    private record TableRef(String catalog, String schema, String name) {

        Table load(DatabaseMetaData md) throws SQLException {
            return new Table(name, columns(md), primaryKey(md), foreignKeys(md), indexes(md));
        }

        private List<Column> columns(DatabaseMetaData md) throws SQLException {
            Map<Integer, Column> byPosition = new TreeMap<>();
            try (ResultSet rs = md.getColumns(catalog, schema, name, "%")) {
                int fallback = 0;
                while (rs.next()) {
                    String type = Types.normalize(rs.getString("TYPE_NAME"));
                    int size = rs.getInt("COLUMN_SIZE");
                    int scale = rs.getInt("DECIMAL_DIGITS");
                    boolean nullable = rs.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls;
                    boolean auto = "YES".equalsIgnoreCase(safe(rs, "IS_AUTOINCREMENT"));
                    int pos = rs.getInt("ORDINAL_POSITION");
                    byPosition.put(pos > 0 ? pos : ++fallback,
                            new Column(rs.getString("COLUMN_NAME"), type, size, scale, nullable, auto,
                                    safe(rs, "COLUMN_DEF")));
                }
            }
            return new ArrayList<>(byPosition.values());
        }

        private List<String> primaryKey(DatabaseMetaData md) throws SQLException {
            Map<Integer, String> cols = new TreeMap<>();
            try (ResultSet rs = md.getPrimaryKeys(catalog, schema, name)) {
                while (rs.next()) {
                    cols.put(rs.getInt("KEY_SEQ"), rs.getString("COLUMN_NAME"));
                }
            }
            return new ArrayList<>(cols.values());
        }

        private List<ForeignKey> foreignKeys(DatabaseMetaData md) throws SQLException {
            // Agrupa por (nombre de FK, tabla referenciada); KEY_SEQ = 1 inicia una FK nueva si no tiene nombre.
            Map<String, List<String[]>> groups = new LinkedHashMap<>();
            int anonymous = 0;
            int lastSeq = Integer.MAX_VALUE;
            String lastTable = null;
            try (ResultSet rs = md.getImportedKeys(catalog, schema, name)) {
                while (rs.next()) {
                    String fkName = rs.getString("FK_NAME");
                    int seq = rs.getInt("KEY_SEQ");
                    String pkTable = rs.getString("PKTABLE_NAME");
                    if (fkName == null || fkName.isBlank()) {
                        // Sin nombre: una FK nueva empieza cuando la secuencia se reinicia o cambia la tabla.
                        if (seq <= lastSeq || !pkTable.equals(lastTable)) {
                            anonymous++;
                        }
                        fkName = "#" + anonymous;
                    }
                    lastSeq = seq;
                    lastTable = pkTable;
                    String key = fkName + "->" + rs.getString("PKTABLE_NAME");
                    groups.computeIfAbsent(key, k -> new ArrayList<>()).add(new String[] {
                        String.valueOf(seq), rs.getString("FKCOLUMN_NAME"),
                        rs.getString("PKTABLE_NAME"), rs.getString("PKCOLUMN_NAME")});
                }
            }
            List<ForeignKey> result = new ArrayList<>();
            for (List<String[]> rows : groups.values()) {
                rows.sort((a, b) -> Integer.compare(Integer.parseInt(a[0]), Integer.parseInt(b[0])));
                List<String> local = new ArrayList<>();
                List<String> remote = new ArrayList<>();
                for (String[] r : rows) {
                    local.add(r[1]);
                    remote.add(r[3]);
                }
                result.add(new ForeignKey(local, rows.get(0)[2], remote));
            }
            return result;
        }

        private List<Index> indexes(DatabaseMetaData md) throws SQLException {
            Map<String, TreeMap<Integer, String>> cols = new LinkedHashMap<>();
            Map<String, Boolean> unique = new LinkedHashMap<>();
            try (ResultSet rs = md.getIndexInfo(catalog, schema, name, false, true)) {
                while (rs.next()) {
                    if (intOr(rs, "TYPE", DatabaseMetaData.tableIndexOther) == DatabaseMetaData.tableIndexStatistic) {
                        continue;
                    }
                    String idx = rs.getString("INDEX_NAME");
                    String col = rs.getString("COLUMN_NAME");
                    if (idx == null || col == null) {
                        continue;
                    }
                    cols.computeIfAbsent(idx, k -> new TreeMap<>()).put(intOr(rs, "ORDINAL_POSITION", cols.getOrDefault(idx, new TreeMap<>()).size() + 1), col);
                    unique.put(idx, !rs.getBoolean("NON_UNIQUE"));
                }
            }
            List<Index> result = new ArrayList<>();
            cols.forEach((idx, c) -> result.add(new Index(idx, new ArrayList<>(c.values()), unique.get(idx))));
            return result;
        }

        private static int intOr(ResultSet rs, String column, int fallback) {
            try {
                int v = rs.getInt(column);
                return rs.wasNull() ? fallback : v;
            } catch (SQLException e) {
                return fallback;
            }
        }

        private static String safe(ResultSet rs, String column) {
            try {
                return rs.getString(column);
            } catch (SQLException e) {
                return null; // algunos drivers antiguos no exponen la columna
            }
        }
    }
}
