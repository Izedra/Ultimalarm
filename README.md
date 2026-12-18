# Ultimalarm

Aplicación de alarma para Android, escrita en Kotlin con Jetpack Compose (Android 14 o superior).

Además de la alarma única a una hora, permite:

- **Alarma única en un día concreto** (modo por defecto). Si no eliges día, suena hoy si la hora todavía no ha pasado, o mañana si ya ha pasado.
- **Repetición semanal**, marcando cada día de la semana por separado.
- **Repetición en días concretos**, por ejemplo el 10 de marzo, el 27 de agosto y el 3 de septiembre, opcionalmente todos los años.

## Estructura

- `core/`: lógica pura en Kotlin, sin dependencias de Android: el modelo de alarma y el cálculo de la próxima vez que suena. Se prueba con `./gradlew :core:test`.
- `app/`: la app Android con Jetpack Compose. Guarda las alarmas con Room (`app/schemas/` tiene el esquema de la base de datos).

## Compilar

Abre la carpeta en Android Studio, o desde la terminal:

```
./gradlew test             # pruebas
./gradlew :app:assembleDebug   # APK de depuración en app/build/outputs/apk/debug/
```

## Estado

1. ✅ Proyecto base, modelo de alarmas y cálculo de la próxima alarma.
2. ✅ Programar y hacer sonar las alarmas (AlarmManager, pantalla de alarma, reinicio del móvil).
3. ⏳ Pantallas definitivas: lista y editor con los tres modos.
4. ⏳ Pruebas en el móvil y preparación para Google Play.
