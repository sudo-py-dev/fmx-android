package app.fmx.recipes

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * A number as FFmpeg must read it: a dot, never a comma, rounded the PC's way.
 * Never `"%.3f".format(x)`: that follows the phone's language.
 */
fun fixed(
    value: Double,
    digits: Int,
): String = BigDecimal(value).setScale(digits, RoundingMode.HALF_EVEN).toPlainString()
