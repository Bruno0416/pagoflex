package com.pagoflex.app.features.home.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.core.ServidorFalso
import com.pagoflex.app.features.home.data.HomeRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

// inicio del usuario: resumen del mes, próximos compromisos y datos opcionales (nombre, avatar, cumplimiento)
// HomeViewModel usa LocalDate.now() por dentro, así que las fechas de prueba se arman desde hoy
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val hoy = LocalDate.now()
    private val mesActual = YearMonth.from(hoy)

    private lateinit var viewModel: HomeViewModel

    @Before
    fun preparar() {
        ServidorFalso.instalar()
        viewModel = HomeViewModel(HomeRepository(ServidorFalso.api()))
    }

    // compromiso como lo manda el backend
    private fun compromiso(folio: String, estado: String, vence: LocalDate, empresa: String, recargo: Long = 0) =
        """{"folio":"$folio","empresa":"$empresa","concepto":"Cuota","monto":10000,"recargo":$recargo,
           "total":${10_000 + recargo},"fechaVencimiento":"$vence","estado":"$estado","diasAtraso":0,"pagable":true}"""

    // función de apoyo: servidor con todo respondiendo bien
    private fun servidorConDatos() {
        ServidorFalso.responder(
            "GET compromisos/me/resumen",
            cuerpo = """{"mes":"$mesActual","porPagarMes":25000,"pagadoMes":0,"pendientesMes":2,"vencidos":1,
                       "montoVencido":15000,"proximos":[]}"""
        )
        ServidorFalso.responder(
            "GET compromisos/me",
            cuerpo = "[" + listOf(
                compromiso("CP-1", "PENDIENTE", mesActual.atEndOfMonth(), "Altos del Maipo"),
                compromiso("CP-2", "VENCIDO", mesActual.atDay(1), "Colegio San Pedro", recargo = 5000),
                compromiso("CP-3", "PAGADO", mesActual.atDay(1), "Altos del Maipo"),
                compromiso("CP-4", "PENDIENTE", mesActual.plusMonths(1).atDay(10), "Altos del Maipo"),
            ).joinToString(",") + "]"
        )
        ServidorFalso.responder("GET usuarios/me", cuerpo = """{"nombres":"camila andrea","apellidos":"rojas"}""")
        ServidorFalso.responder(
            "GET cumplimiento/me",
            cuerpo = """{"elegibles":4,"pagadosATiempo":3,"porcentaje":75.0,"categoria":"BUENO"}"""
        )
    }

    private fun cargarYEsperar() {
        viewModel.cargarInicio()
        esperarHasta { !viewModel.uiState.value.cargando }
    }

    @Test
    fun cargarInicio_armaElResumenDelMes() {
        servidorConDatos()

        cargarYEsperar()

        val estado = viewModel.uiState.value
        assertNull(estado.mensajeError)
        assertEquals(mesActual, estado.periodo)
        assertEquals(25_000L, estado.resumen.totalPorPagar)
        // solo pendientes y vencidos del mes, ordenados por vencimiento
        assertEquals(listOf("CP-2", "CP-1"), estado.compromisos.map { it.folio })
        assertEquals(2, estado.resumen.cantidadOrganizaciones)
        assertEquals(5_000L, estado.resumen.totalRecargos)
        assertEquals("CP-2", estado.resumen.vencidoDestacado?.folio)
        assertEquals("CP-1", estado.resumen.proximoCompromiso?.folio)
        assertEquals(75.0, estado.resumen.cumplimiento.porcentaje!!, 0.01)
        assertNotNull(estado.ultimaActualizacion)
    }

    @Test
    fun cargarInicio_muestraNombreEInicialesDelUsuario() {
        servidorConDatos()

        cargarYEsperar()

        assertEquals("camila", viewModel.uiState.value.nombreUsuario)
        assertEquals("CR", viewModel.uiState.value.inicialesUsuario)
    }

    @Test
    fun cargarInicio_siFallanLosDatosOpcionales_igualMuestraElResumen() {
        servidorConDatos()
        // falla el perfil y el cumplimiento; el avatar no está (404)
        ServidorFalso.responder("GET usuarios/me", 500)
        ServidorFalso.responder("GET cumplimiento/me", 500)

        cargarYEsperar()

        val estado = viewModel.uiState.value
        assertNull(estado.mensajeError)
        assertEquals("", estado.nombreUsuario)
        assertNull(estado.avatarUsuario)
        assertEquals(0, estado.resumen.cumplimiento.elegibles)
        assertEquals(2, estado.compromisos.size)
    }

    @Test
    fun cargarInicio_siFallaElResumen_muestraError() {
        servidorConDatos()
        ServidorFalso.responder("GET compromisos/me/resumen", 500)

        cargarYEsperar()

        assertEquals(R.string.home_error_cargar, viewModel.uiState.value.mensajeError)
    }

    @Test
    fun cargarInicio_sinConexion_muestraError() {
        ServidorFalso.sinConexion = true

        cargarYEsperar()

        assertFalse(viewModel.uiState.value.cargando)
        assertEquals(R.string.home_error_cargar, viewModel.uiState.value.mensajeError)
    }
}
