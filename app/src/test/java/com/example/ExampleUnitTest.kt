package com.example

import com.example.ble.BleHeartRateParser
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("05:30", Formatters.formatDuration(330_000L))
        assertEquals("01:02:05", Formatters.formatDuration(3_725_000L))
    }

    @Test
    fun formatPace_formatsValidAndInvalidValues() {
        assertEquals("5'15\"", Formatters.formatPace(315.0))
        assertEquals("--'--\"", Formatters.formatPace(0.0))
    }

    @Test
    fun parseBleHeartRateMeasurement_decodesUint8AndUint16() {
        assertEquals(148, BleHeartRateParser.parseHeartRateMeasurement(byteArrayOf(0x00, 148.toByte())))
        assertEquals(172, BleHeartRateParser.parseHeartRateMeasurement(byteArrayOf(0x01, 0xAC.toByte(), 0x00)))
        assertNull(BleHeartRateParser.parseHeartRateMeasurement(byteArrayOf(0x00, 0x00)))
        assertNull(BleHeartRateParser.parseHeartRateMeasurement(byteArrayOf(0x00)))
    }
}
