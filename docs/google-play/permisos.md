# Permisos y declaraciones en Play Console

Ultimalarm declara estos permisos. Algunos piden rellenar una declaración en Play Console > **Supervisar y mejorar > Contenido de la aplicación** (o **Política > Contenido de la aplicación**).

| Permiso | Para qué | ¿Declaración en Play Console? |
|---|---|---|
| `USE_EXACT_ALARM` | Hacer sonar cada alarma a la hora exacta. Se concede sola y Google Play solo la permite a apps cuya función principal es la alarma o el calendario. | **Sí**: declaración de permisos de alarmas exactas. |
| `USE_FULL_SCREEN_INTENT` | Mostrar la pantalla de alarma encima de la pantalla de bloqueo. | **Sí**: declaración de intents a pantalla completa. |
| `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_SYSTEM_EXEMPTED` | Que la alarma siga sonando hasta que la apagues o la pospongas. | **Sí**: declaración de servicios en primer plano, con vídeo. |
| `POST_NOTIFICATIONS` | Notificación de la alarma que está sonando. Se pide al abrir la app. | No |
| `RECEIVE_BOOT_COMPLETED` | Volver a programar las alarmas al reiniciar el móvil. | No |
| `VIBRATE`, `WAKE_LOCK` | Vibrar y mantener el sonido con la pantalla apagada. | No |

La app **no** pide acceso a Internet, ubicación, contactos, almacenamiento, cámara ni micrófono.

## Textos para las declaraciones

### Alarmas exactas (`USE_EXACT_ALARM`)

- **Función principal:** Despertador / alarma.
- **Texto:**
  > Ultimalarm es una aplicación de despertador. Su función principal es que las alarmas que programa el usuario suenen exactamente a la hora y el día elegidos (una vez, cada semana o en fechas concretas). Sin alarmas exactas el sistema podría retrasarlas varios minutos y la app no cumpliría su función.

### Pantalla completa (`USE_FULL_SCREEN_INTENT`)

- **Tipo:** Aplicación con funciones de alarma.
- **Texto:**
  > Cuando suena una alarma, Ultimalarm muestra una pantalla de alarma a pantalla completa, también con el móvil bloqueado, para que el usuario pueda posponerla o apagarla. Solo se usa mientras suena una alarma que el propio usuario ha programado.

### Servicio en primer plano (`systemExempted`)

- **Caso de uso:** Alarmas (la app tiene permiso de alarmas exactas y usa el servicio para que la alarma siga sonando).
- **Descripción de la función:**
  > Cuando llega la hora de una alarma, un servicio en primer plano reproduce el tono de alarma en bucle, hace vibrar el móvil y muestra la notificación con Posponer y Apagar. El servicio se detiene en cuanto el usuario apaga o pospone la alarma, o a los 10 minutos si nadie la atiende.
- **Impacto si el sistema la retrasa o la interrumpe:**
  > La alarma dejaría de sonar o no sonaría a su hora, y el usuario no se despertaría o perdería el aviso que programó.
- **Vídeo:** enlace a un vídeo corto (puede ser no listado en YouTube o un archivo en Google Drive con acceso por enlace) que muestre:
  1. Abrir Ultimalarm y crear una alarma para dentro de 1 o 2 minutos.
  2. Bloquear el móvil.
  3. La alarma suena y aparece la pantalla de alarma.
  4. Pulsar Posponer o Apagar y ver que el sonido se detiene.
