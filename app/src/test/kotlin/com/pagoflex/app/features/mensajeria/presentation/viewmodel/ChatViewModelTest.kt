package com.pagoflex.app.features.mensajeria.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.features.mensajeria.data.MensajeriaRepository
import com.pagoflex.app.features.mensajeria.data.remote.FakeMensajeriaApi
import com.pagoflex.app.features.mensajeria.data.remote.MensajeriaRemoto
import com.pagoflex.app.features.mensajeria.presentation.model.ChatUiState
import com.pagoflex.app.features.mensajeria.presentation.model.EstadoEnvio
import com.pagoflex.app.features.mensajeria.presentation.model.RolChat
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

// chat del agente con el ejecutivo sobre un reporte: historial, envío optimista y canal en vivo
class ChatViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val ahora = LocalDateTime.of(2026, 10, 6, 10, 0)

    private lateinit var api: FakeMensajeriaApi

    // respuesta del canal en vivo (sse); por defecto lo rechaza con 403
    private var codigoCanal = 403
    private var cuerpoCanal = ""

    private var viewModel: ChatViewModel? = null

    @Before
    fun preparar() {
        api = FakeMensajeriaApi()
    }

    @After
    fun cerrar() {
        // corta el canal en vivo si quedó abierto
        viewModel?.desconectar()
    }

    // el viewModel carga al crearse, por eso se crea después de configurar la api falsa
    private fun crearViewModel(): ChatViewModel {
        val canal = OkHttpClient.Builder()
            .addInterceptor(Interceptor { cadena ->
                Response.Builder()
                    .request(cadena.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(codigoCanal)
                    .message("sse")
                    .body(cuerpoCanal.toResponseBody("text/event-stream".toMediaType()))
                    .build()
            })
            .build()
        val remoto = MensajeriaRemoto(api, canal, "http://servidor.falso/api/v1/")
        val repositorio = MensajeriaRepository(remoto, RolChat.AGENTE)
        return ChatViewModel(repositorio, "REP-0012", RolChat.AGENTE, ahora = { ahora }).also { viewModel = it }
    }

    // ---------- cargar ----------

    @Test
    fun alCrear_cargaElHistorialYMarcaComoLeido() {
        val chat = crearViewModel()

        val estado = chat.uiState.value
        assertFalse(estado.cargando)
        assertEquals(listOf(11L, 12L), estado.mensajes.map { it.secuencia })
        assertEquals(10L, estado.cursorAnterior)
        // el mensaje del agente es propio porque el chat lo mira el agente
        assertTrue(estado.mensajes.first().propio)
        assertEquals(12L, api.ultimaLectura)
    }

    @Test
    fun alCrear_sinAgenteAsignado_muestraError() {
        api.codigoAlAbrir = 409

        val chat = crearViewModel()

        assertEquals(R.string.chat_error_sin_agente, chat.uiState.value.error)
        assertFalse(chat.uiState.value.cargando)
    }

    @Test
    fun alCrear_sinConexion_muestraErrorDeConexion() {
        api.sinConexion = true

        val chat = crearViewModel()

        assertEquals(R.string.api_error_conexion, chat.uiState.value.error)
    }

    // ---------- enviar ----------

    @Test
    fun enviar_conTexto_agregaElMensajeConfirmado() {
        val chat = crearViewModel()
        chat.setTexto("  Ya revisé el monto  ")

        chat.enviar()

        val ultimo = chat.uiState.value.mensajes.last()
        assertEquals("", chat.uiState.value.texto)
        assertEquals("Ya revisé el monto", ultimo.texto)
        assertEquals(13L, ultimo.secuencia)
        assertEquals(EstadoEnvio.ENVIADO, ultimo.estado)
        assertEquals(13L, api.ultimaLectura)
    }

    @Test
    fun enviar_textoVacio_noEnvia() {
        val chat = crearViewModel()
        chat.setTexto("   ")

        chat.enviar()

        assertEquals(0, api.enviados)
        assertEquals(2, chat.uiState.value.mensajes.size)
    }

    @Test
    fun enviar_textoMuyLargo_avisaYNoEnvia() {
        val chat = crearViewModel()
        chat.setTexto("a".repeat(ChatUiState.LARGO_MAXIMO + 1))

        chat.enviar()

        assertEquals(R.string.chat_error_texto, chat.uiState.value.aviso)
        assertFalse(chat.uiState.value.puedeEnviar)
        assertEquals(0, api.enviados)
    }

    @Test
    fun enviar_conReporteResuelto_quedaSoloLecturaYElMensajeConError() {
        api.codigoAlEnviar = 409
        val chat = crearViewModel()
        chat.setTexto("¿Sigue abierto?")

        chat.enviar()

        val estado = chat.uiState.value
        assertTrue(estado.soloLectura)
        assertEquals(R.string.chat_solo_lectura, estado.aviso)
        assertEquals(EstadoEnvio.ERROR, estado.mensajes.last().estado)
    }

    @Test
    fun enviar_enConversacionSoloLectura_noEnvia() {
        api.soloLectura = true
        val chat = crearViewModel()
        chat.setTexto("Hola")

        chat.enviar()

        assertEquals(0, api.enviados)
    }

    @Test
    fun reintentar_despuesDeUnError_confirmaElMismoMensaje() {
        // 1. preparar: el primer envío falla
        api.codigoAlEnviar = 500
        val chat = crearViewModel()
        chat.setTexto("Reintento")
        chat.enviar()
        val fallido = chat.uiState.value.mensajes.last()
        assertEquals(EstadoEnvio.ERROR, fallido.estado)

        // 2. ejecutar: el backend vuelve y se reintenta
        api.codigoAlEnviar = 200
        chat.reintentar(fallido.clientMessageId)

        // 3. verificar: una sola burbuja, ya confirmada y con el mismo id
        val mensajes = chat.uiState.value.mensajes
        assertEquals(3, mensajes.size)
        assertEquals(fallido.clientMessageId, mensajes.last().clientMessageId)
        assertEquals(EstadoEnvio.ENVIADO, mensajes.last().estado)
    }

    @Test
    fun avisoMostrado_borraElAviso() {
        val chat = crearViewModel()
        chat.setTexto("a".repeat(ChatUiState.LARGO_MAXIMO + 1))
        chat.enviar()

        chat.avisoMostrado()

        assertNull(chat.uiState.value.aviso)
    }

    // ---------- historial ----------

    @Test
    fun cargarAnteriores_agregaLosMensajesAntiguosAlInicio() {
        val chat = crearViewModel()

        chat.cargarAnteriores()

        assertEquals(listOf(9L, 10L, 11L, 12L), chat.uiState.value.mensajes.map { it.secuencia })
        assertNull(chat.uiState.value.cursorAnterior)
        assertFalse(chat.uiState.value.cargandoAnteriores)
    }

    @Test
    fun cargarAnteriores_sinMasMensajes_noHaceNada() {
        api.cursorAnterior = null
        val chat = crearViewModel()

        chat.cargarAnteriores()

        assertEquals(2, chat.uiState.value.mensajes.size)
    }

    // ---------- canal en vivo ----------

    @Test
    fun conectar_conCanalRechazado_avisaSinPermiso() {
        codigoCanal = 403
        val chat = crearViewModel()

        chat.conectar()
        esperarHasta { chat.uiState.value.aviso != null }

        assertEquals(R.string.chat_error_sin_permiso, chat.uiState.value.aviso)
        assertFalse(chat.uiState.value.conectado)
    }

    @Test
    fun conectar_recibeUnMensajeNuevoEnVivo() {
        // 1. preparar: el canal confirma la conexión y manda un mensaje
        codigoCanal = 200
        cuerpoCanal = "event: ready\ndata: ok\n\n" +
                "event: message\n" +
                """data: {"reporteNumero":"REP-0012","rol":"EJECUTIVO","texto":"¿Novedades?","secuencia":13}""" +
                "\n\n"
        val chat = crearViewModel()

        // 2. ejecutar
        chat.conectar()

        // 3. verificar: llega el mensaje y, al cerrarse el canal, queda reconectando
        esperarHasta {
            chat.uiState.value.mensajes.any { it.secuencia == 13L } && chat.uiState.value.reconectando
        }
        assertEquals("¿Novedades?", chat.uiState.value.mensajes.last().texto)
        assertFalse(chat.uiState.value.mensajes.last().propio)

        chat.desconectar()
        assertFalse(chat.uiState.value.reconectando)
    }
}
