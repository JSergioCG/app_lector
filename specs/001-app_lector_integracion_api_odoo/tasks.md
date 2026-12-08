# Tasks: Integración del APK con la API Odoo

**Input**: Design documents from `specs/001-app_lector_integracion_api_odoo/`
**Prerequisites**: [spec.md](spec.md), [plan.md](plan.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/](contracts/)

**Tests**: El spec no exige TDD estricto, pero la constitución §9 (Definition of Done) pide que los tests validen los acceptance criteria. Tests por historia están incluidos como última tarea de cada phase; son parte del scope de la feature, no opcionales.

**Organization**: Tasks agrupadas por user story para habilitar entrega incremental MVP.

## Format

`- [ ] [TaskID] [P?] [Story?] Descripción con path exacto`

- **[P]**: puede correr en paralelo con otras marcadas [P] de la misma fase (archivos distintos, sin dependencia).
- **[Story]**: label US1/US2/US3/US4 para tareas atadas a una historia; ausente en setup/foundational/polish.

---

## Phase 1: Setup (shared infrastructure)

**Purpose**: dejar Gradle, paquetes Java y archivos de recursos listos antes de escribir dominio.

- [x] T001 Agregar dependencia `androidx.security:security-crypto:1.1.0-alpha06` (o versión estable vigente) en `app/build.gradle.kts` dentro del bloque `dependencies`, usando el catálogo `libs.versions.toml`.
- [x] T002 [P] Registrar la versión y alias de `security-crypto` en `gradle/libs.versions.toml` siguiendo el mismo patrón que `libs.volley`.
- [x] T003 [P] Crear los paquetes Java vacíos `com.example.appservicesce.data`, `com.example.appservicesce.config`, `com.example.appservicesce.model` con un archivo `package-info.java` por paquete que documente su propósito en una línea.
- [x] T004 [P] Crear `app/src/main/res/xml/network_security_config.xml` con la estructura base (release) descrita en [contracts/internal-interfaces.md §Network Security Config](contracts/internal-interfaces.md) — `base-config cleartextTrafficPermitted="false"` + una sección `domain-config` placeholder con un comentario que diga cómo agregar hosts de sucursal reales en provisioning.
- [x] T005 [P] Crear `app/src/debug/res/xml/network_security_config.xml` como overlay de debug que permite cleartext para `127.0.0.1`, `localhost` y `10.0.2.2`.
- [x] T006 Modificar `app/src/main/AndroidManifest.xml`: agregar `android:networkSecurityConfig="@xml/network_security_config"` y `android:usesCleartextTraffic="false"` al tag `<application>`.
- [x] T007 Crear `app/src/test/resources/fixtures/` como directorio y agregar `.gitkeep`; las fixtures reales se capturan en T030.

---

## Phase 2: Foundational (blocking prerequisites)

**Purpose**: entidades de dominio, store de configuración y cliente HTTP — todo lo que las user stories necesitan para operar.

