# schemaguard-j

[![CI](https://github.com/REKOL08/schemaguard-j/actions/workflows/ci.yml/badge.svg)](https://github.com/REKOL08/schemaguard-j/actions/workflows/ci.yml)
[![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-blue.svg)](LICENSE)
![Java](https://img.shields.io/badge/java-17%2B-orange)

**Valida el esquema de tu base de datos dentro de tus pruebas.** schemaguard es una librería Java sin
dependencias que lee el esquema por JDBC (`DatabaseMetaData`) y te da:

1. **Aserciones fluidas**: "la tabla `clientes` tiene `email VARCHAR(120) NOT NULL` con índice único".
2. **Reglas de buenas prácticas**: toda tabla con llave primaria, toda llave foránea con índice, nombres en snake_case.
3. **Snapshots del esquema** versionados en git: si una migración cambia el esquema sin querer, la prueba falla
   y te muestra exactamente qué cambió.

Funciona con cualquier driver JDBC (probado con H2 y SQLite; pensado para PostgreSQL, MySQL, etc.) y con
cualquier framework de pruebas, porque las fallas son `AssertionError`.

## Instalación

Descarga el jar del [release v0.1.0](https://github.com/REKOL08/schemaguard-j/releases/tag/v0.1.0), o
instálalo en tu repositorio local de Maven:

```bash
git clone https://github.com/REKOL08/schemaguard-j && cd schemaguard-j && mvn install
```

```xml
<dependency>
  <groupId>io.github.rekol08</groupId>
  <artifactId>schemaguard</artifactId>
  <version>0.1.0</version>
  <scope>test</scope>
</dependency>
```

## Uso

```java
import static io.github.rekol08.schemaguard.SchemaAssertions.assertThat;

@Test
void elEsquemaEsElEsperado() {
    assertThat(dataSource)
        .hasTable("clientes")
            .hasPrimaryKey("id")
            .hasColumn("cedula").ofType("varchar").withSize(10).isNotNull().and()
            .hasColumn("email").isNullable().and()
            .hasColumn("saldo").hasDefaultValue("0").and()
            .hasUniqueIndexOn("cedula")
        .and()
        .hasTable("pedidos")
            .hasForeignKey("cliente_id", "clientes")
            .hasIndexOn("cliente_id")
        .and()
        .hasTable("detalle")
            .hasCompositeForeignKey("pedidos", "pedido_pais", "pedido_numero")   // FK de varias columnas
        .and()
        .doesNotHaveTable("tabla_vieja");
}

@Test
void buenasPracticas() {
    assertThat(dataSource)
        .everyTableHasPrimaryKey()
        .everyForeignKeyIsIndexed()      // PostgreSQL y SQLite NO crean índices para las FK
        .tableNamesMatch(SchemaLint.SNAKE_CASE)
        .everyTableHasColumn("creado_en", "flyway_schema_history");   // columna de auditoría obligatoria
    // o todo junto, reportando todos los problemas a la vez:
    assertThat(dataSource).followsConventions();
}

@Test
void elEsquemaNoCambiaSinQuerer() {
    assertThat(dataSource).matchesSnapshot(Path.of("src/test/resources/esquema.snapshot"));
}
```

Cuando algo falla, el mensaje dice qué y dónde:

```
2 problemas en el esquema:
  - La tabla 'log_eventos' no tiene llave primaria.
  - La llave foránea pedidos[cliente_id] -> clientes no tiene índice: los JOIN y los DELETE en clientes recorrerán toda la tabla.
```

### Snapshots

La primera ejecución crea el archivo; las siguientes comparan. Un snapshot se ve así:

```
# schemaguard snapshot v1

table clientes
  column id BIGINT not null auto
  column cedula VARCHAR(10) not null
  column email VARCHAR(120) null
  primary key (id)
  unique index (cedula)

table pedidos
  column id BIGINT not null auto
  column cliente_id BIGINT not null
  primary key (id)
  foreign key (cliente_id) -> clientes (id)
  index (cliente_id)
```

Nombres en minúsculas, tipos normalizados (`CHARACTER VARYING` → `VARCHAR`, `int4` → `INTEGER`, `NUMERIC` →
`DECIMAL`...) y sin los nombres de índices o restricciones que genera el motor, para que el diff sea legible
en un PR. Si el cambio es intencional:

```bash
mvn test -Dschemaguard.updateSnapshots=true
# o SCHEMAGUARD_UPDATE_SNAPSHOTS=true
```

### Sin aserciones

`SchemaReader.read(connection)` devuelve un `Schema` con `Table`, `Column`, `ForeignKey` e `Index` (records
inmutables), y `SchemaLint` devuelve listas de problemas, por si quieres generar tus propios reportes.

## Ideas de uso

- Una prueba de integración con Testcontainers que corre tus migraciones Flyway/Liquibase y luego valida el
  esquema y el snapshot.
- Revisar en CI que ninguna migración deje una llave foránea sin índice.

## Desarrollo

Requiere Java 17+ y Maven.

```bash
mvn verify
```

---

## English summary

**schemaguard-j** is a zero-dependency Java 17 library to validate database schemas in tests through plain JDBC
metadata. It offers fluent assertions (tables, columns, types, nullability, primary/foreign keys, indexes),
best-practice rules (every table has a primary key, every foreign key is indexed, snake_case names) and
git-friendly schema snapshots that fail with a readable diff when a migration changes the schema unexpectedly.
Failures are plain `AssertionError`s, so it works with JUnit, TestNG or anything else. MIT licensed.
