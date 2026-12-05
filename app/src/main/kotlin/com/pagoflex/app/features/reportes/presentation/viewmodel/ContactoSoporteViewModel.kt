package com.pagoflex.app.features.reportes.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.pagoflex.app.R
import com.pagoflex.app.core.validators.Validaciones
import com.pagoflex.app.features.reportes.presentation.model.ContactoSoporteUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ContactoSoporteViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ContactoSoporteUiState())
    val uiState: StateFlow<ContactoSoporteUiState> = _uiState.asStateFlow()

    // ---------- campos ----------
    // cada cambio guarda el valor y limpia solo el error de ese campo
    fun onAsuntoCambia(valor: String) {
        _uiState.update { it.copy(asunto = valor, errorAsunto = null, enviado = false) }
    }

    fun onMensajeCambia(valor: String) {
        _uiState.update { it.copy(mensaje = valor, errorMensaje = null, enviado = false) }
    }

    fun onTelefonoCambia(valor: String) {
        _uiState.update { it.copy(telefono = valor, errorTelefono = null, enviado = false) }
    }

    fun onAceptaCambia(valor: Boolean) {
        _uiState.update { it.copy(aceptaContacto = valor, errorAcepta = null, enviado = false) }
    }

    // ---------- validar ----------
    // revisa todo, guarda los errores y devuelve true si no hay ninguno
    fun validar(): Boolean {
        val estado = _uiState.value

        // 1. asunto obligatorio y con un mínimo de caracteres
        val errorAsunto = when {
            estado.asunto.isBlank() -> R.string.con_error_asunto_obligatorio
            estado.asunto.trim().length < ASUNTO_MINIMO -> R.string.con_error_asunto_corto
            else -> null
        }

        // 2. mensaje obligatorio y con un máximo de caracteres
        val errorMensaje = when {
            estado.mensaje.isBlank() -> R.string.con_error_mensaje_obligatorio
            estado.mensaje.length > MENSAJE_MAXIMO -> R.string.con_error_mensaje_largo
            else -> null
        }

        // 3. teléfono opcional: si lo escribe se valida con la regla compartida
        val errorTelefono = if (estado.telefono.isBlank()) null
        else Validaciones.validarTelefono(estado.telefono)

        // 4. aceptar el contacto es obligatorio
        val errorAcepta = if (!estado.aceptaContacto) R.string.con_error_acepta else null

        _uiState.update {
            it.copy(
                errorAsunto = errorAsunto,
                errorMensaje = errorMensaje,
                errorTelefono = errorTelefono,
                errorAcepta = errorAcepta
            )
        }

        return listOf(errorAsunto, errorMensaje, errorTelefono, errorAcepta).all { it == null }
    }

    // ---------- enviar ----------
    // sin backend: si está todo bien, limpia el formulario y confirma
    fun onEnviar() {
        if (!validar()) return
        _uiState.value = ContactoSoporteUiState(enviado = true)
    }

    companion object {
        const val ASUNTO_MINIMO = 5
        const val MENSAJE_MAXIMO = 300
    }
}
