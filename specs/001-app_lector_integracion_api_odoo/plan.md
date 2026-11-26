# Implementation Plan: Integración del APK con la API Odoo

**Branch**: `feature-app_lector_integracion_api_odoo` | **Date**: 2026-11-26 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `specs/001-app_lector_integracion_api_odoo/spec.md`

## Summary

Integrar el APK Android existente con el nuevo backend Laravel `api_odoo`, cambiando solo la capa de datos (base URL, auth Bearer, nuevo parámetro `pos_config_id`, parsing del nuevo JSON) sin tocar layouts XML ni rediseñar UI. El plan adopta Volley (cliente HTTP ya presente) añadiendo un interceptor manual para el header `Authorization`, introduce una capa de repositorio delgada entre el cliente HTTP y la UI, aísla la configuración de la terminal en un store con `EncryptedSharedPreferences` para el token, y reemplaza el único toast genérico de error por seis mensajes diferenciados. Mantiene Java 1.8 y `minSdk 24`. La única nueva superficie de UI es una pantalla de configuración (o adaptación incremental de la existente `ActivityConfig`) para que el técnico ingrese base URL, token y `pos_config_id`.

## Technical Context

**Language/Version**: Java 1.8 (`sourceCompatibility`/`targetCompatibility` en `app/build.gradle.kts:28-31`).
**Primary Dependencies**:
- `com.android.volley:volley` (ya presente en `libs.volley`) — cliente HTTP existente; se conserva.
- `androidx.security:security-crypto` **(nueva)** — `EncryptedSharedPreferences` para almacenar el token Bearer (FR-008, Assumption inherited from canon §Security).
- AndroidX ya presentes (`appcompat`, `material`, `constraintlayout`, `lifecycle-livedata-ktx`, `lifecycle-viewmodel-ktx`, `navigation-fragment`, `navigation-ui`, `activity`) — se usan tal cual.
- `org.json` (incluido en Android) — parser JSON; se conserva porque es lo que la base de código ya usa; no se introduce Gson/Moshi para no ampliar superficie.
- Testing: `junit` + `androidx.test:ext:junit` + `espresso-core` (ya presentes; se usan para los unit tests del parser y el store de configuración).

**Storage**:
- `SharedPreferences` (no cifrado): base URL y `pos_config_id`.
- `EncryptedSharedPreferences` (cifrado, respaldado por Keystore): token Bearer.
- Archivo `config.txt` legacy en almacenamiento externo: se conserva mientras exista `ActivityConfig` (comportamiento de la sucursal por defecto antes de esta feature); el nuevo `pos_config_id` vive en `SharedPreferences` aparte y es lo que la nueva consulta usa. `config.txt` queda inerte respecto al backend nuevo — es dato de UI local hasta que Feature C lo retire.

**Testing**:
- JUnit (unit) para: parser del JSON del backend (incluyendo deserialización del string embebido `disponibles`), store de configuración, clasificador de estado de error.
- Instrumented tests mínimos (Espresso + AndroidX Test) para: pantalla de configuración (ingreso + persistencia), flujo de consulta exitosa, estados de error.
- Fixtures: respuestas JSON reales capturadas contra el backend `api_odoo` (una exitosa, una con artículo inexistente, una con 401, una con 5xx, una con cuerpo malformado).

**Target Platform**: Android `minSdk 24`, `targetSdk 34`, `compileSdk 34` (sin cambios respecto a lo declarado en `app/build.gradle.kts`).

**Project Type**: `mobile-app` (Android nativo).

**Performance Goals**: no introducir regresión perceptible respecto al APK actual bajo backend operativo. No se fija un objetivo numérico de p95 porque el spec no lo pide y el canon de `App Lector CE` no define umbral (plan skill §canon-visible-assumptions — no inventar objetivos de performance).

