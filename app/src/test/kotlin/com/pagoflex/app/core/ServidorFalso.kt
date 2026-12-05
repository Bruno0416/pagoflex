package com.pagoflex.app.core

import com.pagoflex.app.core.network.auth.SessionManager
import com.pagoflex.app.core.network.auth.SessionStore
import com.pagoflex.app.core.network.auth.model.SesionAutenticada
import com.pagoflex.app.core.network.auth.model.SesionUsuario
import com.pagoflex.app.core.network.auth.model.TokensSesion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

// =====================================================================
//  ServidorFalso: backend en memoria para AuthRepository, HomeRepository,
//  DetalleRepository, HistorialRepository y CumplimientoRepository.
//
//  Esos repositorios reciben su api (y Auth también la sesión) por el constructor.
//  En la app se usa la de RetrofitClient; en la prueba se les pasa una api creada
//  con este Retrofit, cuyo cliente responde desde aquí: nunca sale a la red.
//  Uso: AuthRepository(ServidorFalso.api(), ServidorFalso.sessionManager)
// =====================================================================
object ServidorFalso {

    private const val URL_BASE = "http://servidor.falso/api/v1/"

    data class Respuesta(val codigo: Int, val cuerpo: String)

    // respuestas por "MÉTODO ruta"; lo que no está responde 404
    private val respuestas = ConcurrentHashMap<String, Respuesta>()

    // lo que pidió la app, para revisarlo en la prueba
    val peticiones = CopyOnWriteArrayList<String>()

    // json que mandó la app en la última petición con cuerpo
    @Volatile
    var ultimoCuerpo: String? = null

    // interruptor para simular que no hay internet
    @Volatile
    var sinConexion = false

    // sesión guardada en memoria en vez de SharedPreferences
    val sesion = SesionEnMemoria()

    fun responder(metodoYRuta: String, codigo: Int = 200, cuerpo: String = "{}") {
        respuestas[metodoYRuta] = Respuesta(codigo, cuerpo)
    }

    fun instalar() {
        // 1. partir limpio en cada prueba
        respuestas.clear()
        peticiones.clear()
        ultimoCuerpo = null
        sinConexion = false
        sesion.borrarSesion()

        // 2. cliente que responde desde memoria
        val cliente = OkHttpClient.Builder()
            .addInterceptor(Interceptor { cadena -> contestar(cadena) })
            .build()
        val retrofit = Retrofit.Builder()
            .baseUrl(URL_BASE)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        // 3. guardar el retrofit falso y la sesión para pasárselos a los repositorios
        this.retrofit = retrofit
        sessionManager = SessionManager(sesion)
    }

    // retrofit que responde desde memoria; los repositorios lo reciben por el constructor
    lateinit var retrofit: Retrofit
        private set

    lateinit var sessionManager: SessionManager
        private set

    // crea la api falsa de cualquier interfaz Retrofit: ServidorFalso.api<HomeApi>()
    inline fun <reified T> api(): T = retrofit.create(T::class.java)

    // ---------- helpers privados ----------

    private fun contestar(cadena: Interceptor.Chain): Response {
        val peticion = cadena.request()
        val ruta = peticion.url.encodedPath.removePrefix("/api/v1/")
        val clave = "${peticion.method} $ruta"
        peticiones += clave
        peticion.body?.let { cuerpo -> ultimoCuerpo = Buffer().also { cuerpo.writeTo(it) }.readUtf8() }

        if (sinConexion) throw IOException("Servidor apagado")
        val respuesta = respuestas[clave] ?: Respuesta(404, """{"detail":"no encontrado"}""")

        return Response.Builder()
            .request(peticion)
            .protocol(Protocol.HTTP_1_1)
            .code(respuesta.codigo)
            .message("HTTP ${respuesta.codigo}")
            .body(respuesta.cuerpo.toResponseBody("application/json".toMediaType()))
            .build()
    }

}

// SessionStore en memoria: guarda la sesión que deja el login
class SesionEnMemoria : SessionStore {
    private val _sesion = MutableStateFlow<SesionUsuario?>(null)
    override val sesion: StateFlow<SesionUsuario?> = _sesion

    var tokens: TokensSesion? = null
        private set

    override fun leerSesion(): SesionAutenticada? {
        val usuario = _sesion.value ?: return null
        val guardados = tokens ?: return null
        return SesionAutenticada(usuario, guardados, "sesion-prueba")
    }

    override fun guardarSesion(usuario: SesionUsuario, tokens: TokensSesion) {
        this.tokens = tokens
        _sesion.value = usuario
    }

    override fun actualizarTokensSiCoincide(
        sesionKey: String,
        refreshTokenAnterior: String,
        tokens: TokensSesion,
    ): Boolean = false

    override fun borrarSesionSiCoincide(sesionKey: String, refreshTokenAnterior: String): Boolean = false

    override fun borrarSesion() {
        tokens = null
        _sesion.value = null
    }
}
