package com.example.appservicesce.data;

import com.example.appservicesce.model.Articulo;
import com.example.appservicesce.model.Disponibilidad;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class ArticuloParserTest {

    private ArticuloParser parser;

    @Before
    public void setUp() {
        parser = new ArticuloParser();
    }

    @Test
    public void parsesHappyPathWithFourDisponibilidades() throws Exception {
        Articulo a = parser.parse(fixture("articulo_ok.json"));
        assertEquals(Integer.valueOf(123), a.getArtId());
        assertEquals("ROSA VITA", a.getArtNombre());
        assertEquals("Brasier amplia cobertura", a.getModNombre());
        assertEquals("Patio Design", a.getCatNombre());
        assertEquals(Double.valueOf(1539d), a.getCaaPrecio());
        assertEquals(Double.valueOf(2250d), a.getCaaPrecioOferta());
        assertEquals(4, a.getDisponibles().size());
        Disponibilidad first = a.getDisponibles().get(0);
        assertEquals("VENTURA MALL", first.getAlmNombre());
        assertEquals(Integer.valueOf(37), first.getPosConfigId());
        assertEquals("NEGRO", first.getColNombre());
        assertEquals("77IAR00001", first.getLotCodigoBarras());
    }

    @Test
    public void nullCaaPrecioOfertaParsesAsNull() throws Exception {
        Articulo a = parser.parse(fixture("articulo_sin_oferta.json"));
        assertNull(a.getCaaPrecioOferta());
        assertEquals(Double.valueOf(1539d), a.getCaaPrecio());
    }

    @Test
    public void articuloNoEncontradoLeavesArtIdNull() throws Exception {
        Articulo a = parser.parse(fixture("articulo_no_encontrado.json"));
        assertNull(a.getArtId());
        assertFalse(a.isFound());
        assertEquals("999NOEXISTE00", a.getLotCodigoBarras());
        assertEquals(0, a.getDisponibles().size());
    }

    @Test
    public void disponibilidadWithoutPosConfigIdLeavesFieldNull() throws Exception {
        Articulo a = parser.parse(fixture("articulo_disponibilidad_sin_pos_config_id.json"));
        assertEquals(1, a.getDisponibles().size());
        assertNull("pos_config_id missing must remain null, not fail", a.getDisponibles().get(0).getPosConfigId());
    }

    @Test
    public void malformedDisponiblesStringThrowsParseException() {
        String body = "{\"artId\":1,\"artNombre\":\"X\",\"lotCodigoBarras\":\"X000000000000\",\"disponibles\":\"not-a-json-array\"}";
        try {
            parser.parse(body);
            fail("Should have thrown ParseException");
        } catch (ParseException e) {
            assertTrue(e.getMessage() == null || e.getMessage().toLowerCase().contains("disponibles"));
        }
    }

    @Test
    public void missingLotCodigoBarrasThrows() {
        String body = "{\"artId\":1,\"artNombre\":\"X\"}";
        try {
            parser.parse(body);
            fail("Should have thrown ParseException");
        } catch (ParseException expected) {
        }
    }

    @Test
    public void foundArticleWithoutArtNombreThrows() {
        String body = "{\"artId\":1,\"lotCodigoBarras\":\"X000000000000\",\"disponibles\":\"[]\"}";
        try {
            parser.parse(body);
            fail("Should have thrown ParseException");
        } catch (ParseException expected) {
        }
    }

    @Test
    public void emptyBodyThrows() {
        try {
            parser.parse("");
            fail("Should have thrown ParseException");
        } catch (ParseException expected) {
        }
    }

    private static String fixture(String name) throws IOException {
        InputStream in = ArticuloParserTest.class.getClassLoader().getResourceAsStream("fixtures/" + name);
        if (in == null) throw new IOException("fixture not found: " + name);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
