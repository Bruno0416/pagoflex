package com.pagoflex.app.features.perfil

import com.pagoflex.app.features.perfil.data.remote.PerfilApi
import com.pagoflex.app.features.perfil.data.remote.dto.request.ActualizarPerfilRequest
import com.pagoflex.app.features.perfil.data.remote.dto.request.CambiarContrasenaRequest
import com.pagoflex.app.features.perfil.data.remote.dto.response.ActualizarPerfilResponse
import com.pagoflex.app.features.perfil.data.remote.dto.response.PerfilResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class FakePerfilApi : PerfilApi {
    val perfil = PerfilResponse(
        id = "usuario-prueba",
        nombres = "Camila",
        apellidos = "Rojas",
        correo = "camila@duocuc.cl",
        urlAvatar = null
    )

    var sinConexion = false

    // error http al guardar (código y "detail" del ProblemDetail); 0 = sin error
    var codigoError = 0
    var detalleError = ""

    // lo que recibió, para revisarlo en la prueba
    var ultimaActualizacion: ActualizarPerfilRequest? = null
    var ultimoCambioContrasena: CambiarContrasenaRequest? = null
    var avatarEliminado = false

    override suspend fun obtenerPerfil(): PerfilResponse {
        if (sinConexion) throw IOException("Servidor apagado")
        return perfil
    }

    // devuelve el perfil con los datos nuevos; sin sesión nueva (no cambia el token)
    override suspend fun actualizar(request: ActualizarPerfilRequest): ActualizarPerfilResponse {
        revisarErrores()
        ultimaActualizacion = request
        val nuevo = perfil.copy(nombres = request.nombres, apellidos = request.apellidos, correo = request.correo)
        return ActualizarPerfilResponse(perfil = nuevo, sesion = null)
    }

    override suspend fun cambiarContrasena(request: CambiarContrasenaRequest) {
        revisarErrores()
        ultimoCambioContrasena = request
    }

    override suspend fun eliminarAvatar() {
        revisarErrores()
        avatarEliminado = true
    }

    // No se utilizan: el perfil de prueba no tiene foto y guardarla necesita un Bitmap de android.
    override suspend fun descargarAvatar(): ResponseBody = TODO()
    override suspend fun guardarAvatar(imagen: MultipartBody.Part): PerfilResponse = TODO()

    private fun revisarErrores() {
        if (sinConexion) throw IOException("Servidor apagado")
        if (codigoError != 0) {
            val cuerpo = """{"detail":"$detalleError"}""".toResponseBody("application/json".toMediaType())
            throw HttpException(Response.error<Any>(codigoError, cuerpo))
        }
    }
}
