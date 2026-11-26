# Contrato HTTP — `GET /api/v1/articulo`

Este documento registra el contrato HTTP exacto que el APK consume en esta feature. El contrato canónico abstracto vive en [specs/000-canon/backend-contract.md](../../000-canon/backend-contract.md); este archivo es su concreción para esta integración.

## Resumen

El APK consume **un único endpoint** del backend `api_odoo`. Lectura; sin mutación.

## Request

```
GET {base_url}/api/v1/articulo
    ?code_bar=<string, requerido>
    &pos_config_id=<int, requerido>
    &idTam=<int, opcional, -1 o ausente = "sin filtro de talla">
    &idCol=<int, opcional, -1 o ausente = "sin filtro de color">
Headers:
    Authorization: Bearer <token>
    Accept: application/json
```

### Parámetros

| Parámetro | Tipo | Origen en el APK | Semántica |
|---|---|---|---|
| `code_bar` | `String` | Campo de texto de barras de la pantalla principal; o `lotCodigoBarras` de un elemento de `disponibles` al refinar. | Código de barras del artículo. |
| `pos_config_id` | `int` | `TerminalConfig.posConfigId` por default; o `Disponibilidad.posConfigId` al tocar un botón de sucursal (FR-021). | Identificador de `pos.config` en Odoo. |
| `idTam` | `int` | `Disponibilidad.tamId` al tocar botón de talla; `-1` o ausente si sin selección. | Filtro de talla (opcional). |
| `idCol` | `int` | `Disponibilidad.colId` al tocar botón de color; `-1` o ausente si sin selección. | Filtro de color (opcional). |

**Parámetros NO enviados por esta feature** (deliberadamente): `id` (checksum legacy), `idAlm` (alias legacy). Ambos retirados del contrato (FR-003).

### Headers

- `Authorization: Bearer <token>` — requerido en toda petición (FR-002). `<token>` proviene de `TerminalConfig.token`.
- `Accept: application/json` — forzado explícitamente para evitar que el backend sirva otro content type (aunque hoy no hay riesgo por el stack Laravel, es higiene).

### Precondiciones del APK antes de enviar

- `TerminalConfig.isComplete() == true`. Si no, el APK no envía nada y transita a `Error(CONFIGURATION_INCOMPLETE)` (FR-014).
- Base URL ha pasado por `R-009` (sin trailing slash, con esquema, sin credenciales embebidas).
- Base URL respeta el Network Security Config efectivo del build type (FR-015): HTTPS libre; HTTP solo contra hosts RFC 1918 declarados en release, más `localhost`/`127.0.0.1`/`10.0.2.2` en debug.

## Response — 200 OK, artículo encontrado

Objeto JSON con los 49 campos del contrato declarado en [BRIEF-FEATURE-B-001.md](../../../BRIEF-FEATURE-B-001.md) §2.2 "Response (200)". Referencia externa; las claves relevantes para esta feature están en [data-model.md](../data-model.md) §Articulo.

Campo crítico de esta feature:

- `disponibles`: **string JSON embebido** (no array nativo). El APK lo deserializa en dos pasos: `getString("disponibles")` → `new JSONArray(...)`. Cada elemento del array debe incluir `pos_config_id` por lo acordado con la sesión `api_odoo` (ver §Dependencia de backend del spec).

Forma de un elemento de `disponibles` (relevante al APK):

```json
{
  "almId": 1,
  "almNombre": "VENTURA MALL",
  "pos_config_id": 37,
  "tamId": 101,
  "tamNombre": "36",
  "colId": 205,
  "colNombre": "NEGRO",
  "lotCodigoBarras": "77IAR00001",
  "stock": 3
}
```

El objeto puede traer más campos (`pveId`, `catId`, `subId`, `modId`, `matId`, `mafId`, `cofId`, `cofNombre`, `camIdExcep`). El APK los ignora.

## Response — 200 OK, artículo no encontrado

Objeto JSON con `artId: null` y solo `lotCodigoBarras` poblado con el `code_bar` enviado. Semántica legacy preservada por el backend (ver canon [backend-contract.md](../../000-canon/backend-contract.md) §Estados de error distinguibles). El APK clasifica este caso como `ARTICLE_NOT_FOUND` (R-010).

## Responses de error

| HTTP | Significado | Cuerpo esperado | Clasificación APK |
|---|---|---|---|
| 401 | Token inválido o ausente | `{"errors":[{"code":"AUTH_MISSING_TOKEN"...,"title":"Unauthenticated","detail":"..."}]}` | `AUTHENTICATION_REJECTED` |
| 422 | Validación fallida (p. ej. `pos_config_id` inexistente/no visible) | Envelope `{"errors":[...]}` | Treat as `BACKEND_UNAVAILABLE` (subcategoría: "backend rechaza la solicitud por validación"). **Deuda**: el canon lista 6 estados y 422 no está entre ellos; se mapea a `BACKEND_UNAVAILABLE` con mensaje auxiliar `"configuración rechazada por el servidor"` para distinguirla del 5xx puro. Formalizar como mejora en feature posterior. |
| 5xx | Error servidor | Contenido variable | `BACKEND_UNAVAILABLE` |
| sin respuesta (timeout / IO) | Red caída | — | `NETWORK_FAILURE` |
| 2xx con body no interpretable | Backend respondió pero el cuerpo rompe contrato | Variable | `PARSE_FAILURE` |

## Normalización de URL

El `ApiOdooClient` compone la URL así:

```
<baseUrl sin trailing slash> + "/api/v1/articulo" + "?" + querystring
```

- `baseUrl` viene del `TerminalConfig`.
- `querystring` se arma con `Uri.Builder.appendQueryParameter(...)`. Nunca por concatenación manual (OWASP §Injection, §Input Validation).

## Referencia externa — BRIEF completo

Para los 49 campos del response con su mapeo a Odoo, ver [BRIEF-FEATURE-B-001.md](../../../BRIEF-FEATURE-B-001.md). Esa referencia es información de dominio; este archivo (y el canon) son el contrato que esta feature promete respetar.
