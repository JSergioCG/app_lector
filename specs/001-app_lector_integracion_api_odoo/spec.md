# Feature Specification: Integración del APK con la API Odoo

**Feature Branch**: `feature-app_lector_integracion_api_odoo`
**Created**: 2026-11-26
**Status**: Draft
**Input**: Integración del APK Android legacy con el nuevo backend API Odoo, con el mínimo cambio en código Android. Sin rediseño de UI, sin migrar HTTP a Retrofit, sin Material 3, sin tocar layouts XML (todo eso queda para una feature C posterior).

## Change Declaration *(mandatory)*

- **Primary change classification**: Behavioral Change.
  Razón: cambia el comportamiento runtime (backend consumido, esquema de autenticación, parámetros enviados, mensajes de error distinguibles) sin reducir compatibilidad para el operador de piso en condiciones nominales.
- **Canon references**:
  - [specs/000-canon/overview.md](../000-canon/overview.md) — propósito del sistema, operadores.
  - [specs/000-canon/domain.md](../000-canon/domain.md) — definición de Artículo, Variante, Terminal, `pos_config_id`, Token.
  - [specs/000-canon/backend-contract.md](../000-canon/backend-contract.md) — contrato HTTP, autenticación Bearer, seis estados de error distinguibles, `disponibles` como string JSON embebido.
  - [specs/000-canon/ui-flow.md](../000-canon/ui-flow.md) — flujo de escaneo, flujo de refinamiento por variante, flujo de configuración, estados visibles al operador.
  - [specs/000-canon/configuration.md](../000-canon/configuration.md) — valores configurables por terminal (base URL, token, `pos_config_id`) y reglas sobre esa configuración.
  - [specs/000-canon/security.md](../000-canon/security.md) — almacenamiento cifrado del token, HTTPS en producción, prohibición de artefactos de depuración en release.
- **Impact analysis**: el canon describe el sistema objetivo (ya integrado con la API Odoo); el APK en el repo hoy no cumple ese canon en varios puntos observables (base URL hardcodeada apuntando al backend ASP.NET viejo, autenticación por checksum, parámetro `pos_config_id` inexistente, token no almacenado cifrado, errores colapsados en un único toast, auto-consulta de depuración activa). Esta feature cierra la brecha mediante un cambio Behavioral de mínimo scope, dejando intactos layouts, temas y stack de UI. No invalida ningún documento del canon; los aplica.
- **Migration notes**: ver sección **Migración y provisioning** más abajo (recomendadas, no obligatorias: el cambio no rompe el contrato observable del operador en flujos nominales; sí requiere acción del administrador del backend y del técnico por cada terminal).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Consulta de artículo contra el nuevo backend (Priority: P1)

El operador de piso escanea un código de barras. El APK, con base URL, token Bearer y `pos_config_id` previamente configurados por el técnico, consulta el nuevo backend `/api/v1/articulo` enviando `code_bar`, `pos_config_id` y, cuando el operador ya seleccionó variantes, los filtros correspondientes. Recibe la respuesta JSON, la parsea (incluyendo `disponibles` como string JSON embebido) y la renderiza en la pantalla principal con los mismos elementos visuales que hoy (artículo, precio, precio de oferta cuando no es nulo, categoría, disponibilidades en otras sucursales).

**Why this priority**: es el flujo único y definitorio del APK. Sin esta historia, el APK no entrega su propósito. Todo lo demás existe para habilitarla o para que no se degrade.

**Independent Test**: con una terminal ya configurada (base URL, token válido y `pos_config_id` de una `pos.config` visible al lector), escanear `77IAR00001`. Se renderiza "ROSA VITA / Brasier amplia cobertura / Patio Design" con stock de la sucursal, precio base y precio de oferta cuando corresponda, y una lista poblada de disponibilidades del artículo en otras sucursales visibles.

**Acceptance Scenarios**:

