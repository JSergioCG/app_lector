# Restricciones de seguridad

Este documento fija los requisitos de seguridad a nivel sistema. La
constitución §14 los enuncia; este documento los especializa para la
operación concreta del APK.

## Material sensible

- **Token Bearer:** el único secreto operado por el APK. Identifica a la terminal frente al backend y permite consultas a su nombre.
- **Credenciales de dependencias externas distintas del backend:** no aplica en el alcance actual. Si en una feature futura el APK consume otros servicios con credenciales propias, ese spec debe explicitar cómo las maneja.

## Almacenamiento

- El token se almacena cifrado en el dispositivo, utilizando primitivas de
  almacenamiento cifrado del sistema Android (preferencias cifradas
  respaldadas por Keystore). Almacenar el token en archivos planos, en
  `SharedPreferences` sin cifrar, en logs o en código fuente está prohibido.
- La base URL y el `pos_config_id` no son secretos y pueden residir en
  preferencias locales no cifradas.

## Transporte

- En producción, toda comunicación con el backend debe viajar sobre HTTPS.
- Cleartext HTTP está permitido únicamente contra hosts de desarrollo bien
  conocidos (direcciones RFC 1918 en LAN de desarrollo y `10.0.2.2` para
  emuladores Android), declarado vía la Network Security Configuration de
  Android y restringido al tipo de build de desarrollo.

## Validación de entrada

- Todo valor ingresado por el operador o por el técnico (código de barras,
  base URL, token, `pos_config_id`) se valida antes de llegar al cliente
  HTTP. Una entrada inválida renderiza un mensaje en pantalla; no se envía
  petición.
- El APK trata las respuestas del backend como no confiables a nivel de
  forma: una respuesta que no cumple el contrato declarado produce el
  estado "error de parseo" en vez de propagarse como ruptura funcional.

## Secretos en el repositorio

- Tokens, API keys y material de autenticación de terceros no se
  comprometen al repositorio.
- `local.properties` y archivos equivalentes portadores de secretos
  permanecen fuera del control de versiones.
- Un keystore del repositorio se admite solo para firma de builds de
  depuración; keystores de release jamás.

## Artefactos de depuración en release

- Valores quemados en código con propósito de depuración (códigos de barras
  de prueba, tokens falsos, hosts fijos, auto-disparo de consultas al abrir
  la pantalla) no pueden formar parte de un build de release.
- Si un spec introduce un helper de depuración, ese spec debe describir
  cómo el helper se compila fuera del artefacto de release o se desactiva
  en él.
