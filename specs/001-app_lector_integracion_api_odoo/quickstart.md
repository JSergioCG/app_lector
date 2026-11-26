# Quickstart — Feature 001

Guía rápida para que un desarrollador/técnico pueda compilar el APK, apuntarlo al backend `api_odoo` local y verificar el flujo end-to-end descrito en el spec.

## Prerrequisitos

- **Backend `api_odoo`** corriendo en WSL: `php artisan serve --host=127.0.0.1 --port=8000` en `/home/scruz/Projects/Laravel/api_odoo`. Verificar con:
  ```
  curl -s 'http://127.0.0.1:8000/api/v1/articulo?code_bar=77IAR00001&pos_config_id=1' \
       -H 'Authorization: Bearer <TOKEN>' \
       -H 'Accept: application/json' | head
  ```
- **Odoo local** corriendo con `pos_config_lector_visibility` instalado y al menos una `pos.config` con `visible_en_lector=True`.
- **Token Bearer** emitido vía `php artisan tinker` + Sanctum:
  ```
  $t = \App\Models\TerminalToken::create([...])->createToken('terminal-dev')->plainTextToken;
  ```
  (Procedimiento canónico del backend; el técnico recibe el string.)
- **Android Studio** (o `./gradlew`) + un emulador AVD o device físico.

## Compilar

```
cd D:\Casa_Elena\dev\APP_Lector\AppServicesCE
./gradlew assembleDebug
```

o desde Android Studio: **Build → Make Project**.

## Provisionar el emulador

1. Lanzar el emulador (AVD) desde Android Studio.
2. Instalar el APK: Android Studio corre `Run 'app'` automáticamente, o `./gradlew installDebug`.
3. Al abrir el APK por primera vez, la pantalla principal muestra "configuración incompleta".
4. Abrir **ActivityConfig** desde la UI principal.
5. Ingresar:
   - **Base URL**: `http://10.0.2.2:8000` (el emulador mapea `10.0.2.2` al `localhost` del host de Windows/WSL).
   - **Token Bearer**: el string emitido en los prerrequisitos.
   - **pos_config_id**: `1` (o el id de la `pos.config` visible en Odoo).
6. Guardar y volver a la principal.

## Smoke test end-to-end

1. En la principal, teclear o escanear `77IAR00001`.
2. El APK debe:
   - Enviar `GET http://10.0.2.2:8000/api/v1/articulo?code_bar=77IAR00001&pos_config_id=1` con `Authorization: Bearer <token>`.
   - Recibir 200 OK con el artículo.
   - Renderizar: nombre `ROSA VITA`, modelo `Brasier amplia cobertura`, categoría `Patio Design`, stock 3, precio base, precio oferta si aplica.
   - Poblar la lista de disponibilidades con los elementos de `disponibles`, incluyendo los botones de sucursal / talla / color dinámicamente.

3. Tocar un botón de talla o color → el APK re-consulta con `idTam` / `idCol` como override.
4. Tocar un botón de sucursal (p. ej. `VENTURA MALL`) → el APK re-consulta con `pos_config_id` tomado del elemento correspondiente de `disponibles`. El stock y precio en pantalla deben actualizarse al de esa sucursal.

## Pruebas de estados de error

| Prueba | Cómo inducir | Resultado esperado |
|---|---|---|
| Artículo no encontrado | Escanear `999NOEXISTE000` | Mensaje "artículo no encontrado", distinguible. |
| Fallo de red | Detener el backend o desconectar wifi del emulador | Mensaje "fallo de red" o "backend no disponible". |
| Autenticación rechazada | Ingresar token inválido en la config, reintentar escaneo | Mensaje "autenticación rechazada". |
| Backend no disponible | Backend corriendo pero devolviendo 500 (p. ej. detener Odoo para forzar error RPC) | Mensaje "backend no disponible". |
| Configuración incompleta | Borrar token en la pantalla de config y volver | Mensaje "configuración incompleta" indicando qué falta. |
| Parseo fallido | Apuntar la base URL a un mock que devuelva `<html>` | Mensaje "parseo fallido". |

## Correr los tests

```
./gradlew testDebugUnitTest            # Unit tests (parser, store, clasificador)
./gradlew connectedDebugAndroidTest    # Instrumented (Espresso) — requiere emulador o device
```

## Capturar fixtures nuevas

Si el contrato del backend cambia o querés regrabar fixtures:

```
curl -s 'http://127.0.0.1:8000/api/v1/articulo?code_bar=<X>&pos_config_id=<Y>' \
     -H 'Authorization: Bearer <TOKEN>' \
     -H 'Accept: application/json' \
     | python -m json.tool > AppServicesCE/app/src/test/resources/fixtures/articulo_ok.json
```

Verificar antes de commitear que no haya tokens o credenciales en las fixtures (FR-016).

## Troubleshooting

- **El APK no alcanza al backend desde el emulador**: confirmar `10.0.2.2:8000`, no `127.0.0.1:8000`. El AVD tiene su propio `localhost`.
- **El APK no acepta la base URL**: revisar que tenga esquema (`http://` o `https://`) y que no termine en `/`.
- **El APK dice "configuración incompleta" aunque guardé**: verificar que no quedó un campo vacío (en particular el token: después de ingresar, "Guardar" debe confirmar que no está vacío).
- **El APK compila pero no arranca con `NetworkOnMainThreadException`**: Volley maneja el I/O en su thread pool; si aparece esto es un bug introducido por el refactor (p. ej. llamar `apiOdooClient.getArticulo` sincrónico).
- **401 persistente con token válido**: regenerar el token con `tinker`; posiblemente el anterior fue revocado.
- **El backend devuelve 422 para `pos_config_id=2`**: la `pos.config` con ese id no está marcada `visible_en_lector=True`, o no existe. Marcarla desde Odoo admin o usar otro id.
