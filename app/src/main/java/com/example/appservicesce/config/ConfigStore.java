package com.example.appservicesce.config;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Persiste y lee {@link TerminalConfig}.
 *
 * <p>Base URL y {@code pos_config_id} viven en {@code SharedPreferences} planas. El token
 * vive en {@code EncryptedSharedPreferences} respaldadas por Android Keystore. No se
 * loguean valores salvo nombres de claves al depurar errores.
 */
public final class ConfigStore {

    private static final String TAG = "ConfigStore";

    private static final String PREFS_PLAIN = "app_lector_config";
    private static final String PREFS_SECURE = "app_lector_secure";

    private final SharedPreferences plain;
    private final SharedPreferences secure;

    public ConfigStore(Context context) {
        Context app = context.getApplicationContext();
        this.plain = app.getSharedPreferences(PREFS_PLAIN, Context.MODE_PRIVATE);
        this.secure = openSecurePrefs(app);
    }

    public TerminalConfig read() {
        String baseUrl = plain.getString(TerminalConfig.FIELD_BASE_URL, "");
        Integer posConfigId = readPosConfigId();
        String token = secure.getString(TerminalConfig.FIELD_TOKEN, "");
        return new TerminalConfig(baseUrl, token, posConfigId);
    }

    /**
     * Devuelve la configuracion efectiva: la persistida si existe, o los defaults de
     * debug cuando el store esta vacio Y estamos en un build de debug. En release,
     * siempre devuelve lo persistido tal cual (sin defaults).
     */
    public TerminalConfig readWithDebugDefaults(boolean isDebugBuild,
                                                String debugBaseUrl,
                                                Integer debugPosConfigId) {
        TerminalConfig current = read();
        if (!isDebugBuild) return current;
        String baseUrl = current.getBaseUrl() == null || current.getBaseUrl().isEmpty()
                ? debugBaseUrl : current.getBaseUrl();
        Integer posConfigId = (current.getPosConfigId() == null || current.getPosConfigId() <= 0)
                ? debugPosConfigId : current.getPosConfigId();
        return new TerminalConfig(baseUrl, current.getToken(), posConfigId);
    }

    public void write(TerminalConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("config no puede ser null");
        }
        SharedPreferences.Editor plainEditor = plain.edit();
        plainEditor.putString(TerminalConfig.FIELD_BASE_URL, config.getBaseUrl() == null ? "" : config.getBaseUrl());
        if (config.getPosConfigId() == null) {
            plainEditor.remove(TerminalConfig.FIELD_POS_CONFIG_ID);
        } else {
            plainEditor.putInt(TerminalConfig.FIELD_POS_CONFIG_ID, config.getPosConfigId());
        }
        plainEditor.apply();

        SharedPreferences.Editor secureEditor = secure.edit();
        secureEditor.putString(TerminalConfig.FIELD_TOKEN, config.getToken() == null ? "" : config.getToken());
        secureEditor.apply();
    }

    public void clear() {
        plain.edit().clear().apply();
        secure.edit().clear().apply();
    }

    private Integer readPosConfigId() {
        if (!plain.contains(TerminalConfig.FIELD_POS_CONFIG_ID)) return null;
        try {
            int v = plain.getInt(TerminalConfig.FIELD_POS_CONFIG_ID, -1);
            return v > 0 ? v : null;
        } catch (ClassCastException e) {
            String s = plain.getString(TerminalConfig.FIELD_POS_CONFIG_ID, "");
            if (s == null || s.isEmpty()) return null;
            try {
                int v = Integer.parseInt(s);
                return v > 0 ? v : null;
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
    }

    private SharedPreferences openSecurePrefs(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            return EncryptedSharedPreferences.create(
                    context,
                    PREFS_SECURE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (GeneralSecurityException | IOException e) {
            Log.e(TAG, "No se pudo abrir el almacenamiento cifrado; usando fallback plano", e);
            return context.getSharedPreferences(PREFS_SECURE + "_fallback", Context.MODE_PRIVATE);
        }
    }
}
