package com.pagoflex.app.features.pago

import com.pagoflex.app.features.pago.data.remote.PagoApi
import com.pagoflex.app.features.pago.data.remote.dto.request.ConfirmarPagoRequest
import com.pagoflex.app.features.pago.data.remote.dto.response.CotizacionPagoResponse
import com.pagoflex.app.features.pago.data.remote.dto.response.PagoConfirmadoResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class FakePagoApi : PagoApi {
    val cotizacion = CotizacionPagoResponse(
        folio = "PF-001",
        empresa = "Empresa de prueba",
        concepto = "Cuota de noviembre",
        numeroCuota = 1,
        totalCuotas = 3,
        monto = 25000L,
        recargo = 0L,
        total = 25000L,
        fechaVencimiento = "2026-11-30",
        fechaConsulta = "2026-11-24",
        cotizacionId = "cotizacion-prueba"
    )

    // interruptores para simular rechazos del backend (código http + "code" del ProblemDetail)
    var errorAlCotizar: Pair<Int, String>? = null
    var errorAlPagar: Pair<Int, String>? = null
    var sinConexionAlPagar = false
    var folioAnterior: String? = null

    // lo que recibió, para revisarlo en la prueba
    val llavesRecibidas = mutableListOf<String>()
    var ultimoPago: ConfirmarPagoRequest? = null

    override suspend fun cotizar(folio: String): CotizacionPagoResponse {
        errorAlCotizar?.let { (codigo, code) -> throw rechazo(codigo, code) }
        return cotizacion.copy(folio = folio)
    }

    override suspend fun pagar(
        folio: String,
        idempotencyKey: String,
        body: ConfirmarPagoRequest
    ): PagoConfirmadoResponse {
        llavesRecibidas += idempotencyKey
        if (sinConexionAlPagar) throw IOException("Servidor apagado")
        errorAlPagar?.let { (codigo, code) -> throw rechazo(codigo, code) }
        ultimoPago = body
        return PagoConfirmadoResponse(numeroComprobante = "CMP-2026-0001")
    }

    // error http con el mismo formato ProblemDetail del backend
    private fun rechazo(codigo: Int, code: String): HttpException {
        val detalles = folioAnterior?.let { ""","details":{"folioAnterior":"$it"}""" }.orEmpty()
        val cuerpo = """{"code":"$code"$detalles}""".toResponseBody("application/json".toMediaType())
        return HttpException(Response.error<Any>(codigo, cuerpo))
    }
}
