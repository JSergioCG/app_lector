package com.example.appservicesce.data;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ApiOdooClientUrlTest {

    @Test
    public void buildUrlAddsRequiredParamsAndPath() {
        String url = ApiOdooClient.buildUrl(
                "http://10.0.2.2:8000",
                new QueryParams("77IAR00001", 1, null, null));
        assertTrue(url.startsWith("http://10.0.2.2:8000/api/v1/articulo?"));
        assertTrue(url.contains("code_bar=77IAR00001"));
        assertTrue(url.contains("pos_config_id=1"));
        assertTrue(url.contains("idTam=-1"));
        assertTrue(url.contains("idCol=-1"));
        assertFalse("Legacy id must not be sent", url.contains("&id=") || url.contains("?id="));
        assertFalse("Legacy idAlm must not be sent", url.contains("idAlm="));
    }

    @Test
    public void buildUrlStripsTrailingSlashFromBaseUrl() {
        String url = ApiOdooClient.buildUrl(
                "http://10.0.2.2:8000/",
                new QueryParams("ABC", 1, 101, 205));
        assertTrue(url.startsWith("http://10.0.2.2:8000/api/v1/articulo?"));
        assertTrue(url.contains("idTam=101"));
        assertTrue(url.contains("idCol=205"));
    }

    @Test
    public void buildUrlHandlesSeveralTrailingSlashes() {
        String url = ApiOdooClient.buildUrl("http://host///", new QueryParams("X", 2, null, null));
        assertTrue(url.startsWith("http://host/api/v1/articulo?"));
    }
}
