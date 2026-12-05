package com.pagoflex.app.features.auth.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.core.ServidorFalso
import com.pagoflex.app.features.auth.data.AuthRepository
import com.pagoflex.app.features.auth.presentation.model.PasoRecuperacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// recuperar contraseña en 3 pasos: correo -> código de 6 caracteres -> nueva contraseña segura
class RecuperarContrasenaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var viewModel: RecuperarContrasenaViewModel

    @Before
    fun preparar() {
        ServidorFalso.instalar()
        // por defecto el servidor acepta cada paso
        ServidorFalso.responder("POST auth/recuperacion", 200)
        ServidorFalso.responder("POST auth/recuperacion/reenviar", 200)
        ServidorFalso.responder("POST auth/recuperacion/verificar", cuerpo = """{"tokenRestablecimiento":"t-123"}""")
        ServidorFalso.responder("POST auth/recuperacion/restablecer", 200)
        viewModel = RecuperarContrasenaViewModel(AuthRepository(ServidorFalso.api(), ServidorFalso.sessionManager))
    }

    // ---------- funciones de apoyo ----------

    private fun esperar() = esperarHasta { !viewModel.uiState.value.cargando }

    private fun llegarAPasoCodigo() {
        viewModel.setCorreo("camila@duocuc.cl")
        viewModel.solicitarCodigo()
        esperar()
    }

    private fun llegarAPasoContrasena() {
        llegarAPasoCodigo()
        viewModel.setCodigo("ABC123")
        viewModel.verificarCodigo()
        esperar()
    }

    // ---------- paso 1: correo ----------

    @Test
    fun validarCorreoField_vacio_muestraCorreoObligatorio() {
        viewModel.validarCorreoField()

        assertEquals(R.string.auth_error_correo_obligatorio, viewModel.uiState.value.errorCorreo)
    }

    @Test
    fun solicitarCodigo_conCorreoInvalido_noAvanza() {
        viewModel.setCorreo("camila")

        viewModel.solicitarCodigo()

        assertEquals(R.string.auth_error_correo_invalido, viewModel.uiState.value.errorCorreo)
        assertEquals(PasoRecuperacion.CORREO, viewModel.uiState.value.paso)
        assertTrue(ServidorFalso.peticiones.isEmpty())
    }

    @Test
    fun solicitarCodigo_conCorreoValido_pasaAlPasoCodigo() {
        viewModel.setCorreo("  camila@duocuc.cl ")
        viewModel.solicitarCodigo()
        esperar()

        assertEquals(PasoRecuperacion.CODIGO, viewModel.uiState.value.paso)
        // el correo queda sin espacios
        assertEquals("camila@duocuc.cl", viewModel.uiState.value.correo)
    }

    @Test
    fun solicitarCodigo_conMuchasSolicitudes_muestraErrorYNoAvanza() {
        ServidorFalso.responder("POST auth/recuperacion", 429)
        viewModel.setCorreo("camila@duocuc.cl")

        viewModel.solicitarCodigo()
        esperar()

        assertEquals(R.string.auth_api_muchas_solicitudes, viewModel.uiState.value.errorRecuperacion)
        assertEquals(PasoRecuperacion.CORREO, viewModel.uiState.value.paso)
    }

    @Test
    fun solicitarCodigo_sinConexion_muestraErrorDeRed() {
        ServidorFalso.sinConexion = true
        viewModel.setCorreo("camila@duocuc.cl")

        viewModel.solicitarCodigo()
        esperar()

        assertEquals(R.string.auth_api_error_red, viewModel.uiState.value.errorRecuperacion)
    }

    // ---------- paso 2: código ----------

    @Test
    fun setCodigo_dejaSoloLetrasYNumerosEnMayusculaHasta6() {
        viewModel.setCodigo("ab-12 cd9")

        assertEquals("AB12CD", viewModel.uiState.value.codigo)
    }

    @Test
    fun verificarCodigo_conMenosDe6Caracteres_muestraErrorDeLongitud() {
        llegarAPasoCodigo()
        viewModel.setCodigo("AB1")

        viewModel.verificarCodigo()

        assertEquals(R.string.auth_api_codigo_longitud, viewModel.uiState.value.errorCodigo)
        assertEquals(PasoRecuperacion.CODIGO, viewModel.uiState.value.paso)
    }

    @Test
    fun verificarCodigo_conCodigoCorrecto_pasaAlPasoContrasena() {
        llegarAPasoContrasena()

        assertEquals(PasoRecuperacion.CONTRASENA, viewModel.uiState.value.paso)
        assertNull(viewModel.uiState.value.errorRecuperacion)
    }

    @Test
    fun verificarCodigo_conCodigoIncorrecto_muestraCodigoInvalido() {
        ServidorFalso.responder("POST auth/recuperacion/verificar", 400)
        llegarAPasoCodigo()
        viewModel.setCodigo("ZZZ999")

        viewModel.verificarCodigo()
        esperar()

        assertEquals(R.string.auth_api_codigo_invalido, viewModel.uiState.value.errorRecuperacion)
        assertEquals(PasoRecuperacion.CODIGO, viewModel.uiState.value.paso)
    }

    @Test
    fun reenviarCodigo_marcaCodigoReenviadoYBorraElCodigo() {
        llegarAPasoCodigo()
        viewModel.setCodigo("ABC")

        viewModel.reenviarCodigo()
        esperar()

        assertTrue(viewModel.uiState.value.codigoReenviado)
        assertEquals("", viewModel.uiState.value.codigo)
    }

    @Test
    fun cambiarCorreo_desdeElPasoCodigo_vuelveAlCorreoSinPerderlo() {
        llegarAPasoCodigo()

        viewModel.cambiarCorreo()

        assertEquals(PasoRecuperacion.CORREO, viewModel.uiState.value.paso)
        assertEquals("camila@duocuc.cl", viewModel.uiState.value.correo)
    }

    // ---------- paso 3: nueva contraseña ----------

    @Test
    fun validarContrasenaField_sinNumero_muestraErrorDeNumero() {
        viewModel.setNuevaContrasena("Demoooo!")

        viewModel.validarContrasenaField()

        assertEquals(R.string.auth_error_contrasena_segura_numero, viewModel.uiState.value.errorContrasena)
    }

    @Test
    fun validarConfirmacionField_vacia_muestraConfirmacionObligatoria() {
        viewModel.setNuevaContrasena("Nueva123!")

        viewModel.validarConfirmacionField()

        assertEquals(R.string.auth_error_confirmacion_obligatoria, viewModel.uiState.value.errorConfirmacion)
    }

    @Test
    fun restablecerContrasena_conContrasenasDistintas_noAvanza() {
        llegarAPasoContrasena()
        viewModel.setNuevaContrasena("Nueva123!")
        viewModel.setConfirmarContrasena("Nueva123?")

        viewModel.restablecerContrasena()

        assertEquals(R.string.auth_error_contrasenas_distintas, viewModel.uiState.value.errorConfirmacion)
        assertEquals(PasoRecuperacion.CONTRASENA, viewModel.uiState.value.paso)
    }

    @Test
    fun restablecerContrasena_conDatosValidos_terminaEnExito() {
        llegarAPasoContrasena()
        viewModel.setNuevaContrasena("Nueva123!")
        viewModel.setConfirmarContrasena("Nueva123!")

        viewModel.restablecerContrasena()
        esperar()

        assertEquals(PasoRecuperacion.EXITO, viewModel.uiState.value.paso)
        assertEquals("", viewModel.uiState.value.nuevaContrasena)
        // se mandó el token que entregó el paso del código
        assertTrue(ServidorFalso.ultimoCuerpo.orEmpty().contains("t-123"))
    }

    @Test
    fun restablecerContrasena_sinPasarPorElCodigo_noHaceNada() {
        viewModel.setNuevaContrasena("Nueva123!")
        viewModel.setConfirmarContrasena("Nueva123!")

        viewModel.restablecerContrasena()

        assertEquals(PasoRecuperacion.CORREO, viewModel.uiState.value.paso)
        assertTrue(ServidorFalso.peticiones.isEmpty())
    }

    @Test
    fun volverPasoAnterior_desdeContrasena_vuelveAlCodigoYPideUnoNuevo() {
        llegarAPasoContrasena()

        viewModel.volverPasoAnterior()

        assertEquals(PasoRecuperacion.CODIGO, viewModel.uiState.value.paso)
        assertTrue(viewModel.uiState.value.requiereNuevoCodigo)

        // con requiereNuevoCodigo no se puede volver a verificar el mismo código
        viewModel.setCodigo("ABC123")
        viewModel.verificarCodigo()
        assertFalse(viewModel.uiState.value.cargando)
        assertEquals(PasoRecuperacion.CODIGO, viewModel.uiState.value.paso)
    }

    @Test
    fun reiniciar_dejaElEstadoInicial() {
        llegarAPasoCodigo()

        viewModel.reiniciar()

        assertEquals(PasoRecuperacion.CORREO, viewModel.uiState.value.paso)
        assertEquals("", viewModel.uiState.value.correo)
    }
}
