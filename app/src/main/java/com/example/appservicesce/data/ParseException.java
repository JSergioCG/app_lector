package com.example.appservicesce.data;

/**
 * Lanzada por {@link ArticuloParser} cuando el body del backend no cumple el contrato
 * esperado. Mensaje describe el motivo para facilitar diagnostico; nunca incluye datos
 * sensibles como tokens.
 */
public class ParseException extends Exception {

    public ParseException(String message) {
        super(message);
    }

    public ParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