**Constraints**:
- FR-020: no modificar layouts XML existentes (`activity_principal.xml` y similares). El único layout XML nuevo admisible es el de la pantalla de configuración si se decide crear una activity nueva en lugar de ampliar `ActivityConfig`.
- FR-017: sin artefactos de debug en release. El `textCodeBar.setText("294672I24R611")` de `PrincipalActivity.java:528` se mueve detrás de `BuildConfig.DEBUG`.
- No migrar a Material 3, no introducir ViewBinding en código nuevo (aunque ya está habilitado en `app/build.gradle.kts:33-34`).
- El cliente HTTP existente es Volley; no se migra a Retrofit en esta feature (FR-020 lo deja en zona gris; el plan confirma mantener Volley porque no hay requisito funcional que lo requiera y migrar aumenta el blast radius).

**Scale/Scope**:
- Un único APK (una `applicationId`), un endpoint consumido (`GET /api/v1/articulo`), 20+1 FRs, 6 SCs, ≤ 10 nuevas clases Java (store, cliente, parser, repositorio, viewmodels/estado).

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-checked after Phase 1 design.*

**§3 Separation of Abstraction Levels** → ✅
El plan separa claramente las capas: Activity/Fragment (UI) → ViewModel/presenter ligero (coordinación) → Repositorio (I/O) → Cliente HTTP (Volley) + Store (preferencias). La lógica de parseo vive en un parser dedicado, no en la Activity. Spec referencia canon por path exacto; plan referencia spec por sección.

**§11 Platform Constraints** → ✅
- APK como cliente HTTP único: respetado.
- No modificar librerías de terceros: Volley se usa tal cual; no se parchea.
- `minSdk 24` se preserva.
- `EncryptedSharedPreferences` (`androidx.security:security-crypto`) soporta API 23+, por encima del `minSdk`.
- Toda interacción HTTP pasa por el cliente centralizado (ver Phase 1 §HTTP client contract).

**§12 Dependency Sourcing Policy (Vendor-First)** → ✅
Se agrega `androidx.security:security-crypto`, biblioteca oficial de Google/AndroidX, mantenida, con security track record aceptable. No hay alternativa in-house razonable para `EncryptedSharedPreferences` sin reimplementar Keystore. Decisión y rationale registrados aquí.

**§13 App Architecture Standards** → ✅
- Business logic no vive en Activity/Fragment: se mueve a Repositorio + Parser.
- Backend HTTP flows through single centralized HTTP client abstraction: `ApiOdooClient` (ver Phase 1).
- Parsing en capa dedicada (`ArticuloParser`): no raw JSON en UI.
- Shared behavior en utilidades/servicios compartidos, no copiado.

**§14 Security Requirements** → ✅
- Bearer token obligatorio en cada request (FR-002).
- Token en `EncryptedSharedPreferences` (FR-008).
- No logging del token (FR-016).
- HTTPS en release con excepción RFC 1918 vía Network Security Config (FR-015).
- Debug artifacts fuera de release (FR-017, Phase 1 §Debug gating).

**§15 Usability Requirements** → ✅
- Seis estados de error distinguibles en la pantalla principal (FR-012, FR-013, FR-014).
- Configuración alcanzable desde la UI del propio APK (FR-007).
- Scan feedback inmediato: no se cambia la regla de disparo (FR-019, Assumption 3).

**Gates**: todas las secciones pasan sin necesidad de registrar violaciones. **Complexity Tracking** queda vacío.

## Project Structure

### Documentation (this feature)

```text
specs/001-app_lector_integracion_api_odoo/
├── spec.md                       # /speckit.specify + /speckit.clarify output
├── plan.md                       # This file
├── research.md                   # Phase 0 decisions (Volley vs Retrofit, token storage, NSC, parser, debug gating)
├── data-model.md                 # Phase 1: entidades internas del APK y transiciones de estado
├── contracts/
│   ├── http-articulo.md          # Contrato HTTP consumido (request + response), referencia canon
│   └── internal-interfaces.md    # Interfaces internas Java: ApiOdooClient, ArticuloRepository, ConfigStore, QueryState
├── quickstart.md                 # Phase 1: cómo compilar, apuntar al backend local, smoke test
├── checklists/
│   └── requirements.md           # Checklist de la spec (ya existente)
└── tasks.md                      # Phase 2 (/speckit.tasks — NO creado por este comando)
```

