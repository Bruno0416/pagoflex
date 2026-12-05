package com.pagoflex.app.features.reportes.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.data.remote.CuentaRemota
import com.pagoflex.app.core.rules.MotivoReporte
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi
import com.pagoflex.app.features.perfil.FakePerfilApi
import com.pagoflex.app.features.reportes.data.ReportesRepository
import com.pagoflex.app.features.reportes.data.remote.FakeSoporteApi
import com.pagoflex.app.features.reportes.data.remote.ReportesRemoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

// reportar un problema con un cobro (HU-06, RN-09): motivo obligatorio y comentario si es "otro"
class ReportarProblemaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val ahora = LocalDateTime.of(2026, 10, 6, 10, 0)

    private lateinit var soporte: FakeSoporteApi
    private lateinit var viewModel: ReportarProblemaViewModel

    @Before
    fun preparar() {
        soporte = FakeSoporteApi()
        val remoto = ReportesRemoto(soporte, FakeCobranzaApi())
        val repositorio = ReportesRepository(remoto, CuentaRemota(FakePerfilApi()))
        viewModel = ReportarProblemaViewModel(repositorio, ahora = { ahora })
    }

    // función de apoyo: cobro pendiente sin reportes y motivo elegido
    private fun llenarFormularioValido() {
        viewModel.cargar(usuarioId = 1, folio = "CP-2026-0107")
        viewModel.setMotivo(MotivoReporte.MONTO_INCORRECTO)
        viewModel.setComentario("Me cobran de más")
    }

    @Test
    fun cargar_cobroSinReporte_muestraElFormulario() {
        viewModel.cargar(usuarioId = 1, folio = "CP-2026-0107")

        val estado = viewModel.uiState.value
        assertFalse(estado.cargando)
        assertEquals("CP-2026-0107", estado.compromiso?.folio)
        assertNull(estado.reporteActivo)
    }

    @Test
    fun cargar_cobroConReporteAbierto_muestraEseReporte() {
        viewModel.cargar(usuarioId = 1, folio = "CP-2026-0106")

        assertEquals("REP-0012", viewModel.uiState.value.reporteActivo?.numero)
    }

    @Test
    fun cargar_cobroDeOtraPersona_quedaSinCompromiso() {
        viewModel.cargar(usuarioId = 1, folio = "CP-2026-9999")

        assertNull(viewModel.uiState.value.compromiso)
    }

    @Test
    fun cargar_sinConexion_muestraErrorAlCargar() {
        soporte.sinConexion = true

        viewModel.cargar(usuarioId = 1, folio = "CP-2026-0107")

        assertEquals(R.string.rep_error_cargar, viewModel.uiState.value.error)
    }

    @Test
    fun enviar_sinMotivo_pideElegirMotivo() {
        viewModel.cargar(usuarioId = 1, folio = "CP-2026-0107")

        viewModel.enviar(usuarioId = 1)

        assertEquals(R.string.rep_error_elige_motivo, viewModel.uiState.value.error)
        assertNull(soporte.ultimoReporte)
    }

    @Test
    fun enviar_motivoOtroSinComentario_pideComentario() {
        llenarFormularioValido()
        viewModel.setMotivo(MotivoReporte.OTRO)
        viewModel.setComentario("   ")   // rompemos SOLO el comentario

        viewModel.enviar(usuarioId = 1)

        assertEquals(R.string.val_comentario_otro, viewModel.uiState.value.error)
        assertNull(soporte.ultimoReporte)
    }

    @Test
    fun enviar_conDatosValidos_creaElReporte() {
        llenarFormularioValido()

        viewModel.enviar(usuarioId = 1)

        val estado = viewModel.uiState.value
        assertTrue(estado.recienEnviado)
        assertFalse(estado.enviando)
        assertNull(estado.error)
        assertEquals("CP-2026-0107", soporte.ultimoReporte?.folio)
        assertEquals("MONTO_INCORRECTO", soporte.ultimoReporte?.motivo)
    }

    @Test
    fun enviar_conComprobanteQueNoSeSube_creaElReporteYAvisa() {
        llenarFormularioValido()
        viewModel.setComprobante(byteArrayOf(1, 2, 3))
        assertNotNull(viewModel.uiState.value.comprobante)

        viewModel.enviar(usuarioId = 1)

        // la api falsa rechaza la foto (501): el reporte queda creado igual
        assertTrue(viewModel.uiState.value.recienEnviado)
        assertTrue(viewModel.uiState.value.comprobanteFallo)
        assertNull(viewModel.uiState.value.comprobante)
    }

    @Test
    fun enviar_conErrorDelServidor_muestraErrorGenerico() {
        llenarFormularioValido()
        soporte.codigoError = 500

        viewModel.enviar(usuarioId = 1)

        assertEquals(R.string.rep_error_generico, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.recienEnviado)
    }

    @Test
    fun enviar_sinConexion_muestraErrorDeConexion() {
        llenarFormularioValido()
        soporte.sinConexion = true

        viewModel.enviar(usuarioId = 1)

        assertEquals(R.string.api_error_conexion, viewModel.uiState.value.error)
    }

    @Test
    fun enviar_sinCompromisoCargado_noHaceNada() {
        viewModel.setMotivo(MotivoReporte.YA_PAGUE)

        viewModel.enviar(usuarioId = 1)

        assertNull(soporte.ultimoReporte)
    }

    @Test
    fun setMotivo_despuesDeUnError_borraElError() {
        viewModel.cargar(usuarioId = 1, folio = "CP-2026-0107")
        viewModel.enviar(usuarioId = 1)

        viewModel.setMotivo(MotivoReporte.NO_RECONOZCO)

        assertNull(viewModel.uiState.value.error)
        assertEquals(MotivoReporte.NO_RECONOZCO, viewModel.uiState.value.motivo)
    }
}
