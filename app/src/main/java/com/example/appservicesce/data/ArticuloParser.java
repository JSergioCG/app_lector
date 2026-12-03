package com.example.appservicesce.data;

import com.example.appservicesce.model.Articulo;
import com.example.appservicesce.model.Disponibilidad;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Deserializa el body del backend en un {@link Articulo}.
 *
 * <p>Reglas (ver {@code specs/001-app_lector_integracion_api_odoo/data-model.md}):
 * <ul>
 *   <li>{@code disponibles} es un string JSON embebido; se deserializa en dos pasos.</li>
 *   <li>Campos opcionales ausentes o nulos devuelven {@code null} sin fallar.</li>
 *   <li>Campos criticos ausentes lanzan {@link ParseException}: {@code artNombre}
 *       cuando {@code artId != null}; {@code lotCodigoBarras} siempre.</li>
 *   <li>Si un elemento de {@code disponibles} no trae {@code pos_config_id}, queda con
 *       {@code posConfigId = null}; NO lanza.</li>
 * </ul>
 */
public final class ArticuloParser {

    public Articulo parse(String body) throws ParseException {
        if (body == null || body.isEmpty()) {
            throw new ParseException("Respuesta vacia");
        }
        JSONObject root;
        try {
            root = new JSONObject(body);
        } catch (JSONException e) {
            throw new ParseException("Respuesta no es JSON", e);
        }

        Integer artId = optInteger(root, "artId");
        String lotCodigoBarras = optString(root, "lotCodigoBarras");
        if (lotCodigoBarras == null) {
            throw new ParseException("Falta lotCodigoBarras en la respuesta");
        }

        String artNombre = optString(root, "artNombre");
        if (artId != null && artNombre == null) {
            throw new ParseException("Falta artNombre para un articulo encontrado");
        }

        List<Disponibilidad> disponibles = parseDisponibles(root);

        return new Articulo(
                artId,
                artNombre,
                optString(root, "modNombre"),
                optString(root, "catNombre"),
                optString(root, "subNombre"),
                optString(root, "pveNombre"),
                optString(root, "mafNombre"),
                optString(root, "matNombre"),
                optString(root, "colNombre"),
                optString(root, "tamNombre"),
                optString(root, "cofNombre"),
                optInteger(root, "almId"),
                optString(root, "almNombre"),
                optDouble(root, "stock"),
                optDouble(root, "caaPrecio"),
                optDouble(root, "caaPrecioOferta"),
                optString(root, "basedatos"),
                optString(root, "image_src"),
                lotCodigoBarras,
                disponibles);
    }

    private List<Disponibilidad> parseDisponibles(JSONObject root) throws ParseException {
        if (root.isNull("disponibles")) {
            return new ArrayList<>();
        }
        // El contrato canonico dice "string JSON embebido" (compat legacy), pero el
        // backend puede devolverlo tambien como array nativo si en algun momento se
        // deja de respetar ese detalle. Soportamos las dos formas para no romper.
        JSONArray array;
        Object raw = root.opt("disponibles");
        if (raw instanceof JSONArray) {
            array = (JSONArray) raw;
        } else {
            String embedded;
            try {
                embedded = root.getString("disponibles");
            } catch (JSONException e) {
                throw new ParseException("Campo disponibles con tipo inesperado", e);
            }
            if (embedded.trim().isEmpty()) {
                return new ArrayList<>();
            }
            try {
                array = new JSONArray(embedded);
            } catch (JSONException e) {
                throw new ParseException("Campo disponibles no es un array JSON", e);
            }
        }
        List<Disponibilidad> out = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj;
            try {
                obj = array.getJSONObject(i);
            } catch (JSONException e) {
                throw new ParseException("Elemento " + i + " de disponibles no es objeto", e);
            }
            out.add(new Disponibilidad(
                    optInteger(obj, "almId"),
                    optString(obj, "almNombre"),
                    optInteger(obj, "pos_config_id"),
                    optInteger(obj, "tamId"),
                    optString(obj, "tamNombre"),
                    optInteger(obj, "colId"),
                    optString(obj, "colNombre"),
                    optDouble(obj, "stock"),
                    optString(obj, "lotCodigoBarras")));
        }
        return out;
    }

    private static String optString(JSONObject obj, String key) {
        if (obj.isNull(key)) return null;
        return obj.optString(key, null);
    }

    private static Integer optInteger(JSONObject obj, String key) {
        if (obj.isNull(key)) return null;
        try {
            return obj.getInt(key);
        } catch (JSONException e) {
            try {
                String s = obj.getString(key);
                if (s == null || s.isEmpty()) return null;
                return Integer.parseInt(s);
            } catch (JSONException | NumberFormatException ignored) {
                return null;
            }
        }
    }

    private static Double optDouble(JSONObject obj, String key) {
        if (obj.isNull(key)) return null;
        try {
            return obj.getDouble(key);
        } catch (JSONException e) {
            try {
                String s = obj.getString(key);
                if (s == null || s.isEmpty()) return null;
                return Double.parseDouble(s);
            } catch (JSONException | NumberFormatException ignored) {
                return null;
            }
        }
    }
}