### Source Code (repository root)

```text
AppServicesCE/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/example/appservicesce/
│   │   │   │   ├── PrincipalActivity.java            # SE MODIFICA: estado UI + handoff a repositorio, debug gating
│   │   │   │   ├── ActivityConfig.java               # SE MODIFICA: agrega base URL, token, pos_config_id (ver research §Config surface)
│   │   │   │   ├── data/                             # NUEVO paquete
│   │   │   │   │   ├── ApiOdooClient.java            # NUEVO: único punto de salida HTTP; envuelve Volley
│   │   │   │   │   ├── ArticuloRepository.java      # NUEVO: dominio lectura, usa ApiOdooClient + ArticuloParser
│   │   │   │   │   ├── ArticuloParser.java          # NUEVO: JSON → objetos de dominio, incluye disponibles embebido
│   │   │   │   │   └── QueryState.java              # NUEVO: sealed-style estado: Idle, Loading, Result, Error(kind)
│   │   │   │   ├── config/                           # NUEVO paquete
│   │   │   │   │   ├── ConfigStore.java              # NUEVO: lee/escribe base URL, pos_config_id, token (cifrado)
│   │   │   │   │   └── TerminalConfig.java          # NUEVO: value object con los 3 campos
│   │   │   │   └── model/                            # NUEVO paquete
│   │   │   │       ├── Articulo.java                 # NUEVO: objeto de dominio del artículo
│   │   │   │       └── Disponibilidad.java           # NUEVO: fila de `disponibles` (incluye pos_config_id)
│   │   │   ├── res/
│   │   │   │   ├── layout/                           # NO SE MODIFICA (FR-020); solo se agrega activity_config.xml si se decide nueva activity
│   │   │   │   ├── values/strings.xml                # SE MODIFICA: 6 strings para los 6 estados de error
│   │   │   │   └── xml/
│   │   │   │       └── network_security_config.xml   # NUEVO: declara RFC 1918 cleartext
│   │   │   └── AndroidManifest.xml                   # SE MODIFICA: referencia NSC + android:usesCleartextTraffic="false"
│   │   └── test/
│   │       └── java/com/example/appservicesce/
│   │           ├── data/
│   │           │   └── ArticuloParserTest.java       # NUEVO: unit tests sobre fixtures
│   │           └── config/
│   │               └── ConfigStoreTest.java          # NUEVO: unit tests del store (modo Robolectric si procede; ver research §Testing)
│   │   └── androidTest/
│   │       └── java/com/example/appservicesce/
│   │           ├── ConfigActivityTest.java           # NUEVO (Espresso): ingreso + persistencia
│   │           └── QueryFlowTest.java                # NUEVO (Espresso): flujo de consulta exitosa + un error
│   └── build.gradle.kts                              # SE MODIFICA: +androidx.security:security-crypto
├── gradle/libs.versions.toml                         # SE MODIFICA: +security-crypto
├── build.gradle.kts                                  # NO SE MODIFICA
└── settings.gradle.kts                               # NO SE MODIFICA
```

**Structure Decision**: Se usa la **opción Mobile + API** del template, quedándonos con el lado `android/` (el otro lado — `api/` — vive en el repo `api_odoo`, fuera de este repo). Se introducen tres paquetes nuevos Java (`data`, `config`, `model`) para alojar las clases nuevas sin tocar el paquete raíz existente y sin requerir refactor global.

## Complexity Tracking

Sin violaciones de constitución. Tabla vacía.
