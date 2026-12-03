package io.github.rekol08.schemaguard;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Snapshot del esquema en un formato de texto estable, pensado para versionarse en git.
 *
 * <p>Los nombres van en minúsculas, los tipos normalizados y se omiten los nombres de índices y
 * restricciones generados por el motor, así el mismo esquema produce el mismo texto en H2,
 * PostgreSQL o SQLite.
 *
 * <p>Para regenerar los snapshots: {@code -Dschemaguard.updateSnapshots=true} o la variable de
 * entorno {@code SCHEMAGUARD_UPDATE_SNAPSHOTS=true}.
 */
public final class SchemaSnapshot {

    public static final String UPDATE_PROPERTY = "schemaguard.updateSnapshots";
    public static final String UPDATE_ENV = "SCHEMAGUARD_UPDATE_SNAPSHOTS";

    private SchemaSnapshot() {
    }

    public static String render(Schema schema) {
        StringBuilder sb = new StringBuilder("# schemaguard snapshot v1\n");
        for (Table t : schema.tables()) {
            sb.append("\ntable ").append(lower(t.name())).append('\n');
            for (Column c : t.columns()) {
                sb.append("  column ").append(lower(c.name())).append(' ').append(c.typeWithSize())
                        .append(c.nullable() ? " null" : " not null")
                        .append(c.autoIncrement() ? " auto" : "").append('\n');
            }
            if (t.hasPrimaryKey()) {
                sb.append("  primary key ").append(cols(t.primaryKey())).append('\n');
            }
            t.foreignKeys().stream()
                    .map(fk -> "  foreign key " + cols(fk.columns()) + " -> " + lower(fk.referencedTable())
                            + " " + cols(fk.referencedColumns()))
                    .sorted()
                    .forEach(line -> sb.append(line).append('\n'));
            Set<String> indexLines = new LinkedHashSet<>();
            t.indexes().stream()
                    .filter(i -> !(i.unique() && TableAssert.sameColumns(i.columns(), t.primaryKey())))
                    .sorted(Comparator.comparing(i -> cols(i.columns())))
                    .forEach(i -> indexLines.add("  " + (i.unique() ? "unique index " : "index ") + cols(i.columns())));
            indexLines.forEach(line -> sb.append(line).append('\n'));
        }
        return sb.toString();
    }

    /** Diferencias línea a línea entre dos snapshots ({@code -} esperado, {@code +} actual). */
    public static List<String> diff(String expected, String actual) {
        List<String> exp = lines(expected);
        List<String> act = lines(actual);
        List<String> out = new ArrayList<>();
        for (String line : exp) {
            if (!act.contains(line)) {
                out.add("- " + line.strip());
            }
        }
        for (String line : act) {
            if (!exp.contains(line)) {
                out.add("+ " + line.strip());
            }
        }
        return out;
    }

    public static void write(Schema schema, Path file) {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Files.writeString(file, render(schema), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Falla si el esquema no coincide con el snapshot. Si el archivo no existe (primera ejecución) o
     * se pidió actualizar, lo escribe y la aserción pasa.
     */
    public static void assertMatches(Schema schema, Path file) {
        boolean update = Boolean.getBoolean(UPDATE_PROPERTY) || "true".equalsIgnoreCase(System.getenv(UPDATE_ENV));
        if (update || !Files.exists(file)) {
            write(schema, file);
            return;
        }
        String expected;
        try {
            expected = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        List<String> changes = diff(expected, render(schema));
        if (!changes.isEmpty()) {
            List<String> problems = new ArrayList<>();
            problems.add("El esquema cambió respecto al snapshot " + file + " (- esperado, + actual). "
                    + "Si el cambio es intencional, ejecuta con -D" + UPDATE_PROPERTY + "=true:");
            problems.addAll(changes);
            throw new SchemaAssertionError(String.join("\n  ", problems));
        }
    }

    private static List<String> lines(String text) {
        return text.lines().map(String::stripTrailing).filter(l -> !l.isBlank() && !l.startsWith("#"))
                .collect(Collectors.toList());
    }

    private static String cols(List<String> columns) {
        return columns.stream().map(SchemaSnapshot::lower).collect(Collectors.joining(", ", "(", ")"));
    }

    private static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }
}
