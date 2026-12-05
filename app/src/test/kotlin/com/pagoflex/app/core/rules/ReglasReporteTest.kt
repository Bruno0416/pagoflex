package com.pagoflex.app.core.rules

import com.pagoflex.app.core.network.auth.model.PerfilUsuario
import com.pagoflex.app.features.home.presentation.model.EstadoCompromiso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

// reglas de reportes (RN-09, RN-23), catálogos y permisos por rol (RNF-13)
class ReglasReporteTest {

    // lunes 5 de octubre de 2026
    private val lunes = LocalDate.of(2026, 10, 5)

    @Test
    fun puedeReportarse_soloPendienteOVencido() {
        assertTrue(ReglasReporte.puedeReportarse(EstadoCompromiso.VENCIDO))
        assertFalse(ReglasReporte.puedeReportarse(EstadoCompromiso.EN_REVISION))
    }

    @Test
    fun diasHabilesEntre_noCuentaSabadoNiDomingo() {
        // del viernes 2 al lunes 5: solo cuenta el lunes
        assertEquals(1, ReglasReporte.diasHabilesEntre(LocalDate.of(2026, 10, 2), lunes))
    }

    @Test
    fun estaAtrasado_masDeDosDiasHabilesAbierto() {
        assertFalse(ReglasReporte.estaAtrasado(EstadoReporte.ABIERTO, lunes, lunes.plusDays(2)))
        assertTrue(ReglasReporte.estaAtrasado(EstadoReporte.ABIERTO, lunes, lunes.plusDays(3)))
        // en gestión ya no cuenta como atrasado
        assertFalse(ReglasReporte.estaAtrasado(EstadoReporte.EN_GESTION, lunes, lunes.plusDays(10)))
    }

    @Test
    fun tomarYResolver_dependenDelEstado() {
        assertTrue(ReglasReporte.puedeTomarse(EstadoReporte.ABIERTO))
        assertFalse(ReglasReporte.puedeTomarse(EstadoReporte.EN_GESTION))
        assertTrue(ReglasReporte.puedeResolverse(EstadoReporte.EN_GESTION))
        assertFalse(ReglasReporte.puedeResolverse(EstadoReporte.RESUELTO))
    }

    @Test
    fun estadoAlResolver_anuladoSeMantieneYLoDemasVuelveSegunLaFecha() {
        assertEquals(
            EstadoCompromiso.ANULADO,
            ReglasReporte.estadoAlResolver(EstadoCompromiso.ANULADO, lunes, lunes)
        )
        assertEquals(
            EstadoCompromiso.VENCIDO,
            ReglasReporte.estadoAlResolver(EstadoCompromiso.EN_REVISION, lunes.minusDays(1), lunes)
        )
    }

    @Test
    fun siguienteNumero_sumaUnoAlMayor() {
        assertEquals("REP-0013", ReglasReporte.siguienteNumero(listOf("REP-0012", "REP-0003")))
        assertEquals("REP-0001", ReglasReporte.siguienteNumero(emptyList()))
    }

    // ---------- catálogos ----------

    @Test
    fun catalogos_desdeNombre_encuentraElValorGuardado() {
        assertEquals(EstadoReporte.EN_GESTION, EstadoReporte.desdeNombre(" En gestión "))
        assertEquals(MotivoReporte.OTRO, MotivoReporte.desdeNombre("Otro"))
        assertEquals(MotivoAnulacion.REPACTACION, MotivoAnulacion.desdeNombre("Repactación"))
        assertEquals(EstadoCompromiso.EN_REVISION, estadoCompromisoDesdeNombre("En revision"))
        assertEquals("Vencido", EstadoCompromiso.VENCIDO.nombre)
    }

    @Test(expected = IllegalStateException::class)
    fun catalogos_nombreDesconocido_lanzaError() {
        estadoCompromisoDesdeNombre("Perdido")
    }

    // ---------- permisos por rol ----------

    @Test
    fun permisos_cadaRolSoloHaceLoSuyo() {
        assertTrue(PermisosPorRol.puede(PerfilUsuario.USUARIO_FINAL, Accion.PAGAR_COMPROMISO))
        assertFalse(PermisosPorRol.puede(PerfilUsuario.AGENTE, Accion.PAGAR_COMPROMISO))
        assertTrue(PermisosPorRol.puede(PerfilUsuario.EJECUTIVO, Accion.ANULAR_COMPROMISO))
        assertFalse(PermisosPorRol.puede(null, Accion.VER_COMPROMISOS_PROPIOS))
    }
}
