package com.example.appservicesce.data;

import android.util.Log;

import com.example.appservicesce.config.ConfigStore;
import com.example.appservicesce.config.TerminalConfig;
import com.example.appservicesce.model.Articulo;

import java.util.List;

/**
 * Fachada de dominio entre la UI y la capa HTTP + parseo.
 *
 * <p>Flujo: lee {@link TerminalConfig} desde {@link ConfigStore}; si esta incompleta
 * emite {@code CONFIGURATION_INCOMPLETE} sin red; sino delega a {@link ApiOdooClient}
 * y clasifica el {@link RequestOutcome} en un {@link QueryState}.
 */
public final class ArticuloRepository {

    private final ConfigStore configStore;
    private final ApiOdooClient client;
    private final ArticuloParser parser;

    public ArticuloRepository(ConfigStore configStore, ApiOdooClient client, ArticuloParser parser) {
        this.configStore = configStore;
        this.client = client;
        this.parser = parser;
    }

    public void consultar(QueryParams params, final Callback<QueryState> callback) {
        final TerminalConfig config = configStore.read();
        List<String> missing = config.missingFields();
        if (!missing.isEmpty()) {
            callback.onResult(new QueryState.Error(QueryState.ErrorKind.CONFIGURATION_INCOMPLETE, missing));
            return;
        }
        callback.onResult(QueryState.Loading.INSTANCE);
        client.getArticulo(config, params, new Callback<RequestOutcome>() {
            @Override
            public void onResult(RequestOutcome outcome) {
                callback.onResult(interpret(outcome));
            }
        });
    }

    QueryState interpret(RequestOutcome outcome) {
        if (outcome instanceof RequestOutcome.NetworkFailure) {
            return new QueryState.Error(QueryState.ErrorKind.NETWORK_FAILURE);
        }
        RequestOutcome.HttpResponse http = (RequestOutcome.HttpResponse) outcome;
        int status = http.getStatus();
        if (status == 401) {
            return new QueryState.Error(QueryState.ErrorKind.AUTHENTICATION_REJECTED);
        }
        if (status >= 500 && status <= 599) {
            return new QueryState.Error(QueryState.ErrorKind.BACKEND_UNAVAILABLE);
        }
        if (status == 422) {
            return new QueryState.Error(QueryState.ErrorKind.BACKEND_UNAVAILABLE);
        }
        if (status >= 200 && status <= 299) {
            try {
                Articulo articulo = parser.parse(http.getBody());
                if (!articulo.isFound()) {
                    return new QueryState.Error(QueryState.ErrorKind.ARTICLE_NOT_FOUND);
                }
                return new QueryState.Result(articulo);
            } catch (ParseException e) {
                String body = http.getBody();
                String head = body == null ? "" : body.substring(0, Math.min(500, body.length()));
                Log.e("ArticuloRepository", "ParseException: " + e.getMessage() + " | body head: " + head, e);
                return new QueryState.Error(QueryState.ErrorKind.PARSE_FAILURE);
            }
        }
        return new QueryState.Error(QueryState.ErrorKind.BACKEND_UNAVAILABLE);
    }
}
