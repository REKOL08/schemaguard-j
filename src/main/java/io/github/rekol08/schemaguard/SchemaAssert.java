package io.github.rekol08.schemaguard;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Aserciones sobre el esquema completo. */
public final class SchemaAssert {

    private final Schema schema;

    SchemaAssert(Schema schema) {
        this.schema = schema;
    }

    public Schema schema() {
        return schema;
    }

    public TableAssert hasTable(String name) {
        Table table = schema.table(name).orElseThrow(() -> new SchemaAssertionError(
                "Se esperaba la tabla '" + name + "' pero no existe. Tablas: " + names()));
        return new TableAssert(this, table);
    }

    public SchemaAssert doesNotHaveTable(String name) {
        if (schema.table(name).isPresent()) {
            throw new SchemaAssertionError("La tabla '" + name + "' no debería existir.");
        }
        return this;
    }

    public SchemaAssert everyTableHasPrimaryKey() {
        return check(SchemaLint.tablesWithoutPrimaryKey(schema));
    }

    public SchemaAssert everyForeignKeyIsIndexed() {
        return check(SchemaLint.unindexedForeignKeys(schema));
    }

    /** Exige una columna (por ejemplo de auditoría) en todas las tablas, salvo las excluidas. */
    public SchemaAssert everyTableHasColumn(String column, String... exceptTables) {
        return check(SchemaLint.tablesMissingColumn(schema, column, List.of(exceptTables)));
    }

    public SchemaAssert tableNamesMatch(String regex) {
        return check(SchemaLint.badTableNames(schema, Pattern.compile(regex)));
    }

    public SchemaAssert columnNamesMatch(String regex) {
        return check(SchemaLint.badColumnNames(schema, Pattern.compile(regex)));
    }

    /** Aplica todas las reglas de {@link SchemaLint} con convención snake_case y reporta todo junto. */
    public SchemaAssert followsConventions() {
        List<String> problems = new ArrayList<>();
        Pattern snake = Pattern.compile(SchemaLint.SNAKE_CASE);
        problems.addAll(SchemaLint.tablesWithoutPrimaryKey(schema));
        problems.addAll(SchemaLint.unindexedForeignKeys(schema));
        problems.addAll(SchemaLint.badTableNames(schema, snake));
        problems.addAll(SchemaLint.badColumnNames(schema, snake));
        return check(problems);
    }

    /** Compara con un snapshot guardado. Ver {@link SchemaSnapshot#assertMatches(Schema, Path)}. */
    public SchemaAssert matchesSnapshot(Path snapshot) {
        SchemaSnapshot.assertMatches(schema, snapshot);
        return this;
    }

    private SchemaAssert check(List<String> problems) {
        if (!problems.isEmpty()) {
            throw new SchemaAssertionError(problems);
        }
        return this;
    }

    private List<String> names() {
        return schema.tables().stream().map(Table::name).toList();
    }
}
