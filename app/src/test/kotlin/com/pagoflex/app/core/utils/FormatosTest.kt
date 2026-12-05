package com.pagoflex.app.core.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

// formatos chilenos para mostrar en pantalla (RNF-02)
class FormatosTest {

    @Test
    fun aPesos_usaPuntoDeMiles() {
        assertEquals("$ 520.000", 520_000L.aPesos())
    }

    @Test
    fun aPorcentaje_usaComaYUnDecimal() {
        assertEquals("88,1%", 88.135.aPorcentaje())
    }

    @Test
    fun fechas_enFormatoDiaMesAnio() {
        assertEquals("30-09-2026", LocalDate.of(2026, 9, 30).aTexto())
        assertEquals("06-10-2026 10:30", LocalDateTime.of(2026, 10, 6, 10, 30).aTexto())
        assertEquals("Septiembre 2026", YearMonth.of(2026, 9).aTexto())
    }
}
