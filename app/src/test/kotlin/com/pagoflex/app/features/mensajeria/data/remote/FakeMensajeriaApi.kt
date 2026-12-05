package com.pagoflex.app.features.mensajeria.data.remote

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException

// api falsa de mensajeria-service: responde desde memoria para probar el chat sin backend
class FakeMensajeriaApi : MensajeriaApi {

    // conversación del reporte: dos mensajes y hay mensajes más antiguos
    var mensajes = listOf(
        mensajeDto(11, "AGENTE", "Hola, ¿en qué te ayudo?"),
        mensajeDto(12, "EJECUTIVO", "El cobro ya está repactado."),
    )
    var anteriores = listOf(
        mensajeDto(9, "AGENTE", "Tomé el reporte."),
        mensajeDto(10, "EJECUTIVO", "Gracias."),
    )
    var cursorAnterior: Long? = 10
    var ultimaSecuenciaLeida = 11L

    // interruptores para simular respuestas del backend
    var soloLectura = false
    var sinConexion = false
    var codigoAlAbrir = 200
    var codigoAlEnviar = 200

    // lo que recibió, para revisarlo en la prueba
    var ultimaLectura: Long? = null
    var enviados = 0
    private var siguienteSecuencia = 13L

    override suspend fun conversacion(numero: String): Response<ConversacionDto> {
        if (codigoAlAbrir != 200) return error(codigoAlAbrir)
        return responder(
            ConversacionDto(numero, "EN_ATENCION", soloLectura, mensajes.maxOf { it.secuencia }, ultimaSecuenciaLeida, null)
        )
    }

    override suspend fun mensajes(numero: String, cursor: Long?, limite: Int): Response<PaginaMensajesDto> =
        if (cursor == null) responder(PaginaMensajesDto(mensajes, cursorAnterior))
        else responder(PaginaMensajesDto(anteriores, null))

    override suspend fun enviar(numero: String, body: EnviarMensajeBody): Response<MensajeDto> {
        if (sinConexion) throw IOException("Servidor apagado")
        if (codigoAlEnviar != 200) return error(codigoAlEnviar)
        enviados++
        val confirmado = mensajeDto(siguienteSecuencia++, "AGENTE", body.texto).copy(clientMessageId = body.clientMessageId)
        return Response.success(confirmado)
    }

    override suspend fun marcarLeido(numero: String, body: LecturaBody): Response<Unit> {
        ultimaLectura = body.ultimaSecuencia
        return responder(Unit)
    }

    // ---------- helpers ----------

    private fun <T> responder(cuerpo: T): Response<T> {
        if (sinConexion) throw IOException("Servidor apagado")
        return Response.success(cuerpo)
    }

    private fun <T> error(codigo: Int): Response<T> =
        Response.error(codigo, """{"detail":""}""".toResponseBody("application/json".toMediaType()))

    companion object {
        fun mensajeDto(secuencia: Long, rol: String, texto: String) = MensajeDto(
            id = "m$secuencia",
            reporteNumero = "REP-0012",
            autorId = "u-$rol",
            autor = if (rol == "AGENTE") "Camila" else "Pedro",
            rol = rol,
            texto = texto,
            enviadoEn = "2026-10-06T09:${secuencia.toString().padStart(2, '0')}:00",
            clientMessageId = null,
            secuencia = secuencia,
        )
    }
}
