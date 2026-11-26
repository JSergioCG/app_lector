# Phase 0 — Research

Entregable del comando `/speckit.plan`, fase 0. Cada entrada registra una decisión técnica tomada durante el planning, su rationale y las alternativas evaluadas. Todas las decisiones están anchoradas a FRs de [spec.md](spec.md) y a la constitución.

## R-001 — Mantener Volley como cliente HTTP

**Decision**: conservar `com.android.volley:volley` (ya presente en `libs.volley`) como cliente HTTP para esta feature. No migrar a Retrofit + OkHttp.

**Rationale**:
- El spec (FR-020) prohíbe cambios de UI/stack innecesarios. Migrar HTTP equivale a tocar todos los call sites y rehacer la gestión de reintentos y errores.
- Volley expone un modelo de `StringRequest` con `getHeaders()` override, suficiente para agregar `Authorization: Bearer <token>` (FR-002). No requiere interceptores.
- La Feature C (fuera de scope) ya tiene como línea planificada migrar a Retrofit; duplicar esfuerzo aquí amplía el blast radius sin beneficio inmediato.

**Alternatives considered**:
- **Retrofit + OkHttp**: mejor DX, interceptores limpios para auth y logging, soporte nativo para TLS pinning. Rechazado por scope (se difiere a Feature C).
- **HttpURLConnection crudo**: sin dependencia extra, pero requiere reimplementar paralelismo, reintentos, cancelación. Peor que Volley.

## R-002 — `EncryptedSharedPreferences` para el token Bearer

**Decision**: usar `androidx.security:security-crypto` (`EncryptedSharedPreferences` con `MasterKey` basada en `AES256_GCM` y `KEYSTORE`) para almacenar el token Bearer (FR-008).

**Rationale**:
- Biblioteca oficial AndroidX (vendor-first, constitución §12).
- Soporta `minSdk 24` (requiere API 23; cubrimos).
- Keystore-backed, no requiere que el APK gestione claves manualmente.
- Alternativas requieren reinventar primitives sobre Keystore con riesgo mayor.

**Alternatives considered**:
- **Jetpack Datastore encriptado manualmente con Keystore**: más complejidad, más código propio.
- **Guardar en `SharedPreferences` texto plano con ofuscación**: viola FR-008 y canon §Security.
- **Android Keystore + archivo propio**: equivalente funcional pero reimplementa lo que `security-crypto` ya da.

## R-003 — Network Security Configuration para HTTPS + RFC 1918

**Decision**: declarar un `res/xml/network_security_config.xml` que:
- Rechaza cleartext por default (`<base-config cleartextTrafficPermitted="false" />`).
- Habilita `<domain-config cleartextTrafficPermitted="true">` para los rangos `10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`. (Android NSC acepta `<domain>` con sufijos e IPs; no admite CIDR directo, así que se enumera por entradas específicas de LAN de Casa Elena o se habilita por regla `<domain>` por host que el operador configure en la base URL; ver detalle en [contracts/internal-interfaces.md](contracts/internal-interfaces.md) §Network Security.)
- En `debug` build type, permite además `localhost`, `127.0.0.1`, `10.0.2.2` para desarrollo.
- `AndroidManifest.xml` referencia el archivo con `android:networkSecurityConfig="@xml/network_security_config"` y pone `android:usesCleartextTraffic="false"` a nivel application para endurecer el default.

**Rationale**:
- Cumple FR-015 (HTTPS en release con excepción RFC 1918).
- Build type `debug` levanta la restricción solo para el ciclo de desarrollo, no para release.
- Mecanismo oficial de Android para esta clase de policy.

**Alternatives considered**:
- **Inspección en runtime de la base URL con lista de hosts permitidos en código**: duplica la responsabilidad del sistema operativo y entrega menor garantía.
- **Permitir cleartext global en release**: viola FR-015 y canon §Security.

