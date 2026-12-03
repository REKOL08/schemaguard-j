package io.github.rekol08.schemaguard;

import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** Conjunto de tablas leídas de una base de datos. Las búsquedas no distinguen mayúsculas. */
public final class Schema {

    private final Map<String, Table> tables = new TreeMap<>();

    public Schema(Collection<Table> tables) {
        for (Table t : tables) {
            this.tables.put(t.name().toLowerCase(Locale.ROOT), t);
        }
    }

    public Optional<Table> table(String name) {
        return Optional.ofNullable(tables.get(name.toLowerCase(Locale.ROOT)));
    }

    /** Tablas ordenadas por nombre. */
    public Collection<Table> tables() {
        return Collections.unmodifiableCollection(tables.values());
    }
}
