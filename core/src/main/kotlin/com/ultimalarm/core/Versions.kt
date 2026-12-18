package com.ultimalarm.core

/**
 * Número de versión (versionCode) de una etiqueta de GitHub como `v0.1.57`:
 * es el último número. Devuelve null si la etiqueta no termina en número.
 */
fun versionCodeFromTag(tag: String): Int? =
    Regex("""(\d+)$""").find(tag.trim())?.groupValues?.get(1)?.toIntOrNull()

/** Hay actualización si la versión publicada es mayor que la instalada. */
fun isNewer(published: Int?, installed: Int): Boolean = published != null && published > installed
