package io.github.rekol08.schemaguard;

/** Error al leer los metadatos de la base de datos. */
public class SchemaReadException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SchemaReadException(String message, Throwable cause) {
        super(message + ": " + cause.getMessage(), cause);
    }
}
