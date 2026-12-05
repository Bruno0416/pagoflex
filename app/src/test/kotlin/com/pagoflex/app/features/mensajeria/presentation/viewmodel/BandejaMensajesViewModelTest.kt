package com.pagoflex.app.features.mensajeria.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.rules.EstadoReporte
import com.pagoflex.app.core.rules.MotivoReporte
import com.pagoflex.app.features.home.presentation.model.EstadoCompromiso
import com.pagoflex.app.features.mensajeria.data.remote.ConversacionDto
import com.pagoflex.app.features.mensajeria.presentation.model.ConversacionActiva
import com.pagoflex.app.features.reportes.presentation.model.ReporteItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime

// bandeja de mensajes: solo reportes en gestión, con los no leídos primero.
// el viewmodel recibe dos funciones (lambdas), así que no hace falta ninguna api falsa.
class BandejaMensajesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // ---------- datos de apoyo ----------

    private fun reporte(numero: String, estado: EstadoReporte) = ReporteItem(
        numero = numero,
        motivo = MotivoReporte.MONTO_INCORRECTO,
        comentario = null,
        fechaCreacion = LocalDateTime.of(2026, 10, 5, 9, 0),
        estado = estado,
        agente = null,
        fechaToma = null,
        respuesta = null,
        fechaResolucion = null,
        folio = "CP-2026-0106",
        concepto = "Cuota pie departamento",
        textoCuota = "14/36",
        total = 318_500,
        fechaVencimiento = LocalDate.of(2026, 9, 30),
        estadoCompromiso = EstadoCompromiso.EN_REVISION,
        empresa = "Altos del Maipo",
        usuario = "Luis Alberto Muñoz Tapia",
        correo = "lmunoz@correo.ejemplo",
        telefono = null,
        diasHabiles = 1,
        atrasado = false,
    )

    private fun chat(numero: String, mensajes: Long, leidos: Long) =
        ConversacionDto(numero, "EN_ATENCION", false, mensajes, leidos, null)

    private fun conversacion(numero: String, sinLeer: Long) =
        ConversacionActiva(numero, "CP", "concepto", "empresa", "usuario", mensajes = 10, sinLeer = sinLeer)

    // ---------- cargar ----------

    @Test
    fun cargar_soloMuestraReportesEnGestionConLosNoLeidosPrimero() {
        // 1. preparar: un abierto (no tiene chat) y dos en gestión
        val viewModel = BandejaMensajesViewModel(
            reportes = {
                listOf(
                    reporte("REP-0001", EstadoReporte.ABIERTO),
                    reporte("REP-0002", EstadoReporte.EN_GESTION),
                    reporte("REP-0003", EstadoReporte.EN_GESTION),
                )
            },
            conversacion = { numero ->
                if (numero == "REP-0002") chat(numero, mensajes = 4, leidos = 4) else chat(numero, mensajes = 6, leidos = 3)
            }
        )

        // 2. ejecutar
        viewModel.cargar()

        // 3. verificar
        val estado = viewModel.uiState.value
        assertFalse(estado.cargando)
        assertEquals(listOf("REP-0003", "REP-0002"), estado.conversaciones.map { it.numero })
        assertEquals(3L, estado.conversaciones.first().sinLeer)
    }

    @Test
    fun cargar_siFallanLosReportes_muestraError() {
        val viewModel = BandejaMensajesViewModel(
            reportes = { throw IOException("sin conexión") },
            conversacion = { null }
        )

        viewModel.cargar()

        assertFalse(viewModel.uiState.value.cargando)
        assertEquals(R.string.msj_error_cargar, viewModel.uiState.value.error)
    }

    @Test
    fun cargar_sinReportesEnGestion_dejaLaListaVacia() {
        val viewModel = BandejaMensajesViewModel(
            reportes = { listOf(reporte("REP-0001", EstadoReporte.RESUELTO)) },
            conversacion = { null }
        )

        viewModel.cargar()

        assertTrue(viewModel.uiState.value.conversaciones.isEmpty())
    }

    // ---------- funciones del companion ----------

    @Test
    fun aConversacion_sinChat_quedaEnCero() {
        val resultado = BandejaMensajesViewModel.aConversacion(reporte("REP-0002", EstadoReporte.EN_GESTION), null)

        assertEquals(0L, resultado.mensajes)
        assertEquals(0L, resultado.sinLeer)
        assertEquals("Altos del Maipo", resultado.empresa)
    }

    @Test
    fun aConversacion_conMasLeidosQueMensajes_noQuedaNegativo() {
        val resultado = BandejaMensajesViewModel.aConversacion(
            reporte("REP-0002", EstadoReporte.EN_GESTION),
            chat("REP-0002", mensajes = 2, leidos = 5)
        )

        assertEquals(0L, resultado.sinLeer)
    }

    @Test
    fun ordenar_conEmpateDeNoLeidos_ordenaPorNumero() {
        val lista = listOf(
            conversacion("REP-0009", sinLeer = 0),
            conversacion("REP-0005", sinLeer = 2),
            conversacion("REP-0003", sinLeer = 0),
        )

        val ordenada = BandejaMensajesViewModel.ordenar(lista)

        assertEquals(listOf("REP-0005", "REP-0003", "REP-0009"), ordenada.map { it.numero })
    }
}