1. **Given** una terminal con base URL, token y `pos_config_id=1` configurados y el backend Laravel en marcha, **When** el operador introduce el código `77IAR00001` (13 caracteres), **Then** el APK envía exactamente una petición `GET /api/v1/articulo?code_bar=77IAR00001&pos_config_id=1` con header `Authorization: Bearer <token>`, no envía el parámetro `id` legacy, recibe 200 OK, y renderiza el artículo con nombre, categoría, stock de la sucursal, precio base y lista de disponibilidades.
2. **Given** la misma terminal, **When** el operador escanea un código cuya respuesta incluye `caaPrecioOferta` no nulo, **Then** el APK muestra el precio de oferta en pantalla.
3. **Given** la misma terminal, **When** la respuesta trae `caaPrecioOferta` nulo, **Then** el APK no muestra sección/badge de oferta y el precio base se renderiza como único precio.
4. **Given** la misma terminal, **When** la respuesta trae `disponibles` como cadena JSON embebida que contiene cuatro elementos, **Then** la lista de disponibilidades en pantalla puebla los cuatro elementos con sus respectivos almacén/color/talla/stock.
5. **Given** la misma terminal, **When** el operador toca un botón de variante (color o talla) sobre un artículo ya mostrado, **Then** el APK recompone el código de barras según la selección y dispara una nueva petición con los filtros vigentes.

---

### User Story 2 - Provisioning de la terminal (Priority: P2)

El técnico de provisioning abre una terminal recién instalada, entra a la pantalla de configuración del APK e ingresa base URL del backend, token Bearer emitido por el administrador y `pos_config_id` asignado. Guarda y vuelve a la pantalla principal. Realiza una consulta de verificación para confirmar que la terminal está operativa.

**Why this priority**: sin esta historia, ninguna instancia del APK alcanza el estado "lista para operar". Es prerrequisito operativo del P1 pero su scope es más acotado (una superficie de configuración por terminal).

**Independent Test**: en una instalación limpia del APK, abrir la pantalla principal, confirmar que renderiza el estado "configuración incompleta" (del canon [ui-flow.md](../000-canon/ui-flow.md)); abrir la pantalla de configuración desde la UI; introducir base URL, token y `pos_config_id`; guardar; volver a la pantalla principal; realizar una consulta que debe tener éxito con un código conocido.

**Acceptance Scenarios**:

1. **Given** un APK recién instalado sin configuración previa, **When** el operador abre la pantalla principal e intenta escanear, **Then** el APK no envía petición alguna y renderiza "configuración incompleta".
2. **Given** el mismo APK, **When** el técnico abre la pantalla de configuración desde la UI y guarda base URL, token y `pos_config_id` válidos, **Then** los tres valores quedan persistidos (el token en almacenamiento cifrado, los otros dos en preferencias locales no cifradas), y una consulta inmediata con un código válido devuelve resultado.
3. **Given** una terminal ya configurada, **When** el técnico vuelve a la pantalla de configuración, **Then** el campo del token no se muestra en claro por defecto; existe una opción para revelarlo durante la edición.
4. **Given** una terminal ya configurada, **When** se instala una versión nueva del APK (upgrade), **Then** base URL, token y `pos_config_id` previos siguen presentes y la primera consulta funciona sin re-provisioning.

---

### User Story 3 - Estados de error distinguibles (Priority: P2)

El APK deja de resumir toda falla en un toast genérico de parseo. Cada una de las seis condiciones enumeradas en [specs/000-canon/backend-contract.md](../000-canon/backend-contract.md) produce un mensaje diferente y accionable. El operador puede distinguir "este código no existe en catálogo" de "no hay red" de "el token no es válido".

**Why this priority**: sin esta historia, la P1 queda operativa pero frágil en campo. Se puede desplegar sin ella, pero cualquier incidente real resulta en escaladas al soporte por mensajes indistinguibles.

**Independent Test**: inducir cada una de las seis condiciones de error y verificar que el mensaje mostrado es diferente de los otros cinco.

**Acceptance Scenarios**:

1. **Given** una terminal configurada con un código inexistente, **When** se escanea, **Then** el APK renderiza "artículo no encontrado" distinguible del error de parseo, sin estados inconsistentes.
2. **Given** una terminal configurada con backend apagado, **When** se escanea, **Then** el APK renderiza "backend no disponible" o "fallo de red" según el caso (timeout vs. 5xx), distinguible entre sí y de los otros estados.
3. **Given** una terminal configurada con token inválido o revocado (respuesta 401), **When** se escanea, **Then** el APK renderiza "autenticación rechazada", distinguible del resto, con indicación clara de que requiere re-provisioning.
4. **Given** una terminal donde el backend respondió 200 pero con un cuerpo que no cumple el contrato esperado, **When** se procesa la respuesta, **Then** el APK renderiza "parseo fallido", distinguible de "artículo no encontrado".
5. **Given** una terminal sin alguno de los tres valores de configuración (base URL, token, o `pos_config_id`), **When** se escanea, **Then** el APK no envía petición y renderiza "configuración incompleta", nombrando cuál de los tres falta.