- [x] T008 [P] Crear `app/src/main/java/com/example/appservicesce/model/Articulo.java` como clase inmutable (campos finales, constructor, getters) con los campos de [data-model.md §Articulo](data-model.md). Nullable permitido según la tabla. `toString()` no incluye datos sensibles.
- [x] T009 [P] Crear `app/src/main/java/com/example/appservicesce/model/Disponibilidad.java` con los campos de [data-model.md §Disponibilidad](data-model.md), incluyendo `posConfigId`.
- [x] T010 [P] Crear `app/src/main/java/com/example/appservicesce/config/TerminalConfig.java` como value object inmutable con `baseUrl`, `token`, `posConfigId`; métodos `isComplete()` y `missingFields()`; `toString()` enmascarando `token` ("[redacted]" si no vacío, "" si vacío).
- [x] T011 [P] Crear `app/src/main/java/com/example/appservicesce/data/QueryState.java` como clase sealed-style (clase abstracta + subclases estáticas `Idle`, `Loading`, `Result`, `Error`) + enum `ErrorKind` con los 6 valores (`ARTICLE_NOT_FOUND`, `NETWORK_FAILURE`, `AUTHENTICATION_REJECTED`, `BACKEND_UNAVAILABLE`, `CONFIGURATION_INCOMPLETE`, `PARSE_FAILURE`). El subtipo `Error` lleva `ErrorKind kind` y `List<String> missingFields` (puede ser vacía salvo para `CONFIGURATION_INCOMPLETE`).
- [x] T012 Crear `app/src/main/java/com/example/appservicesce/config/ConfigStore.java`. Implementa `read()`/`write(TerminalConfig)`/`clear()` usando dos `SharedPreferences`: `"app_lector_config"` (claro, `base_url`, `pos_config_id`) y `"app_lector_secure"` (cifrado con `EncryptedSharedPreferences.create(...)`). El `MasterKey` se construye con `new MasterKey.Builder(context).setKeyScheme(AES256_GCM).build()`. No logueá valores; `toString()` no implementado.
- [x] T013 Crear `app/src/main/java/com/example/appservicesce/data/ArticuloParser.java`. `Articulo parse(String body) throws ParseException`. Reglas: usar `org.json`, deserializar `disponibles` en dos pasos, tolerar nulls en campos opcionales, lanzar `ParseException` con mensaje descriptivo cuando falten críticos (`artNombre` cuando `artId != null`, `lotCodigoBarras` siempre, `disponibles` siempre al menos `[]`). Si una `Disponibilidad` del array no trae `pos_config_id`, dejar `posConfigId = null` sin lanzar.
- [x] T014 Crear `app/src/main/java/com/example/appservicesce/data/ApiOdooClient.java`. Firma pública `void getArticulo(TerminalConfig, QueryParams, Callback<RequestOutcome>)`. Internamente usa `RequestQueue` de Volley (singleton via `Volley.newRequestQueue(context)` cacheado en `Application`). Construye la URL con `Uri.Builder.appendQueryParameter(...)`. Agrega headers en `getHeaders()` override del `StringRequest`. Clasifica la respuesta en `RequestOutcome.HttpResponse`, `.NetworkFailure`, nunca loguea `token`. Timeout `DefaultRetryPolicy(10_000, 0, 1f)` para no reintentar.
- [x] T015 Crear `app/src/main/java/com/example/appservicesce/data/ArticuloRepository.java`. Fachada `void consultar(QueryParams, Callback<QueryState>)`. Lee `ConfigStore.read()`; si `!isComplete()` emite `Error(CONFIGURATION_INCOMPLETE, missingFields())`. Sino invoca `ApiOdooClient.getArticulo` y clasifica el `RequestOutcome` según la tabla en [contracts/internal-interfaces.md §ArticuloRepository.Flujo interno](contracts/internal-interfaces.md). Si HTTP 200 y `artId == null` → `Error(ARTICLE_NOT_FOUND)`. Nunca registra `token`.
- [x] T016 [P] Crear `app/src/main/java/com/example/appservicesce/data/QueryParams.java` value object: `codeBar`, `posConfigId`, `idTam (Integer, nullable)`, `idCol (Integer, nullable)`.
- [x] T017 Modificar la clase `Application` del APK (crear `App.java` en `com.example.appservicesce` si no existe + registrarla en `AndroidManifest.xml` como `android:name=".App"`) para inicializar el `RequestQueue` singleton y una instancia compartida de `ConfigStore` + `ApiOdooClient` + `ArticuloRepository`. Exponerlas por getters.

---

## Phase 3: User Story 1 — Consulta contra el nuevo backend (P1, MVP)

**Goal**: el operador escanea un código y ve el artículo renderizado, con los botones de talla/color/sucursal poblados y re-consultando.

**Independent test**: en una terminal configurada (base URL, token, `pos_config_id=1`), escanear `77IAR00001` muestra "ROSA VITA / Brasier amplia cobertura / Patio Design / stock 3" y pobla disponibilidades.

