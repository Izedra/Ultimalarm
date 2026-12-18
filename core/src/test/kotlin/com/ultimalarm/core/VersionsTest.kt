package com.ultimalarm.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionsTest {
    @Test fun `toma el último número de la etiqueta`() {
        assertEquals(57, versionCodeFromTag("v0.1.57"))
        assertEquals(3, versionCodeFromTag(" v3 "))
    }

    @Test fun `etiqueta sin número final`() {
        assertNull(versionCodeFromTag("v1.0.0-beta"))
        assertNull(versionCodeFromTag(""))
    }

    @Test fun `solo avisa si la publicada es mayor`() {
        assertTrue(isNewer(58, 57))
        assertFalse(isNewer(57, 57))
        assertFalse(isNewer(12, 57))
        assertFalse(isNewer(null, 57))
    }
}
