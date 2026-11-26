package com.example.appservicesce.data;

/**
 * Resultado crudo de una peticion HTTP, sin interpretar el body. Es un tipo suma con dos
 * subclases: {@link HttpResponse} para una respuesta recibida (cualquier status), y
 * {@link NetworkFailure} para fallos antes o durante la transferencia.
 */
public abstract class RequestOutcome {

    private RequestOutcome() {
    }

    public static final class HttpResponse extends RequestOutcome {
        private final int status;
        private final String body;

        public HttpResponse(int status, String body) {
            this.status = status;
            this.body = body == null ? "" : body;
        }

        public int getStatus() { return status; }
        public String getBody() { return body; }
    }

    public static final class NetworkFailure extends RequestOutcome {
        private final Throwable cause;

        public NetworkFailure(Throwable cause) {
            this.cause = cause;
        }

        public Throwable getCause() { return cause; }
    }
}
