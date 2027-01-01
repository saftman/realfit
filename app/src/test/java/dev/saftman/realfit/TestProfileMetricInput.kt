package dev.saftman.realfit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestProfileMetricInput {
    @Test
    fun acceptsCommaAndPeriodWithTheSameValue() {
        assertEquals(175.5, ProfileMetricInput("175,5", "", "").heightCm)
        assertEquals(175.5, ProfileMetricInput("175.5", "", "").heightCm)
        assertEquals(72.35, ProfileMetricInput("", "72,35", "").weightKg)
        assertEquals(72.35, ProfileMetricInput("", "72.35", "").weightKg)
        assertEquals(9.25, ProfileMetricInput("", "", "9,25").baselineSpeedKmh)
        assertEquals(9.25, ProfileMetricInput("", "", "9.25").baselineSpeedKmh)
    }

    @Test
    fun rejectsMalformedAndNonFiniteValues() {
        for (text in listOf(".", ",", "1,2.3", "abc", "NaN", "Infinity", "-Infinity", "1e999")) {
            val metrics = ProfileMetricInput(text, text, text)
            assertFalse(text, metrics.validHeight)
            assertFalse(text, metrics.validWeight)
            assertFalse(text, metrics.validSpeed)
        }
    }

    @Test
    fun requiresHeightAndAllowsBlankOptionalMetrics() {
        val metrics = ProfileMetricInput("", "", "")
        assertFalse(metrics.validHeight)
        assertTrue(metrics.validWeight)
        assertTrue(metrics.validSpeed)
        assertNull(metrics.weightKg)
        assertNull(metrics.baselineSpeedKmh)
    }

    @Test
    fun acceptsExactBoundariesAndRejectsValuesJustOutside() {
        assertEquals(30.0, ProfileMetricInput("30", "", "").heightCm)
        assertEquals(280.0, ProfileMetricInput("280", "", "").heightCm)
        assertNull(ProfileMetricInput("29.99", "", "").heightCm)
        assertNull(ProfileMetricInput("280.01", "", "").heightCm)

        assertEquals(1.0, ProfileMetricInput("", "1", "").weightKg)
        assertEquals(999.0, ProfileMetricInput("", "999", "").weightKg)
        assertNull(ProfileMetricInput("", "0.99", "").weightKg)
        assertNull(ProfileMetricInput("", "999.01", "").weightKg)

        assertEquals(0.01, ProfileMetricInput("", "", "0,01").baselineSpeedKmh)
        assertEquals(200.0, ProfileMetricInput("", "", "200").baselineSpeedKmh)
        assertNull(ProfileMetricInput("", "", "0").baselineSpeedKmh)
        assertNull(ProfileMetricInput("", "", "200.01").baselineSpeedKmh)
    }
}
