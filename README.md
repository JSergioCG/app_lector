# App Lector CE

APK Android para los operadores de piso de Casa Elena. Convierte un código
de barras escaneado en información de artículo (nombre, precio, stock,
disponibilidades) consultando el backend **API Odoo** (`api_odoo`, proyecto
Laravel aparte).

## Estado

Este repo sigue disciplina **SpecKit**:

- Constitución y canon base en [`.specify/memory/constitution.md`](.specify/memory/constitution.md) y [`specs/000-canon/`](specs/000-canon/).
- Feature activa: [`specs/001-app_lector_integracion_api_odoo/`](specs/001-app_lector_integracion_api_odoo/) — integración con el nuevo backend sin rediseño de UI. Ver `spec.md`, `plan.md`, `research.md`, `tasks.md`, `contracts/`.

## Compilar

Desde Android Studio: **Build → Make Project**.

Desde CLI (requiere `JAVA_HOME` apuntando al JBR de Android Studio):

```
./gradlew assembleDebug
```

Tests unitarios (JVM):

```
./gradlew testDebugUnitTest
```

## Provisionar una terminal

1. Instalar el APK (`./gradlew installDebug` o Android Studio).
2. Abrir el APK. Si la configuración está incompleta, la pantalla principal
   muestra "configuración incompleta".
3. Entrar a **Configuración** desde la UI principal (al tocar el texto de
   sucursal). Ingresar:
   - **URL base del backend** — ej. `http://10.0.2.2:8000` para emulador
     contra el servidor Laravel en `127.0.0.1:8000` del host de desarrollo;
     en producción: `https://<host-de-sucursal>` (ver [quickstart](specs/001-app_lector_integracion_api_odoo/quickstart.md)).
   - **Token Bearer** — emitido por el administrador del backend.
   - **pos_config_id** — id de la `pos.config` de esta sucursal.
4. Guardar. Volver a la principal y escanear un código.

Para el detalle completo del smoke test end-to-end y la tabla de estados de
error, ver [quickstart.md](specs/001-app_lector_integracion_api_odoo/quickstart.md).

## Seguridad

- El token Bearer se persiste cifrado con `EncryptedSharedPreferences`
  respaldado por Android Keystore. Nunca se registra en logs ni se incluye
  en mensajes de error.
- HTTPS es obligatorio en release, con excepción para rangos privados RFC 1918
  (LAN interna de sucursal) declarados explícitamente en
  [`res/xml/network_security_config.xml`](app/src/main/res/xml/network_security_config.xml).
  El overlay de debug (`app/src/debug/res/xml/`) añade `localhost`,
  `127.0.0.1` y `10.0.2.2`.
- El campo de código de barras arranca vacío en todos los builds (no hay
  auto-prefill de pruebas); se dispara una consulta sólo al escanear
  (paste de >1 caracter) o al presionar Enter / Done / Search en el teclado.

## Estructura relevante

```
app/src/main/java/com/example/appservicesce/
  App.java                 # Application subclass + service locator.
  PrincipalActivity.java   # Pantalla principal (UI legacy conservada).
  ActivityConfig.java      # Pantalla de configuración (ampliada feature 001).
  Shoes.java               # Modelo UI legacy (ahora con posConfigId).
  data/                    # Cliente HTTP, repositorio, parser, estado.
  config/                  # TerminalConfig + ConfigStore (cifrado del token).
  model/                   # Articulo, Disponibilidad.
```
