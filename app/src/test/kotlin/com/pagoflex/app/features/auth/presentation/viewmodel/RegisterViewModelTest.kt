package com.pagoflex.app.features.auth.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.core.ServidorFalso
import com.pagoflex.app.features.auth.data.AuthRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// reglas del registro: rut con dígito verificador, nombres sin números, contraseña segura,
// confirmación igual y aceptar los términos. cada prueba rompe UNA sola cosa.
class RegisterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var viewModel: RegisterViewModel

    // se pone en true cuando el registro sale bien
    private var registrado = false

    @Before
    fun preparar() {
        ServidorFalso.instalar()
        viewModel = RegisterViewModel(AuthRepository(ServidorFalso.api(), ServidorFalso.sessionManager))
        registrado = false
    }

    // función de apoyo: deja TODO correcto
    private fun llenarFormularioValido() {
        viewModel.setRut("12.476.318-5")
        viewModel.setNombres("camila  andrea")
        viewModel.setApellidos("rojas")
        viewModel.setCorreo("camila@duocuc.cl")
        viewModel.setContrasena("Demo123!")
        viewModel.setConfirmarContrasena("Demo123!")
        viewModel.setTerminosYCondiciones(true)
    }

    private fun registrarYEsperar() {
        viewModel.registrar { registrado = true }
        esperarHasta { !viewModel.uiState.value.cargando }
    }

    // ---------- validación por campo ----------

    @Test
    fun validarRutField_vacio_muestraRutObligatorio() {
        viewModel.validarRutField()

        assertEquals(R.string.auth_error_rut_obligatorio, viewModel.uiState.value.errorRut)
    }

    @Test
    fun validarRutField_conDigitoVerificadorMalo_muestraRutInvalido() {
        viewModel.setRut("12.476.318-4")

        viewModel.validarRutField()

        assertEquals(R.string.auth_error_rut_invalido, viewModel.uiState.value.errorRut)
    }

    @Test
    fun validarRutField_conRutValido_noMuestraError() {
        viewModel.setRut("12.476.318-5")

        viewModel.validarRutField()

        assertNull(viewModel.uiState.value.errorRut)
    }

    @Test
    fun validarNombresField_conNumeros_muestraNombresInvalidos() {
        viewModel.setNombres("Camila2")

        viewModel.validarNombresField()

        assertEquals(R.string.auth_api_nombres_invalidos, viewModel.uiState.value.errorNombres)
    }

    @Test
    fun validarApellidosField_vacio_muestraApellidosObligatorios() {
        viewModel.validarApellidosField()

        assertEquals(R.string.auth_error_apellidos_obligatorios, viewModel.uiState.value.errorApellidos)
    }

    @Test
    fun validarCorreoField_sinDominio_muestraCorreoInvalido() {
        viewModel.setCorreo("camila@duocuc")

        viewModel.validarCorreoField()

        assertEquals(R.string.auth_error_correo_invalido, viewModel.uiState.value.errorCorreo)
    }

    @Test
    fun validarContrasenaField_conMenosDe8Caracteres_muestraErrorDeLongitud() {
        viewModel.setContrasena("De1!")

        viewModel.validarContrasenaField()

        assertEquals(R.string.auth_error_contrasena_segura_longitud, viewModel.uiState.value.errorContrasena)
    }

    @Test
    fun validarContrasenaField_sinMayuscula_muestraErrorDeMayuscula() {
        viewModel.setContrasena("demo1234!")

        viewModel.validarContrasenaField()

        assertEquals(R.string.auth_error_contrasena_segura_mayuscula, viewModel.uiState.value.errorContrasena)
    }

    @Test
    fun validarContrasenaField_sinSimbolo_muestraErrorDeCaracterEspecial() {
        viewModel.setContrasena("Demo12345")

        viewModel.validarContrasenaField()

        assertEquals(R.string.auth_error_contrasena_segura_especial, viewModel.uiState.value.errorContrasena)
    }

    @Test
    fun validarConfirmarContrasenaField_distinta_muestraContrasenasDistintas() {
        viewModel.setContrasena("Demo123!")
        viewModel.setConfirmarContrasena("Demo123?")

        viewModel.validarConfirmarContrasenaField()

        assertEquals(
            R.string.auth_error_contrasenas_distintas,
            viewModel.uiState.value.errorConfirmarContrasena
        )
    }

    @Test
    fun setRut_despuesDeUnError_borraElError() {
        viewModel.validarRutField()

        viewModel.setRut("1")

        assertNull(viewModel.uiState.value.errorRut)
    }

    // ---------- registrar ----------

    @Test
    fun registrar_sinAceptarTerminos_muestraErrorYNoLlamaAlServidor() {
        llenarFormularioValido()
        viewModel.setTerminosYCondiciones(false)   // rompemos SOLO los términos

        viewModel.registrar { registrado = true }

        assertEquals(
            R.string.auth_error_terminos_y_condiciones,
            viewModel.uiState.value.errorTerminosYCondiciones
        )
        assertFalse(registrado)
        assertTrue(ServidorFalso.peticiones.isEmpty())
    }

    @Test
    fun registrar_conRutInvalido_noRegistra() {
        llenarFormularioValido()
        viewModel.setRut("11.111.111-2")   // rompemos SOLO el rut

        viewModel.registrar { registrado = true }

        assertEquals(R.string.auth_error_rut_invalido, viewModel.uiState.value.errorRut)
        assertNull(viewModel.uiState.value.errorCorreo)
        assertFalse(registrado)
    }

    @Test
    fun registrar_conDatosValidos_enviaDatosNormalizadosYAvisaExito() {
        // 1. preparar
        ServidorFalso.responder("POST auth/registro", 201)
        llenarFormularioValido()

        // 2. ejecutar
        registrarYEsperar()

        // 3. verificar: rut sin puntos, nombres con mayúscula y contraseñas borradas
        assertTrue(registrado)
        val enviado = ServidorFalso.ultimoCuerpo.orEmpty()
        assertTrue(enviado.contains("\"rut\":\"12476318-5\""))
        assertTrue(enviado.contains("\"nombres\":\"Camila Andrea\""))
        assertEquals("", viewModel.uiState.value.contrasena)
        assertEquals("", viewModel.uiState.value.confirmarContrasena)
    }

    @Test
    fun registrar_conCorreoDuplicado_muestraErrorDeDuplicado() {
        ServidorFalso.responder("POST auth/registro", 409)
        llenarFormularioValido()

        registrarYEsperar()

        assertFalse(registrado)
        assertEquals(R.string.auth_api_registro_duplicado, viewModel.uiState.value.errorRegistro)
    }

    @Test
    fun registrar_conDatosRechazados_muestraDatosInvalidos() {
        ServidorFalso.responder("POST auth/registro", 400)
        llenarFormularioValido()

        registrarYEsperar()

        assertEquals(R.string.auth_api_registro_datos_invalidos, viewModel.uiState.value.errorRegistro)
    }

    @Test
    fun registrar_conMuchosIntentos_muestraMuchasSolicitudes() {
        ServidorFalso.responder("POST auth/registro", 429)
        llenarFormularioValido()

        registrarYEsperar()

        assertEquals(R.string.auth_api_muchas_solicitudes, viewModel.uiState.value.errorRegistro)
    }

    @Test
    fun registrar_conErrorDelServidor_muestraErrorDeServidor() {
        ServidorFalso.responder("POST auth/registro", 503)
        llenarFormularioValido()

        registrarYEsperar()

        assertEquals(R.string.auth_api_registro_error_servidor, viewModel.uiState.value.errorRegistro)
    }

    @Test
    fun registrar_sinConexion_muestraErrorDeRed() {
        ServidorFalso.sinConexion = true
        llenarFormularioValido()

        registrarYEsperar()

        assertFalse(registrado)
        assertEquals(R.string.auth_api_error_red, viewModel.uiState.value.errorRegistro)
    }

    @Test
    fun setCodigoEmpresa_guardaElCodigo() {
        viewModel.setCodigoEmpresa("EC-01")

        assertEquals("EC-01", viewModel.uiState.value.codigoEmpresa)
        assertNull(viewModel.uiState.value.errorCodigoEmpresa)
    }
}
