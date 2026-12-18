package com.ultimalarm.core

import java.time.LocalTime

/**
 * Una alarma de Ultimalarm.
 *
 * @property id identificador en la base de datos; 0 para una alarma aún no guardada.
 * @property time hora a la que suena (los segundos se ignoran).
 * @property schedule qué días suena.
 * @property label etiqueta opcional que se muestra al sonar.
 * @property enabled si está activada.
 * @property ringtone URI del sonido de la alarma, o null para el tono de alarma del sistema.
 */
data class Alarm(
    val id: Long = 0,
    val time: LocalTime,
    val schedule: AlarmSchedule,
    val label: String = "",
    val enabled: Boolean = true,
    val ringtone: String? = null,
)
