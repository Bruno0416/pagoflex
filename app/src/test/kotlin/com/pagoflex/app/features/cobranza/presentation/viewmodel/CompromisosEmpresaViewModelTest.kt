package com.pagoflex.app.features.cobranza.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.data.remote.CuentaRemota
import com.pagoflex.app.features.cobranza.data.CobranzaRepository
import com.pagoflex.app.features.cobranza.data.remote.CobranzaRemoto
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi.Companion.compromisoDto
import com.pagoflex.app.features.home.presentation.model.EstadoCompromiso
import com.pagoflex.app.features.perfil.FakePerfilApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

// lista de compromisos de la empresa (RF-17): por mes, por estado y primero lo que requiere acción
class CompromisosEmpresaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val hoy = LocalDate.of(2026, 9, 15)

    private lateinit var api: FakeCobranzaApi
    private lateinit var viewModel: CompromisosEmpresaViewModel

    @Before
    fun preparar() {
        api = FakeCobranzaApi()
        // tres de septiembre y uno de octubre
        api.compromisos = listOf(
            compromisoDto("CP-2026-0101", "PAGADO", monto = 100_000, recargo = 0, vence = "2026-09-05"),
            compromisoDto("CP-2026-0102", "PENDIENTE", monto = 100_000, recargo = 0, vence = "2026-09-25"),
            compromisoDto("CP-2026-0103", "EN_REVISION", monto = 100_000, recargo = 0, vence = "2026-09-30"),
            compromisoDto("CP-2026-0104", "PENDIENTE", monto = 100_000, recargo = 0, vence = "2026-10-10"),
        )
        val repositorio = CobranzaRepository(CobranzaRemoto(api), CuentaRemota(FakePerfilApi()))
        viewModel = CompromisosEmpresaViewModel(repositorio, hoy = { hoy })
    }

    private fun folios() = viewModel.uiState.value.compromisos.map { it.folio }

    @Test
    fun alCrear_partePorElMesDeHoy() {
        assertEquals(YearMonth.of(2026, 9), viewModel.uiState.value.mes)
        assertTrue(viewModel.uiState.value.cargando)
    }

    @Test
    fun cargar_muestraSoloElMesActualConEnRevisionPrimero() {
        viewModel.cargar(usuarioId = 1)

        assertFalse(viewModel.uiState.value.cargando)
        assertEquals("Altos del Maipo", viewModel.uiState.value.ejecutivo?.empresa)
        // en revisión, pendiente y al final el pagado
        assertEquals(listOf("CP-2026-0103", "CP-2026-0102", "CP-2026-0101"), folios())
    }

    @Test
    fun filtrar_porPendiente_muestraSoloPendientesDelMes() {
        viewModel.cargar(usuarioId = 1)

        viewModel.filtrar(EstadoCompromiso.PENDIENTE)

        assertEquals(listOf("CP-2026-0102"), folios())
    }

    @Test
    fun filtrar_conNulo_vuelveAMostrarTodos() {
        viewModel.cargar(usuarioId = 1)
        viewModel.filtrar(EstadoCompromiso.PAGADO)

        viewModel.filtrar(null)

        assertEquals(3, folios().size)
    }

    @Test
    fun mesSiguiente_muestraLosDeOctubre() {
        viewModel.cargar(usuarioId = 1)

        viewModel.mesSiguiente()

        assertEquals(YearMonth.of(2026, 10), viewModel.uiState.value.mes)
        assertEquals(listOf("CP-2026-0104"), folios())
    }

    @Test
    fun mesAnterior_sinCompromisos_dejaLaListaVacia() {
        viewModel.cargar(usuarioId = 1)

        viewModel.mesAnterior()

        assertEquals(YearMonth.of(2026, 8), viewModel.uiState.value.mes)
        assertTrue(folios().isEmpty())
    }

    @Test
    fun cargar_ejecutivoSinEmpresa_noMuestraCompromisos() {
        api.sinEmpresa = true

        viewModel.cargar(usuarioId = 1)

        assertNull(viewModel.uiState.value.ejecutivo?.idEmpresa)
        assertTrue(folios().isEmpty())
    }

    @Test
    fun cargar_sinConexion_muestraErrorAlCargar() {
        api.sinConexion = true

        viewModel.cargar(usuarioId = 1)

        assertFalse(viewModel.uiState.value.cargando)
        assertEquals(R.string.cob_error_cargar, viewModel.uiState.value.error)
    }
}
