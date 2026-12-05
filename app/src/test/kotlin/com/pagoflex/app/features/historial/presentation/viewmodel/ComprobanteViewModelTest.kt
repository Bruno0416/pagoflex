package com.pagoflex.app.features.historial.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.core.ServidorFalso
import com.pagoflex.app.features.historial.data.HistorialRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// comprobante de un pago por su número
class ComprobanteViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var viewModel: ComprobanteViewModel

    @Before
    fun preparar() {
        ServidorFalso.instalar()
        viewModel = ComprobanteViewModel(HistorialRepository(ServidorFalso.api()))
    }

    private fun cargarYEsperar(numero: String) {
        viewModel.cargarComprobante(numero)
        esperarHasta { !viewModel.uiState.value.cargando }
    }

    @Test
    fun cargarComprobante_muestraElComprobante() {
        ServidorFalso.responder(
            "GET comprobantes/CMP-0001",
            cuerpo = """{"numero":"CMP-0001","folio":"CP-2026-0105","empresa":"Altos del Maipo",
                       "total":310000,"canal":"APP","medio":"DEBITO","fechaPago":"2026-10-01T10:00:00"}"""
        )

        cargarYEsperar("CMP-0001")

        assertEquals("CP-2026-0105", viewModel.uiState.value.comprobante?.folio)
        assertEquals(310_000L, viewModel.uiState.value.comprobante?.total)
        assertNull(viewModel.uiState.value.mensajeError)
    }

    @Test
    fun cargarComprobante_queNoExiste_muestraError() {
        cargarYEsperar("CMP-9999")

        assertNull(viewModel.uiState.value.comprobante)
        assertEquals(R.string.comprobante_error_cargar, viewModel.uiState.value.mensajeError)
    }
}
