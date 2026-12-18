# Ultimalarm

Aplicación de alarma para Android, escrita en Kotlin con Jetpack Compose (Android 15 o superior).

Además de la alarma única a una hora, permite:

- **Alarma única en un día concreto** (modo por defecto). Si no eliges día, suena hoy si la hora todavía no ha pasado, o mañana si ya ha pasado.
- **Repetición semanal**, marcando cada día de la semana por separado.
- **Repetición en días concretos**, por ejemplo el 10 de marzo, el 27 de agosto y el 3 de septiembre, opcionalmente todos los años.

## Estructura

- `core/`: lógica pura en Kotlin, sin dependencias de Android: el modelo de alarma y el cálculo de la próxima vez que suena. Se prueba con `./gradlew :core:test`.
