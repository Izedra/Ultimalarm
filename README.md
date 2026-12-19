# Ultimalarm

Aplicación de alarma para Android, escrita en Kotlin con Jetpack Compose (Android 14 o superior).

Además de la alarma única a una hora, permite:

- **Alarma única en un día concreto** (modo por defecto). Si no eliges día, suena hoy si la hora todavía no ha pasado, o mañana si ya ha pasado.
- **Repetición semanal**, marcando cada día de la semana por separado.
- **Repetición en días concretos**, por ejemplo el 10 de marzo, el 27 de agosto y el 3 de septiembre. Cada fecha puede ser de un año fijo o repetirse todos los años.

La interfaz es de estilo cristal (glassmorphism): tarjetas translúcidas sobre un fondo oscuro con manchas de color que toman el tono del fondo de pantalla del móvil.

## Estructura

- `core/`: lógica pura en Kotlin, sin dependencias de Android: el modelo de alarma y el cálculo de la próxima vez que suena. Se prueba con `./gradlew :core:test`.
- `app/`: la app Android con Jetpack Compose. Guarda las alarmas con Room (`app/schemas/` tiene el esquema de la base de datos).
  - `ui/glass/`: los componentes de cristal (tarjetas, interruptor, selector segmentado, botones).
  - `ui/list/` y `ui/editor/`: la lista de alarmas y el editor, con la rueda de la hora y el calendario.

## Compilar

Abre la carpeta en Android Studio, o desde la terminal:

```
./gradlew test             # pruebas
./gradlew :app:assembleDebug   # APK de depuración en app/build/outputs/apk/debug/
```

## Estado

1. ✅ Proyecto base, modelo de alarmas y cálculo de la próxima alarma.
2. ✅ Programar y hacer sonar las alarmas (AlarmManager, pantalla de alarma, reinicio del móvil).
3. ✅ Pantallas definitivas de estilo cristal: lista y editor con los tres modos.
4. ⏳ Pruebas en el móvil y preparación para Google Play.

## APK desde GitHub

GitHub Actions compila la app con el workflow [`APK`](.github/workflows/apk.yml):

- **En cada push a `main` y en cada pull request** pasa las pruebas y genera la APK. Descárgala en la pestaña **Actions**: abre el run y baja el artefacto `ultimalarm-apk` al final de la página.
- **A mano:** Actions > APK > **Run workflow**.
- **En cada push a `main` con los secretos de firma** publica además una **Release** `v0.1.<n>` con `ultimalarm.apk`.

El número de versión (`versionCode`) es el número de compilación de GitHub, así que siempre sube. Con la firma fija, cada APK nueva se instala encima de la anterior sin desinstalar y sin perder las alarmas.

### Actualizaciones dentro de la app

Las APK compiladas en GitHub consultan la última Release pública cada vez que se vuelve a la app (como mucho una vez por minuto) y, en segundo plano, cada hora. Si hay una versión nueva, aparece un aviso en la pantalla principal y una notificación; el botón de la cabecera busca a mano. Al pulsar **Actualizar**, la app descarga la APK y Android pide confirmar la instalación. La primera vez, Android pide además permitir que Ultimalarm instale aplicaciones.

### Secretos de firma

Sin ellos se genera solo la APK de depuración, con una firma distinta en cada compilación, y no hay Releases. Añádelos en Settings > Secrets and variables > Actions:

| Secreto | Valor |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | El archivo `.jks` en base64 (`base64 -w0 clave.jks`) |
| `SIGNING_STORE_PASSWORD` | Contraseña del almacén |
| `SIGNING_KEY_ALIAS` | Alias de la clave |
| `SIGNING_KEY_PASSWORD` | Contraseña de la clave |
