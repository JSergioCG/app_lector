package com.example.appservicesce.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Value object inmutable con la configuracion persistida de la terminal.
 *
 * <p>Ver {@code specs/001-app_lector_integracion_api_odoo/data-model.md} para las reglas
 * de validacion. {@link #toString()} enmascara el token.
 */
public final class TerminalConfig {

    public static final String FIELD_BASE_URL = "base_url";
    public static final String FIELD_TOKEN = "bearer_token";
    public static final String FIELD_POS_CONFIG_ID = "pos_config_id";

    private final String baseUrl;
    private final String token;
    private final Integer posConfigId;

    public TerminalConfig(String baseUrl, String token, Integer posConfigId) {
        this.baseUrl = baseUrl == null ? "" : baseUrl;
        this.token = token == null ? "" : token;
        this.posConfigId = posConfigId;
    }

    public static TerminalConfig empty() {
        return new TerminalConfig("", "", null);
    }

    public String getBaseUrl() { return baseUrl; }
    public String getToken() { return token; }
    public Integer getPosConfigId() { return posConfigId; }

    public boolean isComplete() {
        return missingFields().isEmpty();
    }

    public List<String> missingFields() {
        List<String> missing = new ArrayList<>(3);
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            missing.add(FIELD_BASE_URL);
        }
        if (token == null || token.isEmpty()) {
            missing.add(FIELD_TOKEN);
        }
        if (posConfigId == null || posConfigId <= 0) {
            missing.add(FIELD_POS_CONFIG_ID);
        }
        return Collections.unmodifiableList(missing);
    }

    @Override
    public String toString() {
        String tokenRepr = token == null || token.isEmpty() ? "" : "[redacted]";
        return "TerminalConfig{baseUrl='" + baseUrl + "', token=" + tokenRepr + ", posConfigId=" + posConfigId + "}";
    }
}
