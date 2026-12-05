package com.pagoflex.app.features.perfil.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.features.perfil.FakePerfilApi
import com.pagoflex.app.features.perfil.data.PerfilRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// formulario del perfil: editar datos, cambiar contraseña y quitar la foto
// (complementa a PerfilViewModelTest, que prueba iniciar y cancelar la edición)
class PerfilViewModelFormularioTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var api: FakePerfilApi
    private lateinit var viewModel: PerfilViewModel

    @Before
    fun preparar() {
        api = FakePerfilApi()
        // sin scope: usa viewModelScope gracias a MainDispatcherRule
        viewModel = PerfilViewModel(PerfilRepository(api))
    }

    // función de apoyo: edición con datos nuevos válidos (mismo correo)
    private fun editarConDatosValidos() {
        viewModel.iniciarEdicion()
        viewModel.setNombres("camila  andrea")
        viewModel.setApellidos("rojas soto")
    }

    // ---------- cargar ----------

    @Test
    fun alCrear_cargaElPerfilEnElFormulario() {
        val estado = viewModel.uiState.value

        assertFalse(estado.cargando)
        assertEquals("Camila", estado.nombres)
        assertEquals("camila@duocuc.cl", estado.correo)
        assertNull(estado.avatar)
    }

    @Test
    fun alCrear_sinConexion_muestraErrorAlCargar() {
        api.sinConexion = true

        val sinRed = PerfilViewModel(PerfilRepository(api))

        assertEquals(R.string.perfil_error_cargar, sinRed.uiState.value.errorGeneral)
    }

    // ---------- guardar datos ----------

    @Test
    fun guardarCambios_conNombresConNumeros_muestraError() {
        editarConDatosValidos()
        viewModel.setNombres("Camila2")   // rompemos SOLO los nombres

        viewModel.guardarCambios(contrasenaActual = "")

        assertEquals(R.string.auth_api_nombres_invalidos, viewModel.uiState.value.errorNombres)
        assertNull(api.ultimaActualizacion)
    }

    @Test
    fun guardarCambios_conCorreoInvalido_muestraError() {
        editarConDatosValidos()
        viewModel.setCorreo("camila@")

        viewModel.guardarCambios(contrasenaActual = "Demo123!")

        assertEquals(R.string.auth_error_correo_invalido, viewModel.uiState.value.errorCorreo)
    }

    @Test
    fun guardarCambios_cambiandoCorreoSinContrasena_pideLaContrasena() {
        editarConDatosValidos()
        viewModel.setCorreo("camila.nueva@duocuc.cl")

        viewModel.guardarCambios(contrasenaActual = "")

        assertEquals(R.string.perfil_contrasena_requerida, viewModel.uiState.value.errorContrasena)
        assertNull(api.ultimaActualizacion)
    }

    @Test
    fun guardarCambios_sinCambios_cierraLaEdicionSinLlamarAlServidor() {
        viewModel.iniciarEdicion()

        viewModel.guardarCambios(contrasenaActual = "")

        assertFalse(viewModel.uiState.value.editando)
        assertNull(api.ultimaActualizacion)
    }

    @Test
    fun guardarCambios_conDatosValidos_guardaNormalizado() {
        // 1. preparar
        editarConDatosValidos()

        // 2. ejecutar
        viewModel.guardarCambios(contrasenaActual = "")

        // 3. verificar: nombres con mayúscula y sin contraseña porque el correo no cambió
        assertEquals("Camila Andrea", api.ultimaActualizacion?.nombres)
        assertEquals("Rojas Soto", api.ultimaActualizacion?.apellidos)
        assertNull(api.ultimaActualizacion?.contrasenaActual)
        assertEquals(R.string.perfil_datos_guardados, viewModel.uiState.value.mensaje)
        assertFalse(viewModel.uiState.value.editando)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun guardarCambios_conCorreoOcupado_muestraCorreoOcupado() {
        editarConDatosValidos()
        viewModel.setCorreo("ocupado@duocuc.cl")
        api.codigoError = 409

        viewModel.guardarCambios(contrasenaActual = "Demo123!")

        assertEquals(R.string.perfil_correo_ocupado, viewModel.uiState.value.errorCorreo)
        assertTrue(viewModel.uiState.value.editando)
    }

    @Test
    fun guardarCambios_conContrasenaActualIncorrecta_laMarcaEnElCampo() {
        editarConDatosValidos()
        viewModel.setCorreo("camila.nueva@duocuc.cl")
        api.codigoError = 400
        api.detalleError = "Contraseña actual incorrecta"

        viewModel.guardarCambios(contrasenaActual = "Otra123!")

        assertEquals(R.string.perfil_contrasena_incorrecta, viewModel.uiState.value.errorContrasena)
        assertNull(viewModel.uiState.value.errorGeneral)
    }

    @Test
    fun guardarCambios_sinConexion_muestraErrorGeneral() {
        editarConDatosValidos()
        api.sinConexion = true

        viewModel.guardarCambios(contrasenaActual = "")

        assertEquals(R.string.perfil_error_guardar, viewModel.uiState.value.errorGeneral)
    }

    @Test
    fun guardarCambios_sinEstarEditando_noHaceNada() {
        viewModel.setNombres("Pepito")

        viewModel.guardarCambios(contrasenaActual = "")

        assertNull(api.ultimaActualizacion)
    }

    // ---------- cambiar contraseña ----------

    @Test
    fun abrirCambioContrasena_mientrasEdita_noSeAbre() {
        viewModel.iniciarEdicion()

        viewModel.abrirCambioContrasena()

        assertFalse(viewModel.uiState.value.cambiandoContrasena)
    }

    @Test
    fun cambiarContrasena_sinLaActual_laPide() {
        viewModel.abrirCambioContrasena()

        viewModel.cambiarContrasena("", "Nueva123!", "Nueva123!")

        assertEquals(R.string.auth_error_contrasena_obligatoria, viewModel.uiState.value.errorContrasena)
        assertNull(api.ultimoCambioContrasena)
    }

    @Test
    fun cambiarContrasena_conNuevaDebil_muestraError() {
        viewModel.abrirCambioContrasena()

        viewModel.cambiarContrasena("Demo123!", "nueva", "nueva")

        assertEquals(R.string.auth_error_contrasena_segura_longitud, viewModel.uiState.value.errorNuevaContrasena)
    }

    @Test
    fun cambiarContrasena_conConfirmacionDistinta_muestraError() {
        viewModel.abrirCambioContrasena()

        viewModel.cambiarContrasena("Demo123!", "Nueva123!", "Nueva123?")

        assertEquals(R.string.auth_error_contrasenas_distintas, viewModel.uiState.value.errorConfirmacion)
    }

    @Test
    fun cambiarContrasena_conDatosValidos_cierraYAvisa() {
        viewModel.abrirCambioContrasena()

        viewModel.cambiarContrasena("Demo123!", "Nueva123!", "Nueva123!")

        assertEquals("Nueva123!", api.ultimoCambioContrasena?.nuevaContrasena)
        assertFalse(viewModel.uiState.value.cambiandoContrasena)
        assertEquals(R.string.perfil_contrasena_guardada, viewModel.uiState.value.mensaje)
    }

    @Test
    fun cambiarContrasena_actualIncorrectaSegunElServidor_laMarcaEnElCampo() {
        viewModel.abrirCambioContrasena()
        api.codigoError = 400
        api.detalleError = "Contraseña actual incorrecta"

        viewModel.cambiarContrasena("Otra123!", "Nueva123!", "Nueva123!")

        assertEquals(R.string.perfil_contrasena_incorrecta, viewModel.uiState.value.errorContrasena)
        assertTrue(viewModel.uiState.value.cambiandoContrasena)
    }

    @Test
    fun cambiarContrasena_errorDelServidor_muestraErrorGeneral() {
        viewModel.abrirCambioContrasena()
        api.codigoError = 500

        viewModel.cambiarContrasena("Demo123!", "Nueva123!", "Nueva123!")

        assertEquals(R.string.perfil_error_cambiar_contrasena, viewModel.uiState.value.errorGeneral)
    }

    @Test
    fun limpiarErrores_borranLosMensajesDeLosCampos() {
        viewModel.abrirCambioContrasena()
        viewModel.cambiarContrasena("", "x", "y")

        viewModel.limpiarErrorContrasenaActual()
        viewModel.limpiarErrorNuevaContrasena()

        assertNull(viewModel.uiState.value.errorContrasena)
        assertNull(viewModel.uiState.value.errorNuevaContrasena)
        assertNull(viewModel.uiState.value.errorConfirmacion)
    }

    @Test
    fun cerrarCambioContrasena_ocultaElFormulario() {
        viewModel.abrirCambioContrasena()

        viewModel.cerrarCambioContrasena()

        assertFalse(viewModel.uiState.value.cambiandoContrasena)
    }

    // ---------- foto ----------

    @Test
    fun eliminarAvatar_quitaLaFotoYAvisa() {
        viewModel.eliminarAvatar()

        assertTrue(api.avatarEliminado)
        assertNull(viewModel.uiState.value.avatar)
        assertEquals(R.string.perfil_foto_eliminada, viewModel.uiState.value.mensaje)
    }

    @Test
    fun eliminarAvatar_sinConexion_muestraErrorDeFoto() {
        api.sinConexion = true

        viewModel.eliminarAvatar()

        assertEquals(R.string.perfil_error_foto, viewModel.uiState.value.errorGeneral)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun limpiarMensaje_borraElMensaje() {
        viewModel.eliminarAvatar()

        viewModel.limpiarMensaje()

        assertNull(viewModel.uiState.value.mensaje)
    }
}
