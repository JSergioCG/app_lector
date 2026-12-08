# feat(app_lector): integración con api_odoo (feature 001)

## Summary

Integra el APK legacy de lectura de códigos con el nuevo backend Laravel `api_odoo` sin rediseñar la UI, siguiendo disciplina SpecKit (`specs/001-app_lector_integracion_api_odoo/`). Verificado en campo por el operador.

Cambios principales:

- **Dominio nuevo** (`data/`, `config/`, `model/`): `Articulo`, `Disponibilidad`, `TerminalConfig`, `ApiOdooClient` (Volley), `ArticuloParser` (org.json), `ArticuloRepository`, `ConfigStore` (dual SharedPreferences con `EncryptedSharedPreferences` para el Bearer).
- **URL + Bearer + `pos_config_id`**: el cliente arma la query con `URLEncoder`, manda `Authorization: Bearer <token>` y `Accept: application/json`, sin reintentos (DefaultRetryPolicy 10s, 0 retries). Soporta re-consulta por sucursal con `pos_config_id` override.
- **Parser tolerante**: `disponibles` acepta string JSON embebido (contrato canónico) o array nativo; tolera nulls en opcionales; lanza `ParseException` sólo en críticos.
- **6 estados de error distinguibles**: `ARTICLE_NOT_FOUND`, `NETWORK_FAILURE`, `AUTHENTICATION_REJECTED`, `BACKEND_UNAVAILABLE`, `CONFIGURATION_INCOMPLETE`, `PARSE_FAILURE`, cada uno con su string accionable en `strings.xml`; mensajes de config/auth son tappables y abren `ActivityConfig`.
- **ActivityConfig ampliada**: URL base + token (show/hide + trim) + pos_config_id; validación inline; prefills de debug (10.0.2.2, pos_config_id=1) sólo en builds debug.
- **Network Security Config**: HTTPS obligatorio en release (con exception para RFC 1918); overlay debug permite cleartext a cualquier host mientras se itera con IPs de dev.
- **ImageLoadTask**: Bearer en el header, lee bytes crudos y decodifica Base64 cuando el backend aún no devuelve binario (handover ya aplicado en `api_odoo`).
- **UX fixes de campo**: el campo arranca vacío (sin auto-prefill); la consulta se dispara en paste >1 char o Enter/IME action; dedup 500ms por signature; el botón de sucursal no cierra Principal al abrir Config (evita "cierre al guardar"); la imagen no se recarga cuando `image_src` no cambia (clicks de sucursal/talla del mismo artículo); `findColorIndex` normaliza NFD+lowercase y busca el color base como palabra dentro del nombre fantasía ("BEIGE" matchea "Beige" → `#D7D7A8`).
- **Tests JVM**: `ArticuloParserTest` (8 casos), `ApiOdooClientUrlTest` (3 casos), `ArticuloRepositoryInterpretTest` (7 casos). 19 verdes en `./gradlew testDebugUnitTest`.
- **Builds verificados**: `assembleDebug` y `assembleRelease` compilan limpios. Lint tiene 18 errors / 182 warnings pre-existentes 100% en XML/código legacy; cero nuevos en los archivos de esta feature (verificado con grep sobre `lint-results-debug.txt`).

40/44 tareas de `specs/001-app_lector_integracion_api_odoo/tasks.md` completadas.

## Follow-ups (quedan como `[ ]` en tasks.md, fuera de scope de este PR)

- **T031** `ConfigStoreTest` con Robolectric (unit, sin emulador).
- **T032** `ConfigActivityTest` con Espresso (requiere emulador).
- **T037** `QueryErrorStatesTest` con Espresso + MockWebServer (requiere emulador).
- **T044** `/speckit.canon.drift` — es slash command user-invoked.

Sidenotes para la sesión `api_odoo`: `handover_to_api_odoo_image_content_type.md` (ya resuelto: binario con `Content-Type: image/webp`) y `handover_to_api_odoo_color_base.md` (resuelto sin cambios: `disponibles[].colNombre` ya es base).

## Test plan

- [x] `./gradlew testDebugUnitTest` — BUILD SUCCESSFUL, 19 tests verdes.
- [x] `./gradlew assembleDebug` — BUILD SUCCESSFUL.
- [x] `./gradlew assembleRelease` — BUILD SUCCESSFUL.
- [x] Smoke en campo con `109.199.118.118:8000`: escaneo → datos + imagen + botones pintados con color base + navegación a Config y regreso sin cerrar la app.
- [ ] Instrumented tests (Espresso) — follow-up T032/T037 con emulador.
- [ ] `/speckit.canon.drift` — follow-up T044 lanzado por el owner.

🤖 Generated with [Claude Code](https://claude.com/claude-code)
