# Flujo de interacción del operador

## Pantalla principal

La pantalla principal del APK contiene:

- Un campo para el código de barras (poblado por scanner o tecleo).
- Un selector de sucursal (mostrando la sucursal configurada para la terminal).
- Selectores de variante (típicamente talla y color) cuando aplican al artículo.
- Un área de resultado donde se renderiza el artículo encontrado: nombre, precio base, precio de oferta (si lo hay), categoría, stock en la sucursal actual.
- Una lista de disponibilidades del artículo en otras sucursales visibles al lector.

## Flujo de escaneo

1. El operador escanea un código de barras.
2. Al completar la lectura del código (según la regla de longitud o terminador definida en la implementación), el APK dispara una consulta al backend con el código recibido, el `pos_config_id` configurado de la terminal, y los filtros de variante activos (si corresponde).
3. El APK pasa a estado "cargando".
4. Al recibir respuesta:
   - Si el artículo existe: se renderiza en el área de resultado.
   - Si no existe: se muestra el mensaje "artículo no encontrado".
   - Si hubo error: se muestra el mensaje correspondiente al tipo de error (ver [backend-contract.md](backend-contract.md)).
5. El campo de código queda listo para una nueva lectura.

## Flujo de refinamiento por variante

Cuando el artículo escaneado tiene variantes, el operador puede refinar su
consulta:

- Tocar un botón de variante (por ejemplo, un color específico) dispara una nueva consulta con el filtro añadido.
- El APK no permite estados ambiguos donde la combinación de filtros no se envía. Si el operador selecciona un color sin seleccionar talla, el filtro de color se envía igual; el backend decide cómo filtrar.
- Volver al estado "sin variante seleccionada" también dispara una consulta.

## Flujo de configuración

El operador no accede a la configuración. El técnico de provisioning:

1. Abre la pantalla de configuración desde el APK (no requiere reinstalar).
2. Ingresa o actualiza: base URL del backend, token Bearer, `pos_config_id` de la terminal.
3. Guarda. El APK persiste los valores (ver [configuration.md](configuration.md) y [security.md](security.md)).
4. Vuelve a la pantalla principal y realiza una consulta de verificación.

## Estados visibles al operador

| Estado | Cuándo se muestra | Qué ve el operador |
|---|---|---|
| Inicial | Al abrir la pantalla principal. | Campo vacío, sin resultado. |
| Cargando | Entre el disparo de la petición y su respuesta. | Indicador visual que la consulta está en curso. |
| Resultado | Respuesta exitosa con artículo. | Datos del artículo renderizados. |
| Sin resultado | Respuesta exitosa sin artículo. | Mensaje "artículo no encontrado". |
| Error de red | Fallo de red. | Mensaje específico distinguible. |
| Error de autenticación | HTTP 401. | Mensaje específico distinguible. |
| Backend no disponible | HTTP 5xx o conexión cerrada. | Mensaje específico distinguible. |
| Configuración incompleta | Falta base URL, token o `pos_config_id`. | Mensaje específico y, cuando corresponda, enlace o indicación a la pantalla de configuración. |
| Error de parseo | Respuesta no interpretable. | Mensaje específico distinguible. |