---

### User Story 4 - Artefactos de depuración fuera de release (Priority: P3)

La auto-consulta de prueba quemada en código (`PrincipalActivity.java:528`) y cualquier otro valor hardcodeado de depuración no viajan en un build de release. Un operador que abre el APK por primera vez ve el campo de código vacío y no se dispara ninguna consulta al abrir la pantalla.

**Why this priority**: higiene y requisito de la constitución §14. No bloquea la operación nominal pero deja la base lista para el rediseño posterior (Feature C) sin arrastrar artefactos.

**Independent Test**: compilar un build de release del APK; abrir la pantalla principal en un dispositivo recién provisionado; verificar que no se dispara consulta al backend hasta que el operador escanee un código real.

**Acceptance Scenarios**:

1. **Given** un build de release del APK, **When** el operador abre la pantalla principal, **Then** el campo de código inicia vacío y no se dispara petición al backend.
2. **Given** un build de debug del APK, **When** el operador abre la pantalla principal, **Then** es admisible que un helper de depuración precargue valores de prueba, siempre que ese helper no forme parte del artefacto de release.

---

### Edge Cases

- **El backend devuelve respuesta exitosa con `artId` nulo y solo `lotCodigoBarras` poblado** (semántica legacy para "no encontrado", documentada en [backend-contract.md](../000-canon/backend-contract.md)): el APK la interpreta como "artículo no encontrado", no como respuesta válida ni como error de parseo.
- **El operador selecciona un color sin seleccionar talla**: el APK envía el filtro de color igual (`idCol` con valor, `idTam` con valor nulo o ausente). El backend aplica el filtro de color. Este comportamiento está decidido en [ALINEACION-ETAPA-0.md §11.1](../../ALINEACION-ETAPA-0.md) (referencia externa, no parte del canon), que corrige un bug del sistema legacy.
- **El backend devuelve un `pos_config_id` no reconocido como visible al lector**: 422. El APK renderiza "backend no disponible" o un submensaje más específico que distinga configuración en el servidor vs. en la terminal (ver clarification Q1 más abajo).
- **La red cae a mitad de petición**: el APK no reintenta silenciosamente; renderiza "fallo de red" y deja el campo listo para un nuevo intento manual.
- **Upgrade del APK encima de una instalación previa**: la configuración persistida sobrevive; no se requiere re-provisioning.
- **Instalación limpia (datos borrados por el sistema operativo)**: la configuración se pierde por diseño del sistema operativo; el APK entra en estado "configuración incompleta" y requiere re-provisioning por el técnico.

## Requirements *(mandatory)*

### Functional Requirements

#### Consulta del backend

- **FR-001**: El APK DEBE enviar cada consulta de artículo al backend como `GET` con los parámetros de query `code_bar` (requerido) y `pos_config_id` (requerido), y los filtros opcionales de variante que el operador haya seleccionado.
- **FR-002**: El APK DEBE adjuntar a cada consulta el header `Authorization: Bearer <token>`.
- **FR-003**: El APK NO DEBE enviar el parámetro `id` (checksum legacy del sistema viejo): se retira del contrato.
- **FR-004**: El APK DEBE resolver la base URL a partir de la configuración persistida de la terminal; no DEBE existir una URL por defecto hardcodeada que apunte a un backend real.
- **FR-005**: El APK DEBE parsear la respuesta JSON del backend respetando los nombres de campo del contrato declarado por el canon ([backend-contract.md](../000-canon/backend-contract.md)), tolerando valores nulos en campos opcionales.
- **FR-006**: El APK DEBE deserializar el campo `disponibles` como cadena JSON embebida (string → array) y poblar la lista de disponibilidades a partir del resultado.

#### Configuración por terminal

