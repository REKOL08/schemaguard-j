package io.github.rekol08.schemaguard;

import java.util.List;

/** Falla de una aserción de esquema. Extiende {@link AssertionError}, así que funciona con cualquier framework. */
public class SchemaAssertionError extends AssertionError {

    private static final long serialVersionUID = 1L;

    private final transient List<String> problems;

    public SchemaAssertionError(List<String> problems) {
        super(format(problems));
        this.problems = List.copyOf(problems);
    }

    public SchemaAssertionError(String problem) {
        this(List.of(problem));
    }

    public List<String> problems() {
        return problems;
    }

    private static String format(List<String> problems) {
        if (problems.size() == 1) {
            return problems.get(0);
        }
        StringBuilder sb = new StringBuilder(problems.size() + " problemas en el esquema:");
        for (String p : problems) {
            sb.append("\n  - ").append(p);
        }
        return sb.toString();
    }
}
