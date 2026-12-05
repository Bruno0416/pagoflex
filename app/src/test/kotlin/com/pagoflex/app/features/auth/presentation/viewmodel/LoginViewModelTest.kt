package com.pagoflex.app.features.auth.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.core.ServidorFalso
import com.pagoflex.app.core.network.auth.model.PerfilUsuario
import com.pagoflex.app.features.auth.data.AuthRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// reglas del inicio de sesión: correo y contraseña obligatorios y qué mensaje sale según responde el servidor
class LoginViewModelTest {

    // cambia Dispatchers.Main por uno de prueba para que funcione viewModelScope
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var viewModel: LoginViewModel

    @Before
    fun preparar() {
        // AuthRepository usa RetrofitClient: se le pone el servidor falso
        ServidorFalso.instalar()
        viewModel = LoginViewModel(AuthRepository(ServidorFalso.api(), ServidorFalso.sessionManager))
    }

    // función de apoyo: deja el formulario correcto
    private fun llenarFormularioValido() {
        viewModel.setCorreo("camila@duocuc.cl")
        viewModel.setContrasena("Demo123!")
    }

    // inicia sesión y espera la respuesta del servidor falso
    private fun iniciarSesionYEsperar() {
        viewModel.iniciarSesion()
        esperarHasta { !viewModel.uiState.value.cargando }
    }

    @Test
    fun validarCorreoField_vacio_muestraCorreoObligatorio() {
        viewModel.validarCorreoField()

        assertEquals(R.string.auth_error_correo_obligatorio, viewModel.uiState.value.errorCorreo)
    }

    @Test
    fun validarCorreoField_sinArroba_muestraCorreoInvalido() {
        viewModel.setCorreo("camila.duocuc.cl")

        viewModel.validarCorreoField()

        assertEquals(R.string.auth_error_correo_invalido, viewModel.uiState.value.errorCorreo)
    }

    @Test
    fun validarContrasenaField_conMenosDe6Caracteres_muestraMinima() {
        viewModel.setContrasena("123")

        viewModel.validarContrasenaField()

        assertEquals(R.string.auth_error_contrasena_minima, viewModel.uiState.value.errorContrasena)
    }

    @Test
    fun validarCampos_conDatosValidos_noMuestraErrores() {
        llenarFormularioValido()

        viewModel.validarCorreoField()
        viewModel.validarContrasenaField()

        assertNull(viewModel.uiState.value.errorCorreo)
        assertNull(viewModel.uiState.value.errorContrasena)
    }

    @Test
    fun escribirDespuesDeUnError_borraElErrorDelCampo() {
        // 1. preparar: provocar el error
        viewModel.validarCorreoField()

        // 2. ejecutar: el usuario corrige el correo
        viewModel.setCorreo("c")

        // 3. verificar
        assertNull(viewModel.uiState.value.errorCorreo)
    }

    @Test
    fun iniciarSesion_conCamposVacios_muestraErroresYNoLlamaAlServidor() {
        viewModel.iniciarSesion()

        val estado = viewModel.uiState.value
        assertEquals(R.string.auth_error_correo_obligatorio, estado.errorCorreo)
        assertEquals(R.string.auth_error_contrasena_obligatoria, estado.errorContrasena)
        assertFalse(estado.cargando)
        assertTrue(ServidorFalso.peticiones.isEmpty())
    }

    @Test
    fun iniciarSesion_conDatosValidos_guardaLaSesionYLimpiaElFormulario() {
        // 1. preparar: el servidor acepta el login
        ServidorFalso.responder(
            "POST auth/iniciar-sesion",
            cuerpo = """{"tokenAcceso":"a1","tokenRenovacion":"r1","rol":"USUARIO_FINAL"}"""
        )
        llenarFormularioValido()

        // 2. ejecutar
        iniciarSesionYEsperar()

        // 3. verificar: sesión guardada con su perfil y formulario vacío
        assertEquals(PerfilUsuario.USUARIO_FINAL, ServidorFalso.sesion.sesion.value?.perfil)
        assertEquals("a1", ServidorFalso.sesion.tokens?.accessToken)
        assertEquals("", viewModel.uiState.value.correo)
        assertNull(viewModel.uiState.value.errorLogin)
    }

    @Test
    fun iniciarSesion_conCredencialesIncorrectas_muestraErrorDeCredenciales() {
        ServidorFalso.responder("POST auth/iniciar-sesion", 401)
        llenarFormularioValido()

        iniciarSesionYEsperar()

        assertEquals(R.string.auth_error_credenciales, viewModel.uiState.value.errorLogin)
        assertNull(ServidorFalso.sesion.sesion.value)
    }

    @Test
    fun iniciarSesion_conErrorDelServidor_muestraErrorGeneral() {
        ServidorFalso.responder("POST auth/iniciar-sesion", 500)
        llenarFormularioValido()

        iniciarSesionYEsperar()

        assertEquals(R.string.auth_error_iniciar_sesion, viewModel.uiState.value.errorLogin)
    }

    @Test
    fun iniciarSesion_sinConexion_muestraErrorDeRed() {
        ServidorFalso.sinConexion = true
        llenarFormularioValido()

        iniciarSesionYEsperar()

        assertEquals(R.string.auth_api_error_red, viewModel.uiState.value.errorLogin)
    }

    @Test
    fun limpiarFormulario_dejaElEstadoInicial() {
        llenarFormularioValido()
        viewModel.validarCorreoField()

        viewModel.limpiarFormulario()

        assertEquals("", viewModel.uiState.value.correo)
        assertEquals("", viewModel.uiState.value.contrasena)
        assertNull(viewModel.uiState.value.errorCorreo)
    }
}
