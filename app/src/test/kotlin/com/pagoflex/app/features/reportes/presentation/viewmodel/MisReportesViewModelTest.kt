package com.pagoflex.app.features.reportes.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.data.remote.CuentaRemota
import com.pagoflex.app.core.rules.EstadoReporte
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi.Companion.compromisoDto
import com.pagoflex.app.features.perfil.FakePerfilApi
import com.pagoflex.app.features.reportes.data.ReportesRepository
import com.pagoflex.app.features.reportes.data.remote.FakeSoporteApi
import com.pagoflex.app.features.reportes.data.remote.ReportesRemoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

// ayuda del usuario (HU-06 CA-3): sus reportes y los cobros que todavía puede reportar
class MisReportesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val hoy = LocalDate.of(2026, 10, 6)

    private lateinit var soporte: FakeSoporteApi
    private lateinit var cobranza: FakeCobranzaApi
    private lateinit var viewModel: MisReportesViewModel

    @Before
    fun preparar() {
        soporte = FakeSoporteApi()
        cobranza = FakeCobranzaApi()
        val repositorio = ReportesRepository(ReportesRemoto(soporte, cobranza), CuentaRemota(FakePerfilApi()))
        viewModel = MisReportesViewModel(repositorio, hoy = { hoy })
    }

    @Test
    fun cargar_muestraReportesYCobrosVigentes() {
        viewModel.cargar(usuarioId = 1)

        val estado = viewModel.uiState.value
        assertFalse(estado.cargando)
        assertEquals(2, estado.reportes.size)
        assertEquals(EstadoReporte.RESUELTO, estado.reportes[1].estado)
        assertEquals(listOf("CP-2026-0106", "CP-2026-0107"), estado.compromisos.map { it.folio })
    }

    @Test
    fun cargar_noOfreceReportarCobrosPagadosNiAnulados() {
        cobranza.compromisos = listOf(
            compromisoDto("CP-2026-0101", "PAGADO", monto = 1_000, recargo = 0),
            compromisoDto("CP-2026-0102", "ANULADO", monto = 1_000, recargo = 0),
            compromisoDto("CP-2026-0103", "VENCIDO", monto = 1_000, recargo = 0),
        )

        viewModel.cargar(usuarioId = 1)

        assertEquals(listOf("CP-2026-0103"), viewModel.uiState.value.compromisos.map { it.folio })
    }

    @Test
    fun cargar_sinConexion_muestraErrorAlCargar() {
        soporte.sinConexion = true

        viewModel.cargar(usuarioId = 1)

        assertFalse(viewModel.uiState.value.cargando)
        assertEquals(R.string.rep_error_cargar, viewModel.uiState.value.error)
    }
}
