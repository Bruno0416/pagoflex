package com.pagoflex.app.features.reconocimientos.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.features.reconocimientos.data.ReconocimientosRepository
import com.pagoflex.app.features.reconocimientos.data.remote.ReconocimientosApi
import com.pagoflex.app.features.reconocimientos.data.remote.dto.response.ReconocimientoResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

// logros del usuario; ReconocimientosRepository sí recibe la api, así que basta un objeto falso
class ReconocimientosViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun crearViewModel(api: ReconocimientosApi) = ReconocimientosViewModel(ReconocimientosRepository(api))

    // la consulta va en Dispatchers.IO: se espera a que termine
    private fun cargarYEsperar(viewModel: ReconocimientosViewModel) {
        viewModel.cargarReconocimientos()
        esperarHasta { !viewModel.uiState.value.cargando }
    }

    @Test
    fun cargarReconocimientos_muestraLosLogros() {
        val viewModel = crearViewModel(object : ReconocimientosApi {
            override suspend fun obtener() = listOf(
                ReconocimientoResponse(
                    codigo = "PRIMER_PAGO_A_TIEMPO",
                    nombre = "Primer pago a tiempo",
                    descripcion = "Tu primer compromiso pagado a tiempo",
                    motivo = "Pago CP-2026-0105",
                    fechaObtencion = "2026-10-06T10:30:00-03:00"
                )
            )
        })

        cargarYEsperar(viewModel)

        assertEquals("Primer pago a tiempo", viewModel.uiState.value.reconocimientos.single().nombre)
        assertNull(viewModel.uiState.value.mensajeError)
    }

    @Test
    fun cargarReconocimientos_sinConexion_muestraError() {
        val viewModel = crearViewModel(object : ReconocimientosApi {
            override suspend fun obtener(): List<ReconocimientoResponse> = throw IOException("sin conexión")
        })

        cargarYEsperar(viewModel)

        assertTrue(viewModel.uiState.value.reconocimientos.isEmpty())
        assertEquals(R.string.reconocimientos_error_cargar, viewModel.uiState.value.mensajeError)
    }
}
