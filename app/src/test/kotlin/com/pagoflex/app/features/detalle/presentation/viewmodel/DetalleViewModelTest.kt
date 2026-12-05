package com.pagoflex.app.features.detalle.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.core.ServidorFalso
import com.pagoflex.app.features.detalle.data.DetalleRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// detalle de un compromiso del usuario: folio obligatorio, 404 = no encontrado, y si se puede pagar
class DetalleViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var viewModel: DetalleViewModel

    @Before
    fun preparar() {
        ServidorFalso.instalar()
        viewModel = DetalleViewModel(DetalleRepository(ServidorFalso.api()))
    }

    private fun cargarYEsperar(folio: String) {
        viewModel.cargarDetalle(folio)
        esperarHasta { !viewModel.uiState.value.cargando }
    }

    @Test
    fun cargarDetalle_conFolioVacio_muestraNoEncontradoSinLlamarAlServidor() {
        viewModel.cargarDetalle("  ")

        assertEquals(R.string.detalle_no_encontrado, viewModel.uiState.value.mensajeError)
        assertFalse(viewModel.uiState.value.cargando)
        assertTrue(ServidorFalso.peticiones.isEmpty())
    }

    @Test
    fun cargarDetalle_compromisoPagable_permiteIniciarElPago() {
        ServidorFalso.responder(
            "GET compromisos/me/CP-2026-0107",
            cuerpo = """{"folio":"CP-2026-0107","empresa":"Altos del Maipo","total":310000,
                       "fechaVencimiento":"2026-11-30","estado":"PENDIENTE","pagable":true}"""
        )

        cargarYEsperar("CP-2026-0107")

        val estado = viewModel.uiState.value
        assertEquals("CP-2026-0107", estado.detalle?.folio)
        assertTrue(estado.puedeIniciarPago)
        assertNull(estado.mensajeError)
    }

    @Test
    fun cargarDetalle_compromisoPagado_noPermitePagar() {
        ServidorFalso.responder(
            "GET compromisos/me/CP-2026-0101",
            cuerpo = """{"folio":"CP-2026-0101","estado":"PAGADO","pagable":false}"""
        )

        cargarYEsperar("CP-2026-0101")

        assertFalse(viewModel.uiState.value.puedeIniciarPago)
    }

    @Test
    fun cargarDetalle_folioQueNoExiste_muestraNoEncontrado() {
        // el servidor falso responde 404 a lo que no tiene configurado
        cargarYEsperar("CP-2026-9999")

        assertEquals(R.string.detalle_no_encontrado, viewModel.uiState.value.mensajeError)
        assertNull(viewModel.uiState.value.detalle)
    }

    @Test
    fun cargarDetalle_conErrorDelServidor_muestraErrorAlCargar() {
        ServidorFalso.responder("GET compromisos/me/CP-2026-0107", 500)

        cargarYEsperar("CP-2026-0107")

        assertEquals(R.string.detalle_error_cargar, viewModel.uiState.value.mensajeError)
    }

    @Test
    fun cargarDetalle_sinConexion_muestraErrorAlCargar() {
        ServidorFalso.sinConexion = true

        cargarYEsperar("CP-2026-0107")

        assertEquals(R.string.detalle_error_cargar, viewModel.uiState.value.mensajeError)
    }
}
