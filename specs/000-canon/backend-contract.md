# Contrato con el backend

## Backend

El APK consume exclusivamente la API HTTP del proyecto **API Odoo**. Ese
proyecto es el único origen de datos del APK. Cualquier cambio en el
contrato HTTP del backend debe coordinarse con el equipo del backend,
reflejarse en el canon del APK y en la configuración implementada antes de
que el APK se despliegue contra ese backend.

## Protocolo

- HTTP sobre TLS (HTTPS) en producción.
- Cleartext HTTP permitido solo para hosts de desarrollo bien conocidos (direcciones RFC 1918 en LAN de dev y `10.0.2.2` para emuladores Android), declarado vía la Network Security Configuration de Android y controlado por tipo de build.
- Formato de intercambio: JSON. El APK no acepta XML.

## Autenticación

Toda petición al backend viaja con un encabezado `Authorization: Bearer <token>`.

- El token se emite en el backend y es revocable por el administrador.
- El token es **per-terminal**: una terminal nunca comparte su token con otra.
- El token se almacena localmente en almacenamiento cifrado (ver [security.md](security.md)).
- No se usa JWT. El token es opaco para el APK.

## Operación consultada

En su alcance actual, el APK ejerce una única operación del backend: **buscar
artículo por código de barras**. Esa operación:

- Recibe como entrada: el código de barras escaneado, el `pos_config_id` de la terminal y, opcionalmente, filtros de variante seleccionados por el operador (talla, color).
- Devuelve: datos del artículo encontrado (nombre, precio base, precio de oferta cuando aplica, stock en la sucursal de la terminal, metadatos de categoría y atributos) y una lista de disponibilidades del mismo artículo en otras sucursales visibles al lector.
- La ruta concreta, los nombres de query params y la forma JSON exacta se fijan en el spec de la feature que entrega esta integración (`specs/001-*`).

## Compatibilidad del contrato

- **Forma JSON del artículo:** mientras no se emita una nueva versión de la API, los nombres de campo visibles al APK se mantienen estables. Un cambio de nombre (por ejemplo, renombrar `caaPrecio` a `price`) es un cambio de contrato y requiere un cambio de versión en el backend y una feature en el APK.
- **Campos nulos:** el backend puede devolver `null` en campos para los que no tiene equivalente real. El APK no debe tratar `null` como error estructural; el parser diferencia "artículo no encontrado" (señal explícita) de "campo opcional ausente" (valor nulo tolerable).
- **`disponibles` como string JSON embebido:** la lista de disponibilidades viaja como una cadena JSON serializada dentro del JSON principal. El APK la deserializa en un segundo paso. Esta particularidad existe por compatibilidad histórica y debe mantenerse hasta que el backend emita una versión que la elimine.

## Estados de error distinguibles

El APK debe distinguir y renderizar de manera diferenciada:

- **Artículo no encontrado:** respuesta exitosa del backend sin identificador de artículo (solo con el código de barras poblado). No es un error técnico.
- **Fallo de red:** no se alcanza el backend (timeout, DNS, red inalcanzable).
- **Autenticación rechazada:** el backend respondió con código 401.
- **Backend no disponible:** el backend respondió con código 5xx o cerró la conexión.
- **Configuración incompleta:** falta base URL, token, o `pos_config_id`. El APK no envía la petición.
- **Parseo fallido:** el backend respondió pero su cuerpo no se puede interpretar como el contrato esperado.

Estos seis estados corresponden a los seis mensajes mínimos exigidos en la
constitución §15 (Usability Requirements). Colapsar dos de ellos en un
mismo mensaje es un defecto.