**Nota de implementación**: Android NSC con `<domain>` requiere hosts concretos; para CIDRs genéricos (10/8, 172.16/12, 192.168/16) es necesario o bien listar los hosts de sucursal que el operador pueda llegar a configurar (preferible), o bien, si la operación lo requiere, habilitar cleartext por `<base-config>` solo en debug. En release, la recomendación concreta es listar hosts exactos de las sucursales en NSC + rechazar el resto. Detallar en la tarea correspondiente.

## R-004 — Parser JSON con `org.json`

**Decision**: usar `org.json.JSONObject`/`JSONArray` del framework Android (lo que la base de código ya usa en `PrincipalActivity.java`) para parsear la respuesta, sin introducir Gson/Moshi/Jackson.

**Rationale**:
- No ampliar superficie de dependencias.
- La forma del JSON es conocida y acotada: ~40 campos + array `disponibles`. No se beneficia de reflection/binding automático.
- Preserva el patrón ya familiar al código existente, reduciendo fricción del reviewer.
- El parser vive en una clase dedicada (`ArticuloParser`) y no en la Activity (constitución §13).

**Alternatives considered**:
- **Moshi/Gson**: menos boilerplate, pero introduce dependencias y reflexión sobre tipos de dominio que el equipo todavía no define formalmente.
- **kotlinx.serialization**: requiere Kotlin, que está fuera de scope en Java 1.8.

## R-005 — Config surface: ampliar `ActivityConfig` existente

**Decision**: ampliar la `ActivityConfig` existente agregando tres campos (base URL, token Bearer con toggle para revelar, `pos_config_id`) en lugar de crear una activity nueva.

**Rationale**:
- FR-020 prohíbe layouts XML nuevos innecesarios; ampliar `ActivityConfig` respeta esa restricción salvo mínimas adiciones de widgets en el layout existente.
- Preserva el punto de entrada ya conocido por el técnico.
- Minimiza churn de recursos.

**Alternatives considered**:
- **Activity nueva (`ApiConfigActivity`)**: más limpio arquitectónicamente pero introduce layout nuevo; se difiere a Feature C donde el rediseño completo lo absorbe.

**Nota**: si al implementar se descubre que ampliar el layout XML existente supera "mínimas adiciones" (ej. desborda el espacio visible), la tarea se bloquea y se consulta al propietario del proyecto antes de proceder.

## R-006 — Debug gating del auto-query hardcodeado

**Decision**: envolver el `textCodeBar.setText("294672I24R611")` (hoy en `PrincipalActivity.java:528`) en `if (BuildConfig.DEBUG) { ... }`, usando el flag que Android genera automáticamente por build type.

**Rationale**:
- Cumple FR-017 sin eliminar la ayuda al desarrollo.
- `BuildConfig.DEBUG` es `false` en release por configuración default del AGP.
- No requiere flavor adicional.

**Alternatives considered**:
- **Eliminar la línea por completo**: pierde utilidad durante dev; el técnico perdería un atajo de prueba conocido.
- **Flavor `demo`**: sobra para este caso; no hay más código específico de demo.

## R-007 — Fixtures del backend `api_odoo`

**Decision**: capturar cinco respuestas reales del backend `api_odoo` (en ambiente de desarrollo WSL) y guardarlas como archivos `.json` en `app/src/test/resources/fixtures/`:
- `articulo_ok.json` — artículo encontrado con `disponibles` no vacío y `pos_config_id` por fila.
- `articulo_sin_oferta.json` — artículo con `caaPrecioOferta` nulo.
- `articulo_no_encontrado.json` — respuesta 200 con `artId` nulo y solo `lotCodigoBarras` poblado.
- `backend_5xx.html` (opcional) — cuerpo que no es JSON, usado para el test de "parseo fallido".
- `error_401.json` — respuesta de autenticación rechazada (envelope del backend `{errors:[{code,title,detail}]}`).

Las fixtures se adquieren en la tarea correspondiente mediante `curl` desde WSL (el backend corre en `http://127.0.0.1:8000`).

**Rationale**:
- Testing real-world JSON evita suposiciones de forma.
- Las fixtures alimentan los unit tests del parser y los Espresso tests con `MockWebServer` (ver R-008).

