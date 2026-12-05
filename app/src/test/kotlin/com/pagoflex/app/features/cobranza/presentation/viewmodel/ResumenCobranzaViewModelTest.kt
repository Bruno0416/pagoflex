package com.pagoflex.app.features.cobranza.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.data.remote.CuentaRemota
import com.pagoflex.app.core.data.remote.externa.IndicadorDto
import com.pagoflex.app.core.data.remote.externa.IndicadoresApi
import com.pagoflex.app.core.data.remote.externa.IndicadoresDto
import com.pagoflex.app.core.data.remote.externa.IndicadoresRemoto
import com.pagoflex.app.features.cobranza.data.CobranzaRepository
import com.pagoflex.app.features.cobranza.data.remote.CobranzaRemoto
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi.Companion.compromisoDto
import com.pagoflex.app.features.perfil.FakePerfilApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth

// resumen de la cobranza del mes (HU-12, RN-24) y los indicadores del día de la api externa
class ResumenCobranzaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val hoy = LocalDate.of(2026, 9, 15)

    private lateinit var api: FakeCobranzaApi
    private lateinit var repositorio: CobranzaRepository

    // api externa falsa: uf y dólar del día, o sin conexión
    private class FakeIndicadoresApi(private val sinConexion: Boolean = false) : IndicadoresApi {
        override suspend fun indicadores(): Response<IndicadoresDto> {
            if (sinConexion) throw IOException("sin internet")
            val fecha = "2026-09-15T04:00:00.000Z"
            return Response.success(
                IndicadoresDto(
                    fecha = fecha,
                    uf = IndicadorDto("uf", "Unidad de fomento", "Pesos", fecha, 39_485.65),
                    dolar = IndicadorDto("dolar", "Dólar observado", "Pesos", fecha, 931.2),
                )
            )
        }
    }

    @Before
    fun preparar() {
        api = FakeCobranzaApi()
        // septiembre: uno pagado, uno pendiente y uno en revisión
        api.compromisos = listOf(
            compromisoDto("CP-2026-0101", "PAGADO", monto = 100_000, recargo = 0, vence = "2026-09-05"),
            compromisoDto("CP-2026-0102", "PENDIENTE", monto = 200_000, recargo = 0, vence = "2026-09-25"),
            compromisoDto("CP-2026-0103", "EN_REVISION", monto = 300_000, recargo = 0, vence = "2026-09-30"),
        )
        repositorio = CobranzaRepository(CobranzaRemoto(api), CuentaRemota(FakePerfilApi()))
    }

    private fun crearViewModel(indicadores: IndicadoresRemoto? = null) =
        ResumenCobranzaViewModel(repositorio, indicadores, hoy = { hoy })

    @Test
    fun cargar_calculaElResumenDelMes() {
        val viewModel = crearViewModel()

        viewModel.cargar(usuarioId = 1)

        val estado = viewModel.uiState.value
        assertFalse(estado.cargando)
        assertEquals("Camila", estado.ejecutivo?.nombre)
        assertEquals(3, estado.resumen.totalCompromisos)
        assertEquals(1, estado.resumen.pagados)
        assertEquals(2, estado.resumen.pendientes)
        assertEquals(1, estado.resumen.enRevision)
        assertEquals(100_000L, estado.resumen.montoRecaudado)
        // 1 pagado de 3 -> 33,3 %
        assertEquals(33.3, estado.resumen.tasaCobranza!!, 0.001)
    }

    @Test
    fun mesSiguiente_sinCompromisos_dejaLaTasaVacia() {
        val viewModel = crearViewModel()

        viewModel.mesSiguiente(usuarioId = 1)

        assertEquals(YearMonth.of(2026, 10), viewModel.uiState.value.mes)
        assertEquals(0, viewModel.uiState.value.resumen.totalCompromisos)
        assertNull(viewModel.uiState.value.resumen.tasaCobranza)
    }

    @Test
    fun mesAnterior_vuelveUnMes() {
        val viewModel = crearViewModel()

        viewModel.mesAnterior(usuarioId = 1)

        assertEquals(YearMonth.of(2026, 8), viewModel.uiState.value.mes)
    }

    @Test
    fun cargar_conIndicadores_muestraUfYDolar() {
        val viewModel = crearViewModel(IndicadoresRemoto(FakeIndicadoresApi()))

        viewModel.cargar(usuarioId = 1)

        assertEquals(39_485.65, viewModel.uiState.value.indicadores!!.uf, 0.001)
        assertEquals(LocalDate.of(2026, 9, 15), viewModel.uiState.value.indicadores?.fecha)
    }

    @Test
    fun cargar_siFallaLaApiExterna_igualMuestraElResumen() {
        val viewModel = crearViewModel(IndicadoresRemoto(FakeIndicadoresApi(sinConexion = true)))

        viewModel.cargar(usuarioId = 1)

        assertNull(viewModel.uiState.value.indicadores)
        assertEquals(3, viewModel.uiState.value.resumen.totalCompromisos)
    }

    @Test
    fun cargar_sinConexionAlBackend_muestraErrorAlCargar() {
        api.sinConexion = true
        val viewModel = crearViewModel()

        viewModel.cargar(usuarioId = 1)

        assertFalse(viewModel.uiState.value.cargando)
        assertEquals(R.string.cob_error_cargar, viewModel.uiState.value.error)
    }
}