- [x] T018 [US1] Modificar `app/src/main/java/com/example/appservicesce/PrincipalActivity.java`: eliminar las llamadas directas a Volley existentes en el `TextWatcher` del campo de código; en su lugar, delegar a `App.getInstance().getArticuloRepository().consultar(params, state -> updateUi(state))`. `params` se arma a partir del `code_bar` leído + `posConfigId` default del `ConfigStore` + `idTam`/`idCol` según selección actual de botones.
- [x] T019 [US1] En `PrincipalActivity`, implementar `updateUi(QueryState state)`: switch sobre el tipo. En `Result(articulo)` poblar los TextViews y las listas de botones de talla / color / sucursal usando los datos de `articulo` y su `disponibles`. No tocar layout XML; usar los IDs de widgets existentes.
- [x] T020 [US1] En `PrincipalActivity`, implementar el handler de click de botón de **talla**: setear `idTam` al `tamId` del elemento de `disponibles` correspondiente y disparar `repository.consultar(...)` nuevamente. Deseleccionar resetea `idTam` a `null`.
- [x] T021 [US1] En `PrincipalActivity`, handler de click de **color**: análogo a T020 con `idCol` / `colId`.
- [x] T022 [US1] En `PrincipalActivity`, handler de click de **sucursal** (FR-021): tomar `posConfigId` del elemento de `disponibles` correspondiente al botón tocado y disparar `repository.consultar(...)` con ese valor como override del `pos_config_id`. Si ese elemento no trae `posConfigId` (null), el botón queda visible pero inoperante y se registra un `Log.w` sin incluir identificadores sensibles.
- [x] T023 [US1] Preservar la regla de disparo actual (consulta al llegar a 13 caracteres, línea ~260 de `PrincipalActivity` actual) sin modificarla (FR-019, Assumption 3).
- [x] T024 [US1] [P] Escribir unit tests para `ArticuloParser` en `app/src/test/java/com/example/appservicesce/data/ArticuloParserTest.java`: cases (a) respuesta OK con 4 disponibilidades + `pos_config_id` en cada una; (b) `caaPrecioOferta` nulo; (c) `artId` nulo (no encontrado); (d) `disponibles` string mal formado; (e) un elemento de `disponibles` sin `pos_config_id`.
- [x] T025 [US1] [P] Escribir unit tests para la construcción del request HTTP en `app/src/test/java/com/example/appservicesce/data/ApiOdooClientTest.java` usando un double de `RequestQueue`: verifica URL final (con y sin overrides), presencia del header `Authorization: Bearer <token>` y del header `Accept: application/json`, ausencia de los parámetros `id` e `idAlm`.
- [x] T026 [US1] Smoke test manual del flujo P1 con el emulador contra `http://10.0.2.2:8000`, siguiendo [quickstart.md §Smoke test end-to-end](quickstart.md). Documentar en un comentario del PR que pasó.

---

## Phase 4: User Story 2 — Provisioning de la terminal (P2)

**Goal**: el técnico puede ingresar base URL, token y `pos_config_id` desde la UI del APK; los valores persisten; la primera consulta funciona.

**Independent test**: APK recién instalado → pantalla principal muestra "configuración incompleta" → abrir Config → ingresar los 3 valores → guardar → volver → escanear → funciona.

- [x] T027 [US2] Modificar `app/src/main/res/layout/activity_config.xml` (layout existente de `ActivityConfig`) agregando MÍNIMAMENTE: `EditText` para base URL con `inputType=textUri`, `EditText` para token con `inputType=textPassword` y un `ImageButton` toggle "mostrar/ocultar", `EditText` para `pos_config_id` con `inputType=number`, y un `Button` "Guardar". Reutilizar estilos existentes; no introducir Material 3. Si la expansión supera dos widgets adicionales y rompe la jerarquía existente, parar y consultar al propietario (R-005).
- [x] T028 [US2] Modificar `app/src/main/java/com/example/appservicesce/ActivityConfig.java`: cargar `TerminalConfig` desde `ConfigStore.read()` al `onCreate`, poblar los tres campos. Token oculto por default; el toggle intercambia `inputType` entre `textPassword` y `textVisiblePassword`. Botón "Guardar" dispara validación (R-009 + reglas de dominio) y, si pasa, `ConfigStore.write(nuevoConfig)` y `finish()`. Validación fallida: mostrar error inline en cada campo sin cerrar la actividad.
- [x] T029 [US2] En `PrincipalActivity`, si al disparar una consulta el repositorio emite `Error(CONFIGURATION_INCOMPLETE, missingFields)`, mostrar un mensaje nombrando qué falta y ofrecer un acceso directo (texto clickable o botón) que lance `ActivityConfig`. Si ya hay un acceso existente a `ActivityConfig` (ActionBar menú, botón), conservarlo tal cual.
- [x] T030 [US2] Capturar las fixtures JSON reales del backend `api_odoo` con los `curl` descritos en [quickstart.md §Capturar fixtures nuevas](quickstart.md) y guardarlas en `app/src/test/resources/fixtures/` con los nombres de R-007. Verificar manualmente que ningún body incluye tokens/credenciales antes de staging.
- [ ] T031 [US2] [P] Escribir unit tests para `ConfigStore` en `app/src/test/java/com/example/appservicesce/config/ConfigStoreTest.java` usando Robolectric (agregar dependencia `testImplementation("org.robolectric:robolectric:4.13")` en `app/build.gradle.kts`): casos round-trip (write → read igual), limpieza (`clear()`), que el token NO aparezca en `SharedPreferences` no cifrado inspeccionado directamente.
- [ ] T032 [US2] [P] Escribir instrumented test `ConfigActivityTest` en `app/src/androidTest/java/com/example/appservicesce/ConfigActivityTest.java` (Espresso): escenario completo de ingreso + guardado + relectura con ActivityConfig recreada.

