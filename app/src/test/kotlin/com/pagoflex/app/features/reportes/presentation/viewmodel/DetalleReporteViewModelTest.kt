package com.pagoflex.app.features.reportes.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.data.remote.CuentaRemota
import com.pagoflex.app.core.rules.EstadoReporte
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi
import com.pagoflex.app.features.perfil.FakePerfilApi
import com.pagoflex.app.features.reportes.data.ReportesRepository
import com.pagoflex.app.features.reportes.data.remote.FakeSoporteApi
import com.pagoflex.app.features.reportes.data.remote.ReportesRemoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

// el agente toma y resuelve un reporte (HU-10, RN-23): sin respuesta no se puede resolver
class DetalleReporteViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val ahora = LocalDateTime.of(2026, 10, 6, 10, 0)
    private val agenteId = 7

    private lateinit var soporte: FakeSoporteApi
    private lateinit var viewModel: DetalleReporteViewModel

    @Before
    fun preparar() {
        soporte = FakeSoporteApi()
        val remoto = ReportesRemoto(soporte, FakeCobranzaApi())
        val repositorio = ReportesRepository(remoto, CuentaRemota(FakePerfilApi()))
        viewModel = DetalleReporteViewModel(repositorio, ahora = { ahora })
    }

    private fun cargarReporteAbierto() = viewModel.cargar(agenteId, "REP-0012")

    @Test
    fun cargar_muestraElReporte() {
        cargarReporteAbierto()

        val estado = viewModel.uiState.value
        assertFalse(estado.cargando)
        assertEquals("REP-0012", estado.reporte?.numero)
        assertEquals(EstadoReporte.ABIERTO, estado.reporte?.estado)
    }

    @Test
    fun cargar_reporteInexistente_quedaSinReporte() {
        viewModel.cargar(agenteId, "REP-9999")

        assertNull(viewModel.uiState.value.reporte)
        assertFalse(viewModel.uiState.value.cargando)
    }

    @Test
    fun cargar_sinConexion_muestraErrorAlCargar() {
        soporte.sinConexion = true

        cargarReporteAbierto()

        assertEquals(R.string.rep_error_cargar, viewModel.uiState.value.error)
    }

    @Test
    fun tomar_asignaYEmpiezaLaAtencion() {
        cargarReporteAbierto()

        viewModel.tomar(agenteId)

        assertEquals(listOf("asignar", "atender"), soporte.pasos)
        assertEquals(R.string.rep_tomado_ok, viewModel.uiState.value.mensaje)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun tomar_reporteYaTomadoPorOtro_muestraError() {
        cargarReporteAbierto()
        soporte.codigoError = 409   // otro agente lo tomó primero

        viewModel.tomar(agenteId)

        assertEquals(R.string.rep_error_ya_tomado, viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.mensaje)
    }

    @Test
    fun tomar_sinReporteCargado_noHaceNada() {
        viewModel.tomar(agenteId)

        assertTrue(soporte.pasos.isEmpty())
    }

    @Test
    fun resolver_sinRespuesta_muestraErrorYNoResuelve() {
        cargarReporteAbierto()
        viewModel.setRespuesta("   ")

        viewModel.resolver()

        assertEquals(R.string.rep_error_sin_respuesta, viewModel.uiState.value.error)
        assertFalse("resolver" in soporte.pasos)
    }

    @Test
    fun resolver_conRespuesta_resuelveYLimpiaLaRespuesta() {
        // 1. preparar
        cargarReporteAbierto()
        viewModel.setRespuesta("El monto incluye el recargo por atraso.")

        // 2. ejecutar
        viewModel.resolver()

        // 3. verificar
        assertTrue("resolver" in soporte.pasos)
        assertEquals(R.string.rep_resuelto_ok, viewModel.uiState.value.mensaje)
        assertEquals("", viewModel.uiState.value.respuesta)
    }

    @Test
    fun setRespuesta_despuesDeUnError_borraElError() {
        cargarReporteAbierto()
        viewModel.resolver()

        viewModel.setRespuesta("Listo")

        assertNull(viewModel.uiState.value.error)
        assertEquals("Listo", viewModel.uiState.value.respuesta)
    }

    @Test
    fun mensajeMostrado_borraElMensaje() {
        cargarReporteAbierto()
        viewModel.tomar(agenteId)

        viewModel.mensajeMostrado()

        assertNull(viewModel.uiState.value.mensaje)
    }
}