## R-008 — Testing: unit con JUnit, instrumented con Espresso + MockWebServer

**Decision**:
- **Unit tests** (JVM, sin Robolectric cuando sea evitable): `ArticuloParser`, `QueryState` classifier (`Throwable`/HTTP code → `ErrorKind`), formato del request (query string y headers construidos) sobre un double del HTTP client.
- **ConfigStore**: dado que depende del Android framework (Keystore), usar Robolectric en unit tests para no instrumentar. Si Robolectric introduce flakiness, mover a `androidTest`.
- **Instrumented tests** (Espresso + `okhttp3.mockwebserver`): flujo de consulta exitosa, flujo de error 401, flujo de error 5xx, flujo de configuración (ingreso + persistencia).

**Rationale**:
- La separación JVM vs instrumented reduce tiempo de CI y acelera feedback del desarrollador.
- `MockWebServer` es el estándar para fakear backends HTTP en tests Android.

**Alternatives considered**:
- **100% instrumented**: lento; innecesario para capas sin dependencia del framework.
- **No tests**: viola §9 Definition of Done (tests validate acceptance criteria).

## R-009 — Base URL: normalización y validación

**Decision**: el `ConfigStore` persiste la base URL exactamente como el técnico la ingresó, pero `ApiOdooClient` normaliza al construir la URL final:
- Quita trailing slash.
- Rechaza URLs sin esquema (`http://` o `https://`).
- Rechaza URLs con credenciales embebidas (`user:pass@`) — FR-011.
- Valida que el host no esté vacío.

El sufijo de ruta `/api/v1/articulo` lo pone `ApiOdooClient`, no el técnico. Así, si `api_odoo` cambia el path de la API (p. ej. `/api/v2/articulo`), basta tocar una constante.

**Rationale**:
- Separa el valor del operador (host + puerto, opcionalmente prefijo del proxy) del contrato técnico.
- Reduce la superficie de errores de configuración.

## R-010 — Clasificador de estados de error

**Decision**: una función pura `ErrorKind classify(RequestOutcome outcome)` mapea los siguientes insumos a uno de los seis `ErrorKind` del canon:
- `outcome` con `IOException` de red o `TimeoutError` → `NETWORK_FAILURE`.
- `outcome` con HTTP 401 → `AUTHENTICATION_REJECTED`.
- `outcome` con HTTP 5xx → `BACKEND_UNAVAILABLE`.
- `outcome` con HTTP 200 y JSON válido pero `artId == null` → `ARTICLE_NOT_FOUND`.
- `outcome` con HTTP 200 y body no parseable como contrato → `PARSE_FAILURE`.
- Configuración incompleta detectada antes de la request → `CONFIGURATION_INCOMPLETE` (no pasa por el clasificador; se detecta en el Repositorio antes de disparar).

**Rationale**:
- Separa el "cómo" (clasificación) del "qué" (los seis estados del canon).
- Permite unit test pura sobre pares (outcome → kind) sin instrumentar red.

## R-011 — Debug build type usa `10.0.2.2` para emulador

**Decision**: los smoke tests en emulador apuntan a `http://10.0.2.2:8000` (host loopback del PC desde el AVD), y la configuración de la terminal en debug acepta esa URL. El NSC en debug la lista como permitida.

**Rationale**:
- Es la convención Android estándar para alcanzar `127.0.0.1` del host desde el emulador.
- No afecta release (NSC debug-only).

## Decisiones NO tomadas en esta feature (deuda explícita)

- **Caché de respuestas** — no se introduce; el spec no lo pide y el backend es consultado directamente cada vez. Candidato a Feature B2/C.
- **Reintentos con backoff** — no se introduce; el operador reintenta manualmente.
- **Observabilidad/telemetry de latencia** — no se introduce; no hay requisito.
- **Historial local de escaneos** — fuera de scope.
- **Soporte offline** — fuera de scope.

## Ningún NEEDS CLARIFICATION abierto

Todas las entradas del Technical Context del plan están resueltas. Se puede avanzar a Phase 1.
