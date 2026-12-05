package com.pagoflex.app.features.cumplimiento.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.core.ServidorFalso
import com.pagoflex.app.features.cumplimiento.data.CumplimientoRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// indicador de cumplimiento: lo calcula el servidor, la app no inventa un porcentaje
class CumplimientoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var viewModel: CumplimientoViewModel

    @Before
    fun preparar() {
        ServidorFalso.instalar()
        viewModel = CumplimientoViewModel(CumplimientoRepository(ServidorFalso.api()))
    }

    private fun cargarYEsperar() {
        viewModel.cargarCumplimiento()
        esperarHasta { !viewModel.uiState.value.cargando }
    }

    @Test
    fun cargarCumplimiento_muestraCategoriaYPorcentaje() {
        ServidorFalso.responder(
            "GET cumplimiento/me",
            cuerpo = """{"desde":"2026-04-01","hasta":"2026-09-30","elegibles":8,"pagadosATiempo":7,
                       "porcentaje":87.5,"categoria":"BUENO"}"""
        )

        cargarYEsperar()

        val resultado = viewModel.uiState.value.resultado
        assertEquals("BUENO", resultado?.categoria)
        assertEquals(87.5, resultado!!.porcentaje!!, 0.01)
        assertNull(viewModel.uiState.value.mensajeError)
    }

    @Test
    fun cargarCumplimiento_sinConexion_muestraErrorSinPorcentaje() {
        ServidorFalso.sinConexion = true

        cargarYEsperar()

        assertNull(viewModel.uiState.value.resultado)
        assertEquals(R.string.cumplimiento_error_cargar, viewModel.uiState.value.mensajeError)
    }
}
