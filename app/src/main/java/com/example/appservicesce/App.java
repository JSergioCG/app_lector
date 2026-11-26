package com.example.appservicesce;

import android.app.Application;

import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;
import com.example.appservicesce.config.ConfigStore;
import com.example.appservicesce.data.ApiOdooClient;
import com.example.appservicesce.data.ArticuloParser;
import com.example.appservicesce.data.ArticuloRepository;

/**
 * Entrada del APK. Inicializa las dependencias compartidas (RequestQueue de Volley,
 * ConfigStore, ApiOdooClient, ArticuloRepository) y las expone por getters para que
 * las Activities puedan tomarlas sin frameworks de inyeccion.
 */
public class App extends Application {

    private static App instance;

    private RequestQueue requestQueue;
    private ConfigStore configStore;
    private ApiOdooClient apiOdooClient;
    private ArticuloRepository articuloRepository;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        requestQueue = Volley.newRequestQueue(getApplicationContext());
        configStore = new ConfigStore(getApplicationContext());
        apiOdooClient = new ApiOdooClient(requestQueue);
        articuloRepository = new ArticuloRepository(configStore, apiOdooClient, new ArticuloParser());
    }

    public static App getInstance() {
        return instance;
    }

    public RequestQueue getRequestQueue() { return requestQueue; }
    public ConfigStore getConfigStore() { return configStore; }
    public ApiOdooClient getApiOdooClient() { return apiOdooClient; }
    public ArticuloRepository getArticuloRepository() { return articuloRepository; }
}
