package com.example.appservicesce.data;

import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NetworkError;
import com.android.volley.NoConnectionError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.TimeoutError;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.example.appservicesce.config.TerminalConfig;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Unico punto de salida HTTP del APK (ver {@code specs/000-canon/backend-contract.md}).
 *
 * <p>Compone la URL final a partir de {@link TerminalConfig#getBaseUrl()} + ruta fija
 * {@code /api/v1/articulo} + query params. Adjunta siempre {@code Authorization: Bearer}
 * y {@code Accept: application/json}. No reintenta automaticamente; el operador reintenta
 * manualmente. Nunca loguea el token.
 */
public final class ApiOdooClient {

    private static final String ARTICULO_PATH = "/api/v1/articulo";
    // Timeout por intento. 15s absorbe el cold-start tipico de Laravel + Sanctum
    // (autoload, boot PHP-FPM, handshake TLS) cuando la terminal acaba de abrir la
    // app o de guardar la configuracion y dispara el primer scan. En requests
    // posteriores (backend caliente) responde en <1s y el 15s nunca se consume.
    private static final int TIMEOUT_MS = 15_000;
    // Un reintento transparente al operador: si el primer intento timeoutea por
    // cold-start, el segundo encuentra el backend ya despierto y resuelve sin que
    // el usuario tenga que volver a escanear. Antes estaba en 0 y cualquier blip
    // de WiFi o PHP-FPM durmiendo se traducia en "Fallo de red" que confundia al
    // operador (reintentaba a mano 2-3 veces y "misteriosamente" recien ahi anda).
    private static final int MAX_RETRIES = 1;
    private static final float BACKOFF_MULT = 1f;

    private final RequestQueue queue;

    public ApiOdooClient(RequestQueue queue) {
        this.queue = queue;
    }

    private static final String LOG_TAG = "ApiOdooClient";

    public void getArticulo(final TerminalConfig config, QueryParams params, final Callback<RequestOutcome> callback) {
        final String url = buildUrl(config.getBaseUrl(), params);
        final String token = config.getToken();
        android.util.Log.i(LOG_TAG, "GET " + url);

        StringRequest request = new StringRequest(
                Request.Method.GET,
                url,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        int len = response == null ? 0 : response.length();
                        String head = response == null ? "" : response.substring(0, Math.min(200, response.length()));
                        android.util.Log.i(LOG_TAG, "200 OK body(" + len + "ch): " + head);
                        callback.onResult(new RequestOutcome.HttpResponse(200, response));
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        int status = error.networkResponse == null ? -1 : error.networkResponse.statusCode;
                        android.util.Log.w(LOG_TAG, "HTTP error status=" + status + " cause=" + (error.getCause() == null ? error.toString() : error.getCause().toString()));
                        callback.onResult(classify(error));
                    }
                }) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                Map<String, String> headers = new HashMap<>(2);
                headers.put("Authorization", "Bearer " + token);
                headers.put("Accept", "application/json");
                return headers;
            }
        };

        request.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_MS, MAX_RETRIES, BACKOFF_MULT));
        queue.add(request);
    }

    static String buildUrl(String baseUrl, QueryParams params) {
        String normalized = normalizeBaseUrl(baseUrl);
        StringBuilder sb = new StringBuilder(normalized).append(ARTICULO_PATH);
        sb.append('?');
        appendParam(sb, "code_bar", params.getCodeBar() == null ? "" : params.getCodeBar(), false);
        appendParam(sb, "pos_config_id", Integer.toString(params.getPosConfigId()), true);
        int tam = params.getIdTam() == null ? -1 : params.getIdTam();
        int col = params.getIdCol() == null ? -1 : params.getIdCol();
        appendParam(sb, "idTam", Integer.toString(tam), true);
        appendParam(sb, "idCol", Integer.toString(col), true);
        return sb.toString();
    }

    private static void appendParam(StringBuilder sb, String name, String value, boolean prependAmp) {
        if (prependAmp) sb.append('&');
        sb.append(name).append('=').append(urlEncode(value));
    }

    private static String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            // UTF-8 esta siempre disponible; nunca cae aqui.
            return value;
        }
    }

    private static String normalizeBaseUrl(String baseUrl) {
        if (baseUrl == null) return "";
        String b = baseUrl.trim();
        while (b.endsWith("/")) {
            b = b.substring(0, b.length() - 1);
        }
        return b;
    }

    private static RequestOutcome classify(VolleyError error) {
        if (error instanceof TimeoutError
                || error instanceof NoConnectionError
                || error instanceof NetworkError) {
            return new RequestOutcome.NetworkFailure(error);
        }
        if (error.networkResponse != null) {
            int status = error.networkResponse.statusCode;
            String body = "";
            if (error.networkResponse.data != null) {
                try {
                    body = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                } catch (Exception ignored) {
                    body = "";
                }
            }
            return new RequestOutcome.HttpResponse(status, body);
        }
        return new RequestOutcome.NetworkFailure(error);
    }
}
