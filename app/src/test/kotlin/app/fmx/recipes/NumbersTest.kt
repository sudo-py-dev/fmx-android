package app.fmx.recipes

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class NumbersTest {
    private val before = Locale.getDefault()

    @After
    fun back() {
        Locale.setDefault(before)
    }

    @Test
    fun numbersLookTheSameInEveryLanguage() {
        Locale.setDefault(Locale("ar"))
        assertEquals("1.500", fixed(1.5, 3))
        Locale.setDefault(Locale.GERMANY)
        assertEquals("1.500", fixed(1.5, 3))
        assertEquals("0.12", fixed(0.125, 2))
        assertEquals("2.000000", fixed(2.0, 6))
    }
}
