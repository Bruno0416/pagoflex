package com.pagoflex.app.features.reportes

import com.pagoflex.app.R
import com.pagoflex.app.features.reportes.presentation.viewmodel.ContactoSoporteViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ContactoSoporteViewModelTest {

    private lateinit var viewModel: ContactoSoporteViewModel

    @Before
    fun preparar() {
        viewModel = ContactoSoporteViewModel()
    }

    // deja todo válido; cada prueba rompe solo una cosa
    private fun llenarFormularioValido() {
        viewModel.onAsuntoCambia("Cobro duplicado")
        viewModel.onMensajeCambia("Me llegó dos veces el cobro de septiembre")
        viewModel.onTelefonoCambia("+56 9 1234 5678")
        viewModel.onAceptaCambia(true)
    }

    @Test
    fun enviar_conDatosValidos_limpiaYConfirma() {
        llenarFormularioValido()

        viewModel.onEnviar()

        val estado = viewModel.uiState.value
        assertTrue(estado.enviado)
        assertEquals("", estado.asunto)
        assertEquals("", estado.mensaje)
        assertFalse(estado.aceptaContacto)
    }

    @Test
    fun validar_conAsuntoCorto_muestraError() {
        llenarFormularioValido()
        viewModel.onAsuntoCambia("Hola")

        val valido = viewModel.validar()

        assertFalse(valido)
        assertEquals(R.string.con_error_asunto_corto, viewModel.uiState.value.errorAsunto)
    }

    @Test
    fun validar_conMensajeVacio_muestraError() {
        llenarFormularioValido()
        viewModel.onMensajeCambia("")

        val valido = viewModel.validar()

        assertFalse(valido)
        assertEquals(R.string.con_error_mensaje_obligatorio, viewModel.uiState.value.errorMensaje)
    }

    @Test
    fun validar_conMensajeMuyLargo_muestraError() {
        llenarFormularioValido()
        viewModel.onMensajeCambia("a".repeat(301))

        val valido = viewModel.validar()

        assertFalse(valido)
        assertEquals(R.string.con_error_mensaje_largo, viewModel.uiState.value.errorMensaje)
    }

    @Test
    fun validar_conTelefonoInvalido_muestraError() {
        llenarFormularioValido()
        viewModel.onTelefonoCambia("12ab")

        val valido = viewModel.validar()

        assertFalse(valido)
        assertEquals(R.string.val_telefono_invalido, viewModel.uiState.value.errorTelefono)
    }

    @Test
    fun validar_sinTelefono_esValido() {
        llenarFormularioValido()
        viewModel.onTelefonoCambia("")

        val valido = viewModel.validar()

        assertTrue(valido)
        assertNull(viewModel.uiState.value.errorTelefono)
    }

    @Test
    fun enviar_sinAceptarContacto_noEnvia() {
        llenarFormularioValido()
        viewModel.onAceptaCambia(false)

        viewModel.onEnviar()

        val estado = viewModel.uiState.value
        assertFalse(estado.enviado)
        assertEquals(R.string.con_error_acepta, estado.errorAcepta)
    }
}
