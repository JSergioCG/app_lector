# Contratos internos — Interfaces Java del APK

Este documento describe las interfaces Java que separan las capas del APK. Ninguna firma incluye código ejecutable; son especificaciones de contrato para que las tareas de implementación (fase 2) puedan escribirse contra ellas.

## `ApiOdooClient`

Único punto de salida HTTP del APK (constitución §13 — single centralized HTTP client abstraction).

### Responsabilidades

- Construir la URL final (ver [http-articulo.md](http-articulo.md) §Normalización de URL).
- Adjuntar el header `Authorization: Bearer <token>` (FR-002).
- Adjuntar el header `Accept: application/json`.
- Enviar la petición vía Volley (`StringRequest` o `JsonObjectRequest`).
- Devolver un `RequestOutcome` que distingue éxito HTTP, error HTTP, error de red, y timeout — **sin interpretar el body**. La interpretación pertenece al Repositorio + Parser.

### Signatura (pseudocódigo, no implementación)

```
interface ApiOdooClient {
    void getArticulo(TerminalConfig config, QueryParams params, Callback<RequestOutcome> cb);
}
```

- `config` → provee `baseUrl` y `token`.
- `params` → provee `code_bar`, `pos_config_id`, `idTam`, `idCol`.
- `cb` → recibe un `RequestOutcome` en el main thread.

`RequestOutcome` es un objeto suma:
- `RequestOutcome.HttpResponse(int status, String body)` — se completó la request con una respuesta HTTP.
- `RequestOutcome.NetworkFailure(Throwable cause)` — no se alcanzó al backend (DNS, timeout, red caída).
- `RequestOutcome.Cancelled` — opcional; el repositorio canceló (p. ej. operador dispara nueva consulta antes de que la anterior termine).

### Prohibiciones

- No puede ser invocado desde Activities/Fragments directamente (constitución §13).
- No puede loguear el token (FR-016).
- No reintenta automáticamente. El reintento es decisión del operador (manual) o de features futuras.

## `ArticuloRepository`

Fachada de dominio entre la UI y la capa HTTP + parseo.

### Signatura

```
interface ArticuloRepository {
    void consultar(QueryParams params, Callback<QueryState> cb);
}
```

### Flujo interno

1. Lee `TerminalConfig` desde `ConfigStore`.
2. Si `!config.isComplete()` → `cb.onResult(new QueryState.Error(CONFIGURATION_INCOMPLETE, config.missingFields()))`. No invoca `ApiOdooClient`.
3. Invoca `apiOdooClient.getArticulo(config, params, outcome -> ...)`.
4. En el callback de `ApiOdooClient`:
   - `NetworkFailure` → `QueryState.Error(NETWORK_FAILURE)`.
   - `HttpResponse(401, _)` → `QueryState.Error(AUTHENTICATION_REJECTED)`.
   - `HttpResponse(status in 500..599, _)` → `QueryState.Error(BACKEND_UNAVAILABLE)`.
   - `HttpResponse(422, _)` → `QueryState.Error(BACKEND_UNAVAILABLE)` (subcategoría, ver [http-articulo.md](http-articulo.md) §Responses de error).
   - `HttpResponse(status in 200..299, body)`:
     - `parser.parse(body)` → `Articulo articulo`.
     - Si `articulo.artId == null` → `QueryState.Error(ARTICLE_NOT_FOUND)`.
     - Sino → `QueryState.Result(articulo)`.
     - Si el parser lanza → `QueryState.Error(PARSE_FAILURE)`.
   - `HttpResponse(status otro)` → `QueryState.Error(BACKEND_UNAVAILABLE)` (fallback).

## `ArticuloParser`

Deserializa el string del body HTTP en un `Articulo`.

### Signatura

```
interface ArticuloParser {
    Articulo parse(String jsonBody) throws ParseException;
}
```

### Reglas

- Usa `org.json.JSONObject`/`JSONArray` (R-004).
- Deserializa `disponibles` en dos pasos (FR-006).
- Tolera campos ausentes salvo los críticos declarados en [data-model.md](../data-model.md) §Reglas de parseo.
- Lanza `ParseException` (no `JSONException` crudo; se envuelve) con el motivo específico para facilitar el diagnóstico.

## `ConfigStore`

Persiste y lee `TerminalConfig`.

### Signatura

```
interface ConfigStore {
    TerminalConfig read();
    void write(TerminalConfig config);
    void clear();
}
```

### Implementación esperada

- Dos `SharedPreferences`:
  - `app_lector_config` (claro): `base_url`, `pos_config_id`.
  - `app_lector_secure` (cifrado, `EncryptedSharedPreferences` con `MasterKey` basada en `KeyGenParameterSpec` default): `bearer_token`.
- `clear()` existe para la pantalla de configuración (opción "borrar" si se agrega) y para tests.

### Prohibiciones

- No logueá valores. No incluye el token en `toString`.
- No expone las instancias crudas de `SharedPreferences` a la UI.

## `QueryState`

Ver [data-model.md](../data-model.md) §Transiciones de estado — `QueryState`. Es un tipo suma Java (sellado por convención con subclases en el mismo archivo).

## Network Security Config

Archivo `res/xml/network_security_config.xml`.

### Objetivo

Expresar FR-015: HTTPS libre; HTTP solo contra hosts explícitamente permitidos; `localhost` / `127.0.0.1` / `10.0.2.2` solo en debug.

### Estructura esperada

```
<network-security-config>
    <base-config cleartextTrafficPermitted="false">
        <trust-anchors>
            <certificates src="system" />
        </trust-anchors>
    </base-config>

    <!-- Hosts de sucursales de Casa Elena permitidos por HTTP (ejemplos; concretos los agrega provisioning) -->
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="false">192.168.1.100</domain>
        <!-- ... más hosts concretos de sucursal según provisioning ... -->
    </domain-config>

    <!-- Solo en debug (resource overlay en src/debug/res/xml/network_security_config.xml) -->
    <domain-config cleartextTrafficPermitted="true">
        <domain>127.0.0.1</domain>
        <domain>localhost</domain>
        <domain>10.0.2.2</domain>
    </domain-config>
</network-security-config>
```

### Procedimiento de implementación

- El archivo base (`src/main/res/xml/network_security_config.xml`) declara la política para release.
- Se overrea en `src/debug/res/xml/network_security_config.xml` con los hosts de desarrollo.
- `AndroidManifest.xml` usa `android:networkSecurityConfig="@xml/network_security_config"` + `android:usesCleartextTraffic="false"`.
- La lista de hosts de sucursal reales la ingresa el técnico; para esta feature se deja plantilla con uno o dos placeholders y se documenta cómo editarla en [quickstart.md](../quickstart.md).

## Debug gating

- Flag: `BuildConfig.DEBUG` (generado automáticamente por AGP; `true` en `debug`, `false` en `release`).
- Uso en `PrincipalActivity`:
  - El bloque que invoca `textCodeBar.setText("294672I24R611")` queda envuelto en `if (BuildConfig.DEBUG) { ... }`.
  - Cualquier otro helper que se considere temporal debe seguir la misma regla.

## Pantalla de configuración

- `ActivityConfig` existente se amplía.
- Nuevos widgets:
  - `EditText` para base URL (con validación en save).
  - `EditText` para `pos_config_id` (input numérico).
  - `EditText` para token con `inputType=textPassword` por default y un botón/toggle "Mostrar" para revelarlo (FR-010).
  - Botón "Guardar" dispara `ConfigStore.write(…)` y cierra la Activity.
- Validación: no se habilita "Guardar" si algún campo falla las reglas de R-009 y §Reglas de dominio.
