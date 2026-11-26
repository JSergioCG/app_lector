# Dominio y vocabulario

Este documento fija el vocabulario del sistema. Cualquier cambio de nombre
requiere pasar por el flujo SpecKit; ningún spec puede introducir sinónimos
que generen deriva semántica (ver constitución §10).

## Objetos del dominio

### Artículo

Entidad que el operador consulta. Un artículo tiene un nombre comercial
(`artNombre`), una categoría, uno o más códigos de barras y cero o más
variantes. Dos códigos de barras distintos pueden apuntar al mismo
`artNombre` si corresponden a variantes distintas del mismo producto
comercial.

### Variante

Combinación de atributos (típicamente **Talla** y **Color**) asociada a un
artículo. Una variante se identifica por su propio código de barras y
expone su propio stock. El dominio del APK admite otros atributos
(fabricante, material, color de fabricante) que hoy son visibles como datos
de la respuesta pero no son usados como filtros por el operador.

### Disponibilidad

Conjunto de combinaciones (sucursal + variante) donde el mismo `artNombre`
está disponible con stock mayor a cero. La disponibilidad refiere a las
sucursales habilitadas para ser visibles al lector según la configuración
del backend; no incluye sucursales ocultas.

### Sucursal / punto de venta

Ubicación física donde la terminal está instalada. En el backend cada
sucursal se identifica por un **`pos_config_id`** (identificador nativo del
backend). Cada instalación del APK está asociada a exactamente una
sucursal configurada en provisioning.

### Precio y precio de oferta

Dos valores numéricos del artículo. El precio base siempre viene; el
precio de oferta puede ser nulo. Cuando el precio de oferta está presente,
el APK lo renderiza como la oferta vigente; cuando es nulo, no se muestra
badge de oferta.

### Terminal

Instancia instalada del APK. Cada terminal se autentica con un **token
Bearer** emitido por el backend, y tiene un `pos_config_id` asociado. El
par (token, `pos_config_id`) es la identidad de la terminal frente al
backend.

## Invariantes

- **Un `pos_config_id` por terminal.** Una terminal consulta siempre bajo su propio `pos_config_id`. El operador no puede cambiarlo sin pasar por el técnico de provisioning.
- **Un token por terminal.** El token es per-instalación y revocable. Cambiar el token requiere acción del administrador del backend.
- **Base URL configurable.** La dirección del backend no está hardcodeada en el APK; se configura al momento del provisioning.
- **Agrupación por `artNombre`.** Las disponibilidades del artículo escaneado se agrupan por su `artNombre` comercial, no por su código de barras específico.