- **FR-007**: El APK DEBE ofrecer una superficie accesible desde su propia UI para que el técnico edite base URL, token Bearer y `pos_config_id`, sin reinstalar el APK ni editar archivos en el dispositivo.
- **FR-008**: El APK DEBE persistir el token en almacenamiento cifrado respaldado por primitivas del sistema Android.
- **FR-009**: El APK DEBE persistir base URL y `pos_config_id` en almacenamiento local que sobreviva reinicios y upgrades del APK.
- **FR-010**: Al editar la pantalla de configuración, el APK NO DEBE mostrar el token en claro por defecto; DEBE existir un control explícito para revelarlo durante la edición.
- **FR-011**: El APK DEBE validar los tres valores (base URL con esquema válido y sin credenciales embebidas; `pos_config_id` como entero positivo; token no vacío) antes de aceptarlos; una entrada inválida NO DEBE llegar al almacenamiento ni al cliente HTTP.

#### Estados de error distinguibles

- **FR-012**: El APK DEBE distinguir los seis estados enumerados en [backend-contract.md](../000-canon/backend-contract.md) (artículo no encontrado, fallo de red, autenticación rechazada, backend no disponible, configuración incompleta, parseo fallido) y renderizar un mensaje distinto para cada uno.
- **FR-013**: El APK NO DEBE colapsar dos de esos estados en el mismo mensaje. Un toast genérico "Error de Conversión JSON" que absorba fallos de red o autenticación es un defecto.
- **FR-014**: Si la configuración está incompleta (falta base URL, token o `pos_config_id`), el APK NO DEBE enviar petición al backend; DEBE renderizar "configuración incompleta" y, cuando sea posible, indicar cuál valor falta.

#### Seguridad y transporte

- **FR-015**: El APK DEBE usar HTTPS para hablar con el backend en builds de release (ver clarification Q2 para la política exacta).
- **FR-016**: El APK NO DEBE registrar el token Bearer en logs del sistema, en mensajes de error mostrados al operador, ni en reportes de crash.
- **FR-017**: Los artefactos de depuración (códigos hardcodeados, auto-consultas al abrir pantalla, tokens falsos) NO DEBEN formar parte del artefacto de release del APK.

#### Preservación del flujo existente

- **FR-018**: El APK DEBE preservar el flujo de refinamiento por variante descrito en [ui-flow.md](../000-canon/ui-flow.md): tocar un botón de variante dispara una nueva consulta con los filtros vigentes.
- **FR-019**: El APK DEBE preservar la regla de disparo actual (consulta cuando el código completo está presente en el campo de barras) sin cambios observables en la latencia percibida por el operador respecto al comportamiento actual bajo backend disponible.
- **FR-020**: El APK NO DEBE introducir en esta feature cambios en los layouts XML existentes, ni cambios de tema visual, ni migración a Material 3; el único layout nuevo admisible es el de la pantalla de configuración si se decide que tenga vida propia (ver clarification Q3).

### Key Entities

Las entidades del dominio ya están definidas en [specs/000-canon/domain.md](../000-canon/domain.md). Esta feature no introduce entidades nuevas; sí formaliza en el APK la representación de dos de ellas que hasta ahora no existían como estado de primer nivel:

- **Configuración de terminal**: tripleta (base URL, token Bearer, `pos_config_id`) persistida localmente. El token vive cifrado. Los otros dos valores viven en preferencias no cifradas.
- **Estado de consulta**: valor enumerado que la UI usa para renderizar el resultado o uno de los seis estados de error distinguibles. Vive en memoria; no se persiste entre sesiones.

## Clarifications *(resolver antes de `/speckit.plan`)*

### Q1 — Nivel de acceso a la configuración

**Context**: FR-007 obliga a tener una superficie de configuración dentro del APK; FR-010 pide no mostrar el token en claro por defecto. El canon ([configuration.md](../000-canon/configuration.md)) dice que el operador de piso no edita configuración, pero el APK actual tiene su pantalla `ActivityConfig` accesible sin barreras.

**What we need to know**: ¿La pantalla de configuración queda accesible desde la UI principal sin restricción (como hoy), o se exige una barrera (PIN de técnico, gesto oculto, flag de debug build) para alcanzarla?

