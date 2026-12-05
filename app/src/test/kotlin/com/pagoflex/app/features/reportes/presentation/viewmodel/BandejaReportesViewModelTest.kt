package com.pagoflex.app.features.reportes.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.data.remote.CuentaRemota
import com.pagoflex.app.core.rules.EstadoReporte
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi
import com.pagoflex.app.features.perfil.FakePerfilApi
import com.pagoflex.app.features.reportes.data.ReportesRepository
import com.pagoflex.app.features.reportes.data.remote.FakeSoporteApi
import com.pagoflex.app.features.reportes.data.remote.FakeSoporteApi.Companion.reporteDto
import com.pagoflex.app.features.reportes.data.remote.ReportesRemoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

// bandeja del agente (RF-14, RNF-14): conteo por estado, filtro y atrasados primero
class BandejaReportesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val hoy = LocalDate.of(2026, 10, 6)

    private lateinit var soporte: FakeSoporteApi
    private lateinit var viewModel: BandejaReportesViewModel

    @Before
    fun preparar() {
        soporte = FakeSoporteApi()
        // dos abiertos (uno atrasado) y uno resuelto
        soporte.reportes = listOf(
            reporteDto("REP-0012", "ABIERTO", fecha = "2026-10-05T00:00:00"),
            reporteDto("REP-0010", "ABIERTO", fecha = "2026-09-28T00:00:00").copy(atrasado = true),
            reporteDto("REP-0009", "RESUELTO", fecha = "2026-09-18T00:00:00"),
        )
        val repositorio = ReportesRepository(ReportesRemoto(soporte, FakeCobranzaApi()), CuentaRemota(FakePerfilApi()))
        viewModel = BandejaReportesViewModel(repositorio, hoy = { hoy })
    }

    private fun numeros() = viewModel.uiState.value.reportes.map { it.numero }

    @Test
    fun cargar_muestraAgenteYConteos() {
        viewModel.cargar(usuarioId = 7)

        val estado = viewModel.uiState.value
        assertFalse(estado.cargando)
        assertEquals("Camila", estado.nombreAgente)
        assertEquals("CR", estado.inicialesAgente)
        assertEquals(2, estado.cantidadPorEstado[EstadoReporte.ABIERTO])
        assertEquals(1, estado.cantidadPorEstado[EstadoReporte.RESUELTO])
        assertEquals(1, estado.atrasados)
    }

    @Test
    fun cargar_porDefectoMuestraAbiertosConElAtrasadoPrimero() {
        viewModel.cargar(usuarioId = 7)

        assertEquals(EstadoReporte.ABIERTO, viewModel.uiState.value.filtro)
        assertEquals(listOf("REP-0010", "REP-0012"), numeros())
    }

    @Test
    fun filtrar_porResueltos_muestraSoloResueltos() {
        viewModel.cargar(usuarioId = 7)

        viewModel.filtrar(EstadoReporte.RESUELTO)

        assertEquals(listOf("REP-0009"), numeros())
    }

    @Test
    fun filtrar_conNulo_muestraTodosDelMasAntiguoAlMasNuevo() {
        viewModel.cargar(usuarioId = 7)

        viewModel.filtrar(null)

        // primero el atrasado y después por fecha de creación
        assertEquals(listOf("REP-0010", "REP-0009", "REP-0012"), numeros())
    }

    @Test
    fun cargar_sinConexion_muestraErrorAlCargar() {
        soporte.sinConexion = true

        viewModel.cargar(usuarioId = 7)

        assertFalse(viewModel.uiState.value.cargando)
        assertEquals(R.string.rep_error_cargar, viewModel.uiState.value.error)
    }
}
