package com.pagoflex.app.features.historial.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.core.ServidorFalso
import com.pagoflex.app.features.historial.data.HistorialRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// historial del usuario: pagos y anulaciones se piden en paralelo
class HistorialViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var viewModel: HistorialViewModel

    @Before
    fun preparar() {
        ServidorFalso.instalar()
        viewModel = HistorialViewModel(HistorialRepository(ServidorFalso.api()))
    }

    private fun cargarYEsperar() {
        viewModel.cargarHistorial()
        esperarHasta { !viewModel.uiState.value.cargando }
    }

    @Test
    fun cargarHistorial_muestraPagosYAnulaciones() {
        ServidorFalso.responder(
            "GET pagos/me",
            cuerpo = """[{"numeroComprobante":"CMP-0001","empresa":"Altos del Maipo","concepto":"Cuota",
                        "montoPagado":310000,"fechaHora":"2026-10-01T10:00:00","canal":"APP"}]"""
        )
        ServidorFalso.responder(
            "GET anulaciones/me",
            cuerpo = """[{"empresa":"Colegio San Pedro","concepto":"Matrícula","fecha":"2026-09-20"}]"""
        )

        cargarYEsperar()

        val estado = viewModel.uiState.value
        assertEquals("CMP-0001", estado.comprobantes.single().numeroComprobante)
        assertEquals("Colegio San Pedro", estado.anulaciones.single().empresa)
        assertNull(estado.mensajeError)
    }

    @Test
    fun cargarHistorial_siFallaUnaDeLasDosConsultas_muestraError() {
        ServidorFalso.responder("GET pagos/me", cuerpo = "[]")
        ServidorFalso.responder("GET anulaciones/me", 500)

        cargarYEsperar()

        assertEquals(R.string.historial_error_cargar, viewModel.uiState.value.mensajeError)
        assertTrue(viewModel.uiState.value.comprobantes.isEmpty())
    }
}
