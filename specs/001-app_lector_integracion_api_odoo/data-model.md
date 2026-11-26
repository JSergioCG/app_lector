# Phase 1 — Data Model

Entidades internas del APK y transiciones de estado. Estas entidades no viven en una base de datos; existen en memoria como objetos de dominio (`model/`) o en preferencias locales (`config/`). Nombres de campo del lado de **red** son los del contrato del backend; los de **dominio** son los que el APK usa internamente (mapeo 1:1 salvo donde se indique).

## Entidades de dominio

### `TerminalConfig`

Value object inmutable con la configuración persistida de la terminal.

| Campo | Tipo | Persistencia | Reglas |
|---|---|---|---|
| `baseUrl` | `String` | `SharedPreferences` (clave: `base_url`) | No vacío; debe parsear como `http://…` o `https://…`; sin credenciales embebidas (FR-011). Puede incluir puerto y prefijo de proxy; no incluye la ruta `/api/v1/articulo`. |
| `token` | `String` | `EncryptedSharedPreferences` (clave: `bearer_token`) | No vacío; tratado como opaco; nunca logueado (FR-016). |
| `posConfigId` | `Integer` | `SharedPreferences` (clave: `pos_config_id`) | Entero positivo; identifica la `pos.config` default de la terminal. |

Métodos relevantes:
- `boolean isComplete()` → `true` si los tres campos están poblados y válidos. Pivota el estado `CONFIGURATION_INCOMPLETE`.
- `List<String> missingFields()` → nombres de los campos faltantes, para armar el mensaje de "configuración incompleta" (FR-014).

### `Articulo`

Objeto de dominio del artículo retornado por una consulta exitosa.

| Campo de dominio | Tipo | Fuente (campo de red) | Notas |
|---|---|---|---|
| `artId` | `Integer` (nullable) | `artId` | `null` cuando la respuesta es "artículo no encontrado" (ver §State Classification). |
| `artNombre` | `String` | `artNombre` | |
| `modNombre` | `String` | `modNombre` | |
| `catNombre` | `String` | `catNombre` | |
| `subNombre` | `String` (nullable) | `subNombre` | |
| `pveNombre` | `String` (nullable) | `pveNombre` | |
| `mafNombre` | `String` (nullable) | `mafNombre` | |
| `matNombre` | `String` (nullable) | `matNombre` | |
| `colNombre` | `String` (nullable) | `colNombre` | |
| `tamNombre` | `String` (nullable) | `tamNombre` | |
| `cofNombre` | `String` (nullable) | `cofNombre` | |
| `almId` | `Integer` (nullable) | `almId` | |
| `almNombre` | `String` (nullable) | `almNombre` | |
| `stock` | `Number` (nullable) | `stock` | |
| `caaPrecio` | `Number` (nullable) | `caaPrecio` | |
| `caaPrecioOferta` | `Number` (nullable) | `caaPrecioOferta` | Si es `null`, UI no renderiza badge de oferta (FR del spec Acceptance Scenario 3). |
| `basedatos` | `String` | `basedatos` | Constante `"ODOO"` enviada por el backend. |
| `imageSrc` | `String` (nullable) | `image_src` | URL; UI lo usa para cargar imagen remota. |
| `lotCodigoBarras` | `String` | `lotCodigoBarras` | El mismo `code_bar` del request en la respuesta exitosa; es el único poblado cuando la respuesta es "no encontrado". |
| `disponibles` | `List<Disponibilidad>` | `disponibles` (string JSON embebido) | Deserializado en dos pasos: `getString("disponibles")` → `new JSONArray(…)`. |

Nota: la respuesta completa del backend contiene más campos (`pveId`, `modId`, `cofId`, `mafId`, `artEstado`, `uniId`, `tamId`, `artTipoCosto`, etc.) que el APK **no consume hoy**. El parser los ignora (no falla si están presentes; no falla si están ausentes). Esta tolerancia está documentada en la constitución §13 y en el canon ([backend-contract.md](../000-canon/backend-contract.md) §Compatibilidad del contrato).

### `Disponibilidad`

Fila de la lista de disponibilidades del artículo en las sucursales visibles al lector.

| Campo de dominio | Tipo | Fuente (campo de red) | Notas |
|---|---|---|---|
| `almId` | `Integer` | `almId` | Legacy warehouse id. Pintado por la UI actual. |
| `almNombre` | `String` | `almNombre` | Texto del botón de sucursal. |
| `posConfigId` | `Integer` | `pos_config_id` | **Nuevo campo**: usado para re-consultar esa sucursal cuando el operador toca su botón (FR-021). Ausencia inesperada del campo → el APK muestra el botón pero deshabilita su acción, y registra un warning (sin romper el flujo). |
| `tamId` | `Integer` (nullable) | `tamId` | Para re-consulta con `idTam`. |
| `tamNombre` | `String` (nullable) | `tamNombre` | Texto del botón de talla. |
| `colId` | `Integer` (nullable) | `colId` | Para re-consulta con `idCol`. |
| `colNombre` | `String` (nullable) | `colNombre` | Texto del botón de color. |
| `stock` | `Number` | `stock` | Mostrado junto al botón si la UI lo renderiza. |
| `lotCodigoBarras` | `String` | `lotCodigoBarras` | Permite que la UI, al tocar un botón, re-arme un `code_bar` coherente con esa combinación de variante. |

