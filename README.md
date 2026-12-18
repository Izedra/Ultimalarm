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

## Google Play

Todo lo necesario para publicar está en [`docs/google-play/`](docs/google-play/): los pasos en [`publicar.md`](docs/google-play/publicar.md), los textos de la ficha, la política de privacidad, las declaraciones de permisos y los gráficos de la tienda.

## Estado

1. ✅ Proyecto base, modelo de alarmas y cálculo de la próxima alarma.
2. ✅ Programar y hacer sonar las alarmas.
3. ✅ Interfaz de cristal: lista y editor con los tres modos.
4. ✅ Versión 1.0.0 lista para Google Play (falta la prueba cerrada en Play Console).
