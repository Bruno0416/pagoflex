package com.pagoflex.app.features.home.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.core.ServidorFalso
import com.pagoflex.app.features.home.data.HomeRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// lista de todos los compromisos del usuario ordenada por vencimiento
class ListaCompromisosViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var viewModel: ListaCompromisosViewModel

    @Before
    fun preparar() {
        ServidorFalso.instalar()
        viewModel = ListaCompromisosViewModel(HomeRepository(ServidorFalso.api()))
    }

    private fun cargarYEsperar() {
        viewModel.cargarCompromisos()
        esperarHasta { !viewModel.uiState.value.cargando }
    }

    @Test
    fun cargarCompromisos_losOrdenaPorVencimiento() {
        ServidorFalso.responder(
            "GET compromisos/me",
            cuerpo = """[{"folio":"CP-2","fechaVencimiento":"2026-11-30","estado":"PENDIENTE"},
                        {"folio":"CP-1","fechaVencimiento":"2026-10-15","estado":"PENDIENTE"}]"""
        )

        cargarYEsperar()

        assertEquals(listOf("CP-1", "CP-2"), viewModel.uiState.value.compromisos.map { it.folio })
        assertNull(viewModel.uiState.value.mensajeError)
    }

    @Test
    fun cargarCompromisos_siFallaElServidor_muestraError() {
        ServidorFalso.responder("GET compromisos/me", 500)

        cargarYEsperar()

        assertEquals(R.string.home_error_cargar, viewModel.uiState.value.mensajeError)
    }
}