**Suggested Answers**:

| Option | Answer | Implications |
|--------|--------|--------------|
| A | Sin barrera, misma accesibilidad que hoy. | Menor fricción operativa. Riesgo: un operador puede entrar al menú y editar el token o el `pos_config_id` por accidente o a propósito. |
| B | Barrera por PIN de técnico de 4-6 dígitos, configurable y persistido localmente. | Reduce el riesgo de edición accidental; introduce un valor nuevo (PIN) en la configuración y su UX. |
| C | La configuración solo se alcanza en builds de debug; en release vive detrás de un gesto oculto (p. ej. long-press largo en un área neutra). | Protección implícita; la documentación de provisioning debe enseñar el gesto al técnico. |
| Custom | Otra. | — |

**Your choice**: _[Pendiente]_

---

### Q2 — Política de HTTPS en release

**Context**: La constitución §14 dice que la red en producción es HTTPS, con excepción permitida para hosts de desarrollo bien conocidos declarados por Network Security Configuration y por tipo de build. En las sucursales de Casa Elena, la red interna puede servir al backend por HTTP si éste está en la misma LAN.

**What we need to know**: ¿La política para builds de release es HTTPS obligatorio sin excepciones, o se admite HTTP contra rangos privados (LAN interna RFC 1918) también en release?

**Suggested Answers**:

| Option | Answer | Implications |
|--------|--------|--------------|
| A | HTTPS obligatorio en release, sin excepciones. HTTP solo en debug builds. | Mayor seguridad, requiere que el backend en cada sucursal tenga certificado (incluso self-signed admitido vía configuración). |
| B | HTTPS en release por defecto, pero se admite HTTP contra 10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16 declarado en Network Security Configuration. | Flexibilidad operativa; mantiene prohibición de HTTP contra IPs públicas. |
| C | HTTP admitido sin restricciones en release para esta feature; endurecer política en feature posterior. | Deuda explícita. Solo aceptable si el despliegue inmediato lo exige. |
| Custom | Otra. | — |

**Your choice**: _[Pendiente]_

---

### Q3 — Destino del selector de sucursal existente

**Context**: Hoy la `PrincipalActivity` tiene un grid de 25 botones de sucursal (más la lista embebida en `ActivityConfig.java:44-68`) pensado para que el operador elija a qué almacén consultar. En el nuevo modelo cada terminal tiene UN `pos_config_id` fijo; la idea de que el operador cambie de sucursal desde la UI principal deja de tener sentido.

**What we need to know**: ¿Qué pasa con ese grid de 25 botones en esta feature?

**Suggested Answers**:

| Option | Answer | Implications |
|--------|--------|--------------|
| A | Se mantiene visible pero no interactivo; muestra únicamente la sucursal configurada (sin permitir cambiar). | Cambio UI mínimo; conserva el aspecto actual. |
| B | Se oculta/retira en esta feature. La lista de 25 IDs hardcodeada en `ActivityConfig.java` queda sin uso. | Menos ruido visual, pero sí toca layouts (contradice FR-020). Requiere revisar FR-020 o excepcionar. |
| C | Se reinterpreta: cada botón envía un `pos_config_id` distinto almacenado en una tabla local de mapeo configurada por el técnico. | Mayor flexibilidad operativa (un operador puede consultar stock en otra sucursal desde la misma terminal); amplía scope de la feature. |
| Custom | Otra. | — |

**Your choice**: _[Pendiente]_

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Después de configurar una terminal (base URL + token + `pos_config_id`), un operador novato completa su primera consulta de artículo exitosa con un código real en menos de 10 segundos a partir del escaneo, sin asistencia.
- **SC-002**: Ninguna consulta disparada por un operador contra un backend operativo, con configuración válida y código existente, cae en el estado "parseo fallido" en más del 1% de los casos de prueba de aceptación (medido sobre el set de códigos de validación acordado con el administrador del backend).
- **SC-003**: El 100% de los seis estados de error del canon rinde un mensaje diferente y accionable en la pantalla principal (verificable por checklist de UX).
- **SC-004**: El tiempo de provisioning de una terminal nueva (desde instalar el APK hasta completar una primera consulta exitosa) se mantiene por debajo de 5 minutos para un técnico que ya tiene a mano la hoja de provisioning con los tres valores.
- **SC-005**: Un APK de release instalado en una terminal recién provisionada no dispara ninguna consulta al backend antes de que el operador escanee el primer código.
- **SC-006**: El token Bearer no aparece en claro en ningún log del sistema, mensaje de error, reporte de crash ni archivo accesible al operador, verificable por inspección del dispositivo en un escenario de soporte.

