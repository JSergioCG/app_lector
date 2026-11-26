package com.example.appservicesce.data;

import com.example.appservicesce.model.Articulo;

import java.util.Collections;
import java.util.List;

/**
 * Estado de una consulta al backend. Es un tipo suma (sellado por convencion) con cuatro
 * subclases: {@link Idle}, {@link Loading}, {@link Result}, {@link Error}.
 *
 * <p>Ver {@code specs/001-app_lector_integracion_api_odoo/data-model.md}.
 */
public abstract class QueryState {

    private QueryState() {
    }

    public enum ErrorKind {
        ARTICLE_NOT_FOUND,
        NETWORK_FAILURE,
        AUTHENTICATION_REJECTED,
        BACKEND_UNAVAILABLE,
        CONFIGURATION_INCOMPLETE,
        PARSE_FAILURE
    }

    public static final class Idle extends QueryState {
        public static final Idle INSTANCE = new Idle();
        private Idle() {}
    }

    public static final class Loading extends QueryState {
        public static final Loading INSTANCE = new Loading();
        private Loading() {}
    }

    public static final class Result extends QueryState {
        private final Articulo articulo;

        public Result(Articulo articulo) {
            this.articulo = articulo;
        }

        public Articulo getArticulo() { return articulo; }
    }

    public static final class Error extends QueryState {
        private final ErrorKind kind;
        private final List<String> missingFields;

        public Error(ErrorKind kind) {
            this(kind, Collections.<String>emptyList());
        }

        public Error(ErrorKind kind, List<String> missingFields) {
            this.kind = kind;
            this.missingFields = missingFields == null ? Collections.<String>emptyList()
                    : Collections.unmodifiableList(missingFields);
        }

        public ErrorKind getKind() { return kind; }
        public List<String> getMissingFields() { return missingFields; }
    }
}