### `QueryParams`

Value object que la UI construye al disparar una consulta.

| Campo | Tipo | Regla |
|---|---|---|
| `codeBar` | `String` | Requerido. |
| `posConfigId` | `Integer` | Requerido; default = `TerminalConfig.posConfigId`, pero puede ser sobrescrito con el `posConfigId` de un `Disponibilidad` cuando el operador toca otro botón de sucursal. |
| `idTam` | `Integer` (nullable) | Si el operador seleccionó talla, el `tamId` correspondiente; si no, `null` o `-1`. Enviado al backend como `-1` cuando es `null` (el backend acepta ambos como "sin filtro"). |
| `idCol` | `Integer` (nullable) | Análogo a `idTam`. |

## Transiciones de estado — `QueryState`

Representación del estado de la pantalla principal como un tipo-suma. La UI observa cambios y renderiza.

```
Idle ──escanea código──> Loading
Loading ──200 artId!=null──> Result(articulo)
Loading ──200 artId==null──> Error(ARTICLE_NOT_FOUND)
Loading ──IOException/Timeout──> Error(NETWORK_FAILURE)
Loading ──HTTP 401──> Error(AUTHENTICATION_REJECTED)
Loading ──HTTP 5xx/conexión cerrada──> Error(BACKEND_UNAVAILABLE)
Loading ──body no parseable──> Error(PARSE_FAILURE)
Result/Error ──escanea código──> Loading
Idle ──config incompleta + escanea──> Error(CONFIGURATION_INCOMPLETE)  (sin disparar red)
```

- Sub-tipo `Error(kind)` lleva un campo `kind: ErrorKind` enum {`ARTICLE_NOT_FOUND`, `NETWORK_FAILURE`, `AUTHENTICATION_REJECTED`, `BACKEND_UNAVAILABLE`, `CONFIGURATION_INCOMPLETE`, `PARSE_FAILURE`} — un valor por cada uno de los seis estados distinguibles del canon.
- Sub-tipo `Result` lleva el `Articulo` renderizable.
- `CONFIGURATION_INCOMPLETE` adicionalmente lleva `List<String> missingFields` para permitir que el mensaje de UI nombre qué falta (FR-014).

## Reglas de parseo y tolerancia

- Campos nulos en el JSON de red se mapean a `null` en el dominio. El parser no inventa valores por defecto.
- Campos del contrato de backend ausentes en el JSON → el parser los deja `null` y continúa, salvo que sean críticos (`artNombre` en respuesta exitosa, `lotCodigoBarras` siempre, `disponibles` siempre al menos como `"[]"`). Faltar un campo crítico produce `PARSE_FAILURE`.
- Si `disponibles` no puede ser parseado como `JSONArray` tras el primer `getString`, es `PARSE_FAILURE`.
- Si una entrada de `disponibles` no trae `pos_config_id` (regresión temporal del backend), esa fila queda en el dominio con `posConfigId = null` y la UI la pinta pero deshabilita su re-consulta. No es `PARSE_FAILURE`.

## Persistencia

| Store | Backing | Contenido | Ciclo de vida |
|---|---|---|---|
| `ConfigStore` (preferencias planas) | `SharedPreferences("app_lector_config")` | `base_url`, `pos_config_id` | Persiste reinicios y upgrades del APK (Assumption 2 del spec). |
| `ConfigStore` (preferencias cifradas) | `EncryptedSharedPreferences("app_lector_secure")` | `bearer_token` | Persiste reinicios y upgrades; el OS puede borrar al desinstalar o "borrar datos". |
| `QueryState` | En memoria (ViewModel/`SavedStateHandle` opcional) | Estado del escaneo actual | No persiste entre sesiones. Permitido perder al rotar o minimizar la Activity. |

## Invariantes

- `TerminalConfig.isComplete()` implica que una petición al backend se puede enviar.
- `Articulo.artId == null` implica `ErrorKind.ARTICLE_NOT_FOUND`, no `Result`.
- `Articulo.disponibles` es siempre no-null (al menos lista vacía); `null` no es un valor válido tras el parseo.
- El token nunca se incluye en `Articulo`, `QueryParams`, logs, mensajes de error, ni ningún `Throwable.toString()` (FR-016).
