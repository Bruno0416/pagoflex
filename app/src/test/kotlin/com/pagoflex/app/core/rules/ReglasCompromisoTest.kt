package com.pagoflex.app.core.rules

import com.pagoflex.app.R
import com.pagoflex.app.features.home.presentation.model.EstadoCompromiso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

// reglas de compromisos: vencimiento (RN-02), recargo (RN-03) y anulación (RN-21)
class ReglasCompromisoTest {

    private val hoy = LocalDate.of(2026, 10, 6)

    @Test
    fun estadoSegunFecha_venceHoy_sigueAunPendiente() {
        assertEquals(EstadoCompromiso.PENDIENTE, ReglasCompromiso.estadoSegunFecha(hoy, hoy))
    }

    @Test
    fun estadoEfectivo_pendienteYaVencido_semuestraVencido() {
        val estado = ReglasCompromiso.estadoEfectivo(EstadoCompromiso.PENDIENTE, hoy.minusDays(1), hoy)

        assertEquals(EstadoCompromiso.VENCIDO, estado)
    }

    @Test
    fun estadoEfectivo_pagado_noCambiaAunqueHayaVencido() {
        val estado = ReglasCompromiso.estadoEfectivo(EstadoCompromiso.PAGADO, hoy.minusDays(10), hoy)

        assertEquals(EstadoCompromiso.PAGADO, estado)
    }

    @Test
    fun recargoEfectivo_vencidoSinRecargo_sumaElDeLaEmpresaUnaVez() {
        assertEquals(8_500, ReglasCompromiso.recargoEfectivo(EstadoCompromiso.VENCIDO, 0, 8_500))
        assertEquals(5_000, ReglasCompromiso.recargoEfectivo(EstadoCompromiso.VENCIDO, 5_000, 8_500))
        assertEquals(0, ReglasCompromiso.recargoEfectivo(EstadoCompromiso.PENDIENTE, 0, 8_500))
    }

    @Test
    fun diasDeAtraso_nuncaEsNegativo() {
        assertEquals(6L, ReglasCompromiso.diasDeAtraso(LocalDate.of(2026, 9, 30), hoy))
        assertEquals(0L, ReglasCompromiso.diasDeAtraso(hoy.plusDays(3), hoy))
    }

    @Test
    fun puedeAnularse_soloPendienteVencidoOEnRevision() {
        assertTrue(ReglasCompromiso.puedeAnularse(EstadoCompromiso.EN_REVISION))
        assertFalse(ReglasCompromiso.puedeAnularse(EstadoCompromiso.PAGADO))
        assertFalse(ReglasCompromiso.puedeAnularse(EstadoCompromiso.ANULADO))
    }

    @Test
    fun validarAnulacion_revisaCadaReglaEnOrden() {
        val pendiente = EstadoCompromiso.PENDIENTE

        // 1. otra empresa
        assertEquals(
            R.string.cob_error_otra_empresa,
            ReglasCompromiso.validarAnulacion(pendiente, 1, 2, MotivoAnulacion.REPACTACION, "")
        )
        // 2. pagado
        assertEquals(
            R.string.cob_error_anular_pagado,
            ReglasCompromiso.validarAnulacion(EstadoCompromiso.PAGADO, 1, 1, MotivoAnulacion.REPACTACION, "")
        )
        // 3. ya anulado
        assertEquals(
            R.string.cob_error_ya_anulado,
            ReglasCompromiso.validarAnulacion(EstadoCompromiso.ANULADO, 1, 1, MotivoAnulacion.REPACTACION, "")
        )
        // 4. sin motivo
        assertEquals(R.string.cob_error_motivo_obligatorio, ReglasCompromiso.validarAnulacion(pendiente, 1, 1, null, ""))
        // 5. otro sin comentario
        assertEquals(
            R.string.val_comentario_otro,
            ReglasCompromiso.validarAnulacion(pendiente, 1, 1, MotivoAnulacion.OTRO, " ")
        )
        // todo bien
        assertNull(ReglasCompromiso.validarAnulacion(pendiente, 1, 1, MotivoAnulacion.OTRO, "Se pagó en caja"))
    }

    @Test
    fun siguienteFolio_sumaUnoAlMayorDelAnio() {
        val folios = listOf("CP-2026-0112", "CP-2026-0009", "CP-2025-0500")

        assertEquals("CP-2026-0113", ReglasCompromiso.siguienteFolio(folios, 2026))
        assertEquals("CP-2027-0001", ReglasCompromiso.siguienteFolio(folios, 2027))
    }
}