---

## Phase 5: User Story 3 — Estados de error distinguibles (P2)

**Goal**: cada uno de los 6 estados del canon renderiza un mensaje distinto y accionable.

**Independent test**: inducir cada condición (ver tabla en [quickstart.md §Pruebas de estados de error](quickstart.md)) y verificar que los 6 mensajes son distinguibles.

- [x] T033 [US3] Agregar en `app/src/main/res/values/strings.xml` 6 strings nuevos para los 6 `ErrorKind`, con ids `error_article_not_found`, `error_network_failure`, `error_authentication_rejected`, `error_backend_unavailable`, `error_configuration_incomplete` (plantilla con placeholder `%1$s` para la lista de campos faltantes), `error_parse_failure`. Cada mensaje es accionable (describe qué hacer).
- [x] T034 [US3] En `PrincipalActivity`, crear un método `renderError(ErrorKind kind, List<String> missingFields)` que mapea cada `ErrorKind` al string correspondiente y lo muestra en el área de resultado (usando el widget que hoy muestra el toast "Error de Conversión JSON", pero reemplazando el `Toast` por el espacio de resultado para no ser efímero).
- [x] T035 [US3] Eliminar de `PrincipalActivity` cualquier `Toast` genérico "Error de Conversión JSON" / "Error" sin kind asociado. Toda falla pasa por `renderError`.
- [x] T036 [US3] [P] Escribir unit tests del clasificador en `app/src/test/java/com/example/appservicesce/data/ErrorClassifierTest.java` (si quedó encapsulado como método estático en `ArticuloRepository` o clase helper): pares (outcome → kind) para los 6 casos.
- [ ] T037 [US3] [P] Escribir instrumented test `QueryErrorStatesTest` en `app/src/androidTest/java/com/example/appservicesce/QueryErrorStatesTest.java` (Espresso + MockWebServer): disparar escenarios de 401, 500, cuerpo no-JSON, 200 con `artId: null`, y verificar que cada uno rinde su string correspondiente.

---

## Phase 6: User Story 4 — Release limpio (P3)

**Goal**: builds de release no cargan artefactos de debug.

**Independent test**: `./gradlew assembleRelease` + instalar en terminal recién provisionada → abrir pantalla principal → campo vacío → no se dispara consulta.

- [x] T038 [US4] En `PrincipalActivity.java`, envolver el bloque que hace `textCodeBar.setText("294672I24R611")` (línea ~528 original) en `if (BuildConfig.DEBUG) { ... }`. Si el bloque incluye código adicional de setup de debug, envolver todo lo que sea exclusivamente para debug en el mismo guard.
- [x] T039 [US4] [P] Buscar por `textCodeBar.setText(` en todo el código base del APK y asegurar que no quedan llamadas con literales que actúen como auto-query en release. Reportar hallazgos en el PR.
- [x] T040 [US4] Build de release manual `./gradlew assembleRelease` + instalar APK resultante en emulador o device → verificar visualmente que el campo abre vacío. Documentar en PR.

