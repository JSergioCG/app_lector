# Visión general del sistema

## Propósito

El sistema **App Lector CE** es una aplicación Android (APK) utilizada por
operadores de piso en las sucursales de Casa Elena. Su propósito único es
convertir un código de barras escaneado en información accionable sobre el
artículo (nombre, precio, stock disponible, variantes y disponibilidad en
otras sucursales) en tiempo real.

El APK **no es** una aplicación de ventas, no realiza transacciones, no
escribe en el sistema de origen y no conserva un catálogo propio. Es un
cliente de consulta puro.

## Operadores

| Rol | Interacción con el sistema |
|---|---|
| Operador de piso | Escanea códigos de barras y lee los resultados en pantalla. No configura el APK. |
| Técnico de provisioning | Instala el APK en una terminal, configura el backend (URL base, token, identificador de terminal) y valida que la primera consulta funciona. |
| Administrador del backend | Emite tokens por terminal, los revoca, y controla qué puntos de venta son visibles al lector. Opera sobre el backend, no sobre el APK. |

## Flujo de alto nivel

1. El operador escanea (o teclea) un código de barras en la pantalla principal.
2. El APK ejecuta una consulta al backend con el código de barras, el identificador de la terminal y, cuando aplica, los filtros de variante seleccionados.
3. El backend responde con los datos del artículo que corresponden al código en la terminal actual, más la lista de disponibilidades del mismo artículo en otras ubicaciones visibles.
4. El APK renderiza el resultado. Si el artículo tiene variantes (talla, color), el operador puede refinar la consulta tocando botones de variante; cada refinamiento dispara una nueva consulta.
5. Si no hay resultado o hay un error, el APK renderiza un mensaje distinguible según la causa (artículo no existente, red caída, autenticación rechazada, backend no disponible, configuración incompleta, parseo fallido).

## Dependencias externas

El APK depende de un único backend HTTP externo, el proyecto **API Odoo**.
Ese backend es el único origen de datos del APK. Las características
puntuales del contrato HTTP (base URL, ruta, encabezados, forma de la
respuesta) se describen en [backend-contract.md](backend-contract.md).

## Lo que queda fuera del sistema

- Cualquier lógica de negocio que corresponda al ERP (precios, descuentos, reglas de inventario). El APK solo consume los valores que el backend ya calculó.
- Cualquier escritura en el sistema fuente (crear artículos, ajustar stock, registrar ventas).
- Sincronización offline o catálogo local persistente.
- Soporte multi-idioma. El APK es monolingüe en español.
