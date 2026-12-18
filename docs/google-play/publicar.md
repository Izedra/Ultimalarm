# Cómo publicar Ultimalarm en Google Play

## Lo que ya está listo

- [x] App en versión 1.0.0 (`versionCode` 1), `targetSdk` 36 (lo que pide Google Play desde el 31 de agosto de 2026) y Android 14 como mínimo.
- [x] Versión de lanzamiento optimizada (R8 y reducción de recursos) y firmada con la clave de subida.
- [x] Icono de 512 px y gráfico destacado (`icono-512.png`, `grafico-destacado-1024x500.png`).
- [x] Textos de la ficha (`ficha.md`), política de privacidad (`privacidad.md`), declaraciones de permisos (`permisos.md`) y respuestas de seguridad de los datos (`seguridad-de-datos.md`).

## Lo que necesita tu parte

1. **Cuenta de desarrollador de Google Play.** Regístrala en https://play.google.com/console (pago único de 25 USD y verificación de identidad).
2. **Clave de subida.** Está en los archivos del proyecto (`firma/ultimalarm-upload.jks` y `firma/LEEME-clave.txt`, con las contraseñas). Guárdala en un gestor de contraseñas o en un sitio seguro y **no la subas al repositorio**. Con la firma de apps de Google Play, si la pierdes Google puede cambiarla, pero el proceso es lento.
3. **Publicar la política de privacidad** en una URL pública. Lo más fácil: comparte de forma pública la página de la política de privacidad que te he dejado, o copia `privacidad.md` en Google Sites o en un gist público de GitHub. Rellena antes el correo de contacto.
4. **Capturas de pantalla** (de 2 a 8) desde tu móvil: la lista de alarmas, el editor en cada modo y la pantalla de alarma sonando.
5. **Vídeo** para la declaración del servicio en primer plano (ver `permisos.md`).

## Pasos en Play Console

1. **Crear aplicación:** nombre «Ultimalarm», idioma predeterminado Español (España) – es-ES, tipo Aplicación, gratuita.
2. **Configurar la app** (panel principal): rellena todo lo de `seguridad-de-datos.md` y `permisos.md`, y la ficha con `ficha.md`.
3. **Prueba cerrada** (obligatoria para cuentas personales creadas después del 13 de noviembre de 2023): crea una prueba cerrada, sube `ultimalarm-1.0.0.aab` y añade al menos **12 testers** que sigan apuntados **14 días seguidos**. Durante ese tiempo conviene que usen la app y que publiques alguna actualización si hace falta.
4. **Solicitar acceso a producción** desde el panel cuando se cumplan los 14 días. Google suele responder en unos 7 días.
5. **Producción:** crea la versión de producción con el mismo AAB (o uno más reciente) y envíala a revisión.

## Compilar una versión nueva

1. Sube `versionCode` (y `versionName`) en `app/build.gradle.kts`. Google Play no acepta dos AAB con el mismo `versionCode`.
2. Crea `keystore.properties` en la raíz del proyecto (no se sube al repositorio):

   ```
   storeFile=/ruta/a/ultimalarm-upload.jks
   storePassword=...
   keyAlias=upload
   keyPassword=...
   ```

3. Ejecuta `./gradlew :app:bundleRelease`. El AAB firmado queda en `app/build/outputs/bundle/release/app-release.aab`.

## Antes de enviar a producción, prueba en un móvil

- Crear una alarma de cada modo y comprobar que suena a su hora con el móvil bloqueado.
- Posponer (vuelve a sonar a los 10 minutos) y Apagar.
- Reiniciar el móvil sin desbloquearlo y comprobar que una alarma programada suena igualmente.
- Forzar la detención de la app, abrirla y comprobar que las alarmas siguen programadas.
- Cambiar la hora o la zona horaria del móvil.