---

## Phase 7: Polish & cross-cutting concerns

**Purpose**: limpieza final; actualizar README si existe; preparar handover.

- [x] T041 [P] Actualizar o crear `AppServicesCE/README.md` con sección breve: cómo compilar, cómo provisionar, link a `specs/001-app_lector_integracion_api_odoo/quickstart.md`.
- [x] T042 [P] Revisar que `./gradlew lint` no introduzca warnings nuevos en los archivos tocados. Si introduce, resolver o justificar.
- [x] T043 [P] Revisar que `./gradlew testDebugUnitTest` y `./gradlew connectedDebugAndroidTest` pasen en limpio (con el emulador corriendo).
- [ ] T044 Correr el workflow de canon-drift post-implementación como dicta la constitución §7 (nota del skill tasks): `/speckit.canon.drift-reverse` → `/speckit.canon.drift-detect` → `/speckit.canon.drift-resolve` → (`/speckit.canon.drift-implement` si surge `tasks.alignment.md`) → `/speckit.canon.drift-reconcile` → `/speckit.canon.drift-canonize`. Alternativa: el orchestrator `/speckit.canon.drift`. Este paso actualiza el canon si la implementación introdujo WHAT-level drift (p. ej. el mapeo de HTTP 422 a `BACKEND_UNAVAILABLE` con submensaje, o cualquier nuevo requisito descubierto al implementar).

---

## Dependencias entre fases

- **Phase 1** → sin dependencias; puede arrancar inmediatamente.
- **Phase 2** → requiere Phase 1 (paquetes creados, Gradle con la dep nueva).
- **Phase 3 (US1)** → requiere Phase 2 completa (todas las piezas del dominio y la capa HTTP).
- **Phase 4 (US2)** → requiere Phase 2 (especialmente T012 `ConfigStore`). Puede correr en paralelo con Phase 3 si dos devs/subagents trabajan en paralelo; comparten `PrincipalActivity`, lo que crea conflicto de merge potencial (T029 modifica `PrincipalActivity` como T018–T022).
- **Phase 5 (US3)** → requiere Phase 2 (`QueryState`) y preferentemente Phase 3 (tener `renderUi` ya conectado para enchufar `renderError`). En la práctica US3 se termina de pulir después de US1.
- **Phase 6 (US4)** → independiente; puede ejecutarse en cualquier momento después de Phase 1.
- **Phase 7** → requiere las 6 fases anteriores completas. En particular, T044 (canon drift) debe ser la última tarea antes de merge.

### MVP mínimo

Phase 1 + Phase 2 + Phase 3 + Phase 5 son el MVP real. Entregan:
- APK que consulta el nuevo backend.
- Resultado en pantalla con disponibilidades.
- Errores diferenciados.

Phase 4 (provisioning UI) es necesaria para no tener que editar manualmente los SharedPreferences, pero puede desplegarse en una segunda tanda si el técnico usa `adb shell am` o similar para la primera terminal. En este proyecto va junto con el MVP.

### Oportunidades de paralelismo

Dentro de cada phase, las tareas marcadas [P] son paralelas entre sí:

- Phase 1: T002, T003, T004, T005 en paralelo tras T001.
- Phase 2: T008, T009, T010, T011, T016 en paralelo (archivos distintos sin dependencia). T012–T015 y T017 son secuenciales.
- Phase 3: T024, T025 (tests) en paralelo con el flujo de implementación T018–T023.
- Phase 4: T031, T032 en paralelo.
- Phase 5: T036, T037 en paralelo.
- Phase 6: T039 en paralelo con T038.
- Phase 7: T041, T042, T043 en paralelo.

## Nota constitucional post-implementación

La constitución §7 exige, cuando la implementación introduce drift observable o cambios canon-impacting no ya capturados, correr el workflow de Spec-Drift antes de dar por cerrada la feature (§9 Definition of Done). Esta nota aparece aquí para que el equipo no olvide que T044 **es parte del Done**, no una opción. Si el agregado de `pos_config_id` en `disponibles` (coordinado con Feature B) califica como cambio canon-impacting para el APK, el canonize correspondiente se hace en la fase 7.
