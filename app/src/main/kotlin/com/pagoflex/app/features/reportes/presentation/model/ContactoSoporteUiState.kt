package com.pagoflex.app.features.reportes.presentation.model

// formulario para contactar a soporte desde ayuda
data class ContactoSoporteUiState(
    val asunto: String = "",
    val mensaje: String = "",
    val telefono: String = "",
    val aceptaContacto: Boolean = false,
    val enviado: Boolean = false,

    // errores: id del texto en strings_contacto.xml o null si está bien
    val errorAsunto: Int? = null,
    val errorMensaje: Int? = null,
    val errorTelefono: Int? = null,
    val errorAcepta: Int? = null,
)