## Assumptions

- **Assumption 1**: El backend ya expone `GET /api/v1/articulo` con la forma documentada en el canon y en la referencia externa [BRIEF-FEATURE-B-001.md](../../BRIEF-FEATURE-B-001.md); esta feature no verifica ni condiciona el backend más allá del uso.
  *Reason*: Canon está silente sobre la ruta exacta y los nombres de parámetros; se asume según la referencia externa, que a su vez refleja la implementación de la Feature B del proyecto `api_odoo`.
- **Assumption 2**: El administrador del backend puede emitir un token Bearer por terminal y comunicarlo al técnico de provisioning por un canal fuera de banda (no por el APK).
  *Reason*: Canon ([security.md](../000-canon/security.md)) exige que el APK no reciba el token por un canal automático inseguro; se asume que existe un procedimiento manual de provisioning.
- **Assumption 3**: La regla legacy de "disparar consulta cuando el campo llega a 13 caracteres" sigue vigente para esta feature; no se tocan los criterios de disparo.
  *Reason*: Canon ([ui-flow.md](../000-canon/ui-flow.md)) define el disparo en términos abstractos; la regla de 13 chars del APK actual satisface esa abstracción y modificar el disparador excede el scope de esta feature.
- **Assumption 4**: El valor de `pos_config_id` por defecto en los tests de aceptación es `1`, correspondiente a la única `pos.config` marcada `visible_en_lector=True` en el entorno Odoo de desarrollo. Backends con más `pos.config` visibles se validan en otras terminales según provisioning.
  *Reason*: Observación directa en la sesión actual del estado del backend de desarrollo.
- **Assumption 5**: El `pos_config_id` es un entero positivo. Si en el futuro el backend lo devuelve o acepta como otro tipo, se evalúa como feature aparte.
  *Reason*: Convención Odoo; canon no lo fija explícitamente.
- **Assumption 6**: El esquema de parsing del campo `disponibles` como string JSON embebido se preserva durante toda la vida de esta versión del endpoint; cualquier cambio del backend a este respecto es un cambio de contrato que requiere otra feature.
  *Reason*: Canon ([backend-contract.md](../000-canon/backend-contract.md)) lo exige explícitamente.

## Migración y provisioning *(opcional por Behavioral Change, incluido por relevancia operativa)*

Para cada terminal existente que se migre al nuevo backend:

1. El administrador del backend emite un token Bearer y asigna un `pos_config_id` al equipo.
2. El técnico instala el nuevo APK (upgrade sobre la versión instalada o instalación limpia).
3. El técnico abre la pantalla de configuración, ingresa base URL, token y `pos_config_id`, y guarda.
4. El técnico realiza una consulta de verificación con un código conocido.
5. La terminal queda operativa contra el nuevo backend.

No hay migración de datos en el APK (no persiste catálogo local). El contrato observable para el operador de piso se preserva en flujos nominales; los únicos cambios perceptibles son mensajes de error más informativos y la nueva superficie de configuración.

## Fuera de alcance de esta feature

Los siguientes puntos son explícitamente **no parte** de esta feature y se trabajan en features posteriores (ver referencia externa [FEATURE-C-PLACEHOLDER.md](../../FEATURE-C-PLACEHOLDER.md)):

- Rediseño visual, Material 3, Dynamic Color.
- Migración a un stack HTTP distinto (Retrofit, OkHttp estilo moderno) salvo que el plan determine que mantener el actual impide cumplir los FR de esta spec.
- ViewBinding en código nuevo (aunque está habilitado en `app/build.gradle.kts`).
- Nueva pantalla de resultado rediseñada.
- Internacionalización.
- Caché local de artículos o historial persistente de escaneos.
- Reintentos automáticos con backoff.
- Endpoint auxiliar para listar `pos.config` disponibles; el `pos_config_id` se provee manualmente al técnico.
