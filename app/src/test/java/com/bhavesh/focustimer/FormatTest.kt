package com.bhavesh.focustimer

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun formatsMinutesAndSeconds() = assertEquals("01:05", formatTime(65))
}
