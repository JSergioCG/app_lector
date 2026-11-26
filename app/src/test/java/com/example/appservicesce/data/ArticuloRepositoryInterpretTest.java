package com.example.appservicesce.data;

import org.junit.Before;
import org.junit.Test;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Pruebas puras del clasificador de RequestOutcome -> QueryState dentro del repositorio.
 * No dependen de Robolectric porque no tocan ConfigStore ni ApiOdooClient reales.
 */
public class ArticuloRepositoryInterpretTest {

    private ArticuloRepository repo;

    @Before
    public void setUp() {
        repo = new ArticuloRepository(null, null, new ArticuloParser());
    }

    @Test
    public void networkFailureMapsToNetworkFailure() {
        QueryState s = repo.interpret(new RequestOutcome.NetworkFailure(new IOException("down")));
        assertTrue(s instanceof QueryState.Error);
        assertEquals(QueryState.ErrorKind.NETWORK_FAILURE, ((QueryState.Error) s).getKind());
    }

    @Test
    public void http401MapsToAuthenticationRejected() {
        QueryState s = repo.interpret(new RequestOutcome.HttpResponse(401, "{}"));
        assertEquals(QueryState.ErrorKind.AUTHENTICATION_REJECTED, ((QueryState.Error) s).getKind());
    }

    @Test
    public void http500MapsToBackendUnavailable() {
        QueryState s = repo.interpret(new RequestOutcome.HttpResponse(502, ""));
        assertEquals(QueryState.ErrorKind.BACKEND_UNAVAILABLE, ((QueryState.Error) s).getKind());
    }

    @Test
    public void http422MapsToBackendUnavailableAsDocumentedDebt() {
        QueryState s = repo.interpret(new RequestOutcome.HttpResponse(422, "{\"errors\":[]}"));
        assertEquals(QueryState.ErrorKind.BACKEND_UNAVAILABLE, ((QueryState.Error) s).getKind());
    }

    @Test
    public void http200WithArtIdNullMapsToArticleNotFound() {
        String body = "{\"artId\":null,\"lotCodigoBarras\":\"999NOEXISTE00\",\"disponibles\":\"[]\"}";
        QueryState s = repo.interpret(new RequestOutcome.HttpResponse(200, body));
        assertEquals(QueryState.ErrorKind.ARTICLE_NOT_FOUND, ((QueryState.Error) s).getKind());
    }

    @Test
    public void http200WithValidArticleMapsToResult() {
        String body = "{\"artId\":1,\"artNombre\":\"X\",\"lotCodigoBarras\":\"ABC0000000001\",\"disponibles\":\"[]\"}";
        QueryState s = repo.interpret(new RequestOutcome.HttpResponse(200, body));
        assertTrue(s instanceof QueryState.Result);
        assertNotNull(((QueryState.Result) s).getArticulo());
    }

    @Test
    public void http200WithUnparseableBodyMapsToParseFailure() {
        QueryState s = repo.interpret(new RequestOutcome.HttpResponse(200, "<html>oops</html>"));
        assertEquals(QueryState.ErrorKind.PARSE_FAILURE, ((QueryState.Error) s).getKind());
    }
}
