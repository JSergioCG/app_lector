# Configuración por terminal

Cada instalación del APK en una terminal lleva un conjunto mínimo de valores
configurables. Estos valores los fija el técnico de provisioning y no son
accesibles al operador de piso para edición.

## Valores configurables

| Valor | Propósito | Dónde se obtiene | Persistencia requerida |
|---|---|---|---|
| Base URL del backend | Dirección del backend que esta terminal consulta. | Provisto por el administrador en la hoja de provisioning. | Preferencias locales. Legible en cualquier estado del APK. |
| Token Bearer | Autenticación de la terminal frente al backend. | Emitido por el administrador del backend. Único por terminal. | Almacenamiento cifrado (ver [security.md](security.md)). |
| `pos_config_id` | Identificador de la sucursal en el backend. Determina stock de qué ubicación se consulta. | Provisto por el administrador junto con el token. | Preferencias locales. |

## Valores no configurables

- Idioma de la interfaz: monolingüe español.
- Esquema de colores: tema de la aplicación (puede cambiar en futuras features, no es configuración por terminal).
- Reglas de negocio (precios, descuentos, filtros): las impone el backend; el APK no las configura.

## Reglas sobre la configuración

- **Alcanzable desde el propio APK.** La configuración se edita desde la UI del APK sin reinstalar ni editar archivos del dispositivo.
- **Reinstalar no borra configuración por omisión.** Una reinstalación encima del mismo APK conserva los valores configurados, salvo una acción explícita de "borrar datos" del sistema operativo. Un upgrade por versión nueva del APK conserva los valores.
- **Configuración incompleta bloquea consultas.** Si falta base URL, token o `pos_config_id`, el APK no envía peticiones al backend; en su lugar renderiza el estado "configuración incompleta" definido en [ui-flow.md](ui-flow.md).
- **El token no se muestra en claro.** Al editar la pantalla de configuración, el token no se renderiza en claro por defecto; el técnico puede optar por revelarlo durante la edición.

## Valores derivables, no configurables

- La identidad del backend (por ejemplo, su versión de API) no se configura por terminal; se consulta al backend o se asume estable mientras la base URL no cambie.
- La lista de sucursales visibles al lector no se configura por terminal; es un estado del backend que el APK solo consume (indirectamente, al recibir disponibilidades).
