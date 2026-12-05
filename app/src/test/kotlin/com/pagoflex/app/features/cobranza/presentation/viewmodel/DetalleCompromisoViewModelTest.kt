package com.pagoflex.app.features.cobranza.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.data.remote.CuentaRemota
import com.pagoflex.app.core.rules.MotivoAnulacion
import com.pagoflex.app.features.cobranza.data.CobranzaRepository
import com.pagoflex.app.features.cobranza.data.remote.CobranzaRemoto
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi
import com.pagoflex.app.features.home.presentation.model.EstadoCompromiso
import com.pagoflex.app.features.perfil.FakePerfilApi
import com.pagoflex.app.features.reportes.data.remote.FakeSoporteApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

// detalle de un compromiso y su anulación (RN-21): motivo obligatorio y comentario si es "otro"
class DetalleCompromisoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val ahora = LocalDateTime.of(2026, 10, 6, 10, 0)

    private lateinit var api: FakeCobranzaApi
    private lateinit var viewModel: DetalleCompromisoViewModel

    @Before
    fun preparar() {
        api = FakeCobranzaApi()
        val remoto = CobranzaRemoto(api, FakeSoporteApi())
        val repositorio = CobranzaRepository(remoto, CuentaRemota(FakePerfilApi()))
        viewModel = DetalleCompromisoViewModel(repositorio, ahora = { ahora })
    }

    // función de apoyo: compromiso pendiente cargado y hoja de anulación abierta
    private fun abrirAnulacionDelPendiente() {
        viewModel.cargar(usuarioId = 1, folio = "CP-2026-0107")
        viewModel.abrirAnulacion()
    }

    @Test
    fun cargar_compromisoEnRevision_muestraElReporteDelUsuario() {
        viewModel.cargar(usuarioId = 1, folio = "CP-2026-0106")

        val estado = viewModel.uiState.value
        assertFalse(estado.cargando)
        assertEquals("CP-2026-0106", estado.compromiso?.folio)
        assertEquals("REP-0012", estado.reporte?.numero)
    }

    @Test
    fun cargar_compromisoSinReporte_noMuestraReporte() {
        viewModel.cargar(usuarioId = 1, folio = "CP-2026-0107")

        assertEquals(EstadoCompromiso.PENDIENTE, viewModel.uiState.value.compromiso?.estado)
        assertNull(viewModel.uiState.value.reporte)
    }

    @Test
    fun cargar_folioInexistente_quedaSinCompromiso() {
        viewModel.cargar(usuarioId = 1, folio = "CP-2026-9999")

        assertNull(viewModel.uiState.value.compromiso)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun cargar_sinConexion_muestraErrorAlCargar() {
        api.sinConexion = true

        viewModel.cargar(usuarioId = 1, folio = "CP-2026-0107")

        assertEquals(R.string.cob_error_cargar, viewModel.uiState.value.error)
    }

    @Test
    fun abrirYCerrarAnulacion_muestraYOcultaLaHoja() {
        viewModel.abrirAnulacion()
        assertTrue(viewModel.uiState.value.hojaAnulacionVisible)
        assertNull(viewModel.uiState.value.motivo)

        viewModel.cerrarAnulacion()
        assertFalse(viewModel.uiState.value.hojaAnulacionVisible)
    }

    @Test
    fun confirmarAnulacion_sinMotivo_muestraMotivoObligatorio() {
        abrirAnulacionDelPendiente()

        viewModel.confirmarAnulacion(usuarioId = 1)

        assertEquals(R.string.cob_error_motivo_obligatorio, viewModel.uiState.value.errorAnulacion)
        assertNull(api.ultimaAnulacion)
    }

    @Test
    fun confirmarAnulacion_motivoOtroSinComentario_pideComentario() {
        abrirAnulacionDelPendiente()
        viewModel.setMotivo(MotivoAnulacion.OTRO)

        viewModel.confirmarAnulacion(usuarioId = 1)

        assertEquals(R.string.val_comentario_otro, viewModel.uiState.value.errorAnulacion)
        assertNull(api.ultimaAnulacion)
    }

    @Test
    fun confirmarAnulacion_conMotivo_anulaCierraLaHojaYRecarga() {
        // 1. preparar
        abrirAnulacionDelPendiente()
        viewModel.setMotivo(MotivoAnulacion.REPACTACION)
        viewModel.setComentario("  se repactó en 12 cuotas ")

        // 2. ejecutar
        viewModel.confirmarAnulacion(usuarioId = 1)

        // 3. verificar
        val estado = viewModel.uiState.value
        assertFalse(estado.hojaAnulacionVisible)
        assertFalse(estado.anulando)
        assertEquals(R.string.cob_anulado_ok, estado.mensaje)
        assertEquals(EstadoCompromiso.ANULADO, estado.compromiso?.estado)
        assertEquals("REPACTACION", api.ultimaAnulacion?.motivo)
        assertEquals("se repactó en 12 cuotas", api.ultimaAnulacion?.comentario)
    }

    @Test
    fun confirmarAnulacion_compromisoPagado_muestraQueNoSePuedeAnular() {
        api.codigoAlAnular = 409
        api.detalleError = "El compromiso ya está pagado"
        abrirAnulacionDelPendiente()
        viewModel.setMotivo(MotivoAnulacion.ERROR_REGISTRO)

        viewModel.confirmarAnulacion(usuarioId = 1)

        assertEquals(R.string.cob_error_anular_pagado, viewModel.uiState.value.errorAnulacion)
        assertTrue(viewModel.uiState.value.hojaAnulacionVisible)
    }

    @Test
    fun confirmarAnulacion_sinCompromisoCargado_noHaceNada() {
        viewModel.setMotivo(MotivoAnulacion.REPACTACION)

        viewModel.confirmarAnulacion(usuarioId = 1)

        assertNull(api.ultimaAnulacion)
        assertNull(viewModel.uiState.value.errorAnulacion)
    }

    @Test
    fun setComentario_despuesDeUnError_borraElError() {
        abrirAnulacionDelPendiente()
        viewModel.confirmarAnulacion(usuarioId = 1)

        viewModel.setComentario("x")

        assertNull(viewModel.uiState.value.errorAnulacion)
    }

    @Test
    fun mensajeMostrado_borraElMensaje() {
        abrirAnulacionDelPendiente()
        viewModel.setMotivo(MotivoAnulacion.PAGADO_DIRECTO)
        viewModel.confirmarAnulacion(usuarioId = 1)

        viewModel.mensajeMostrado()

        assertNull(viewModel.uiState.value.mensaje)
    }
}
