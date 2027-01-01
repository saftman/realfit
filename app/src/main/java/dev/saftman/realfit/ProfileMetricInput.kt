package dev.saftman.realfit

internal class ProfileMetricInput(height: String, weight: String, speed: String) {
    val heightCm = parseProfileDecimal(height, 30.0..280.0)
    val weightKg = parseProfileDecimal(weight, 1.0..999.0)
    val baselineSpeedKmh = parseProfileDecimal(speed, 0.01..200.0)

    val validHeight = heightCm != null
    val validWeight = weight.isEmpty() || weightKg != null
    val validSpeed = speed.isEmpty() || baselineSpeedKmh != null
}

private fun parseProfileDecimal(text: String, range: ClosedFloatingPointRange<Double>): Double? =
    text.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it in range }
