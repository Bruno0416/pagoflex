package com.pagoflex.app.features.reportes.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pagoflex.app.R
import com.pagoflex.app.core.ui.components.buttons.Button
import com.pagoflex.app.core.ui.components.containers.Card
import com.pagoflex.app.core.ui.components.inputs.TextField
import com.pagoflex.app.core.ui.components.model.ComponentVariant
import com.pagoflex.app.core.ui.components.navigation.BarraSuperior
import com.pagoflex.app.core.ui.components.selection.Checkbox
import com.pagoflex.app.core.ui.theme.PagoFlexTheme
import com.pagoflex.app.core.ui.theme.Theme
import com.pagoflex.app.features.reportes.presentation.model.ContactoSoporteUiState
import com.pagoflex.app.features.reportes.presentation.viewmodel.ContactoSoporteViewModel

@Composable
fun ContactoSoporteScreen(
    onVolver: () -> Unit,
    viewModel: ContactoSoporteViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            BarraSuperior(titulo = stringResource(R.string.con_titulo), onVolver = onVolver)
        }
    ) { padding ->
        ContactoSoporteContent(
            uiState = uiState,
            onAsuntoCambia = viewModel::onAsuntoCambia,
            onMensajeCambia = viewModel::onMensajeCambia,
            onTelefonoCambia = viewModel::onTelefonoCambia,
            onAceptaCambia = viewModel::onAceptaCambia,
            onEnviar = viewModel::onEnviar,
            modifier = Modifier.padding(padding)
        )
    }
}

@Composable
fun ContactoSoporteContent(
    uiState: ContactoSoporteUiState,
    onAsuntoCambia: (String) -> Unit,
    onMensajeCambia: (String) -> Unit,
    onTelefonoCambia: (String) -> Unit,
    onAceptaCambia: (Boolean) -> Unit,
    onEnviar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            // imePadding antes del scroll para que el teclado no tape los campos
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(Theme.dimens.paddingSides)
            .padding(bottom = Theme.dimens.spacingXL),
        verticalArrangement = Arrangement.spacedBy(Theme.dimens.spacingM)
    ) {
        // 1. confirmación después de enviar
        if (uiState.enviado) {
            Card(variant = ComponentVariant.Secondary, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Theme.dimens.spacingM)) {
                    Text(
                        stringResource(R.string.con_enviado_titulo),
                        style = Theme.type.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(stringResource(R.string.con_enviado_texto), style = Theme.type.bodyMedium)
                }
            }
        }

        Text(
            stringResource(R.string.con_intro),
            style = Theme.type.bodyMedium,
            color = Theme.colores.onSurfaceVariant
        )

        // 2. campos con su error debajo
        TextField(
            value = uiState.asunto,
            onValueChange = onAsuntoCambia,
            label = stringResource(R.string.con_campo_asunto),
            error = uiState.errorAsunto?.let { stringResource(it) }
        )

        Column {
            TextField(
                value = uiState.mensaje,
                onValueChange = onMensajeCambia,
                label = stringResource(R.string.con_campo_mensaje),
                singleLine = false,
                error = uiState.errorMensaje?.let { stringResource(it) }
            )
            // contador de caracteres, en rojo si se pasa
            val maximo = ContactoSoporteViewModel.MENSAJE_MAXIMO
            Text(
                text = stringResource(R.string.con_contador, uiState.mensaje.length, maximo),
                style = Theme.type.bodySmall,
                color = if (uiState.mensaje.length > maximo) Theme.colores.error
                else Theme.colores.onSurfaceVariant,
                modifier = Modifier.align(Alignment.End)
            )
        }

        TextField(
            value = uiState.telefono,
            onValueChange = onTelefonoCambia,
            label = stringResource(R.string.con_campo_telefono),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            error = uiState.errorTelefono?.let { stringResource(it) }
        )

        Column {
            Checkbox(
                checked = uiState.aceptaContacto,
                onCheckedChange = onAceptaCambia,
                label = stringResource(R.string.con_acepto_contacto)
            )
            uiState.errorAcepta?.let {
                Text(
                    text = stringResource(it),
                    style = Theme.type.bodySmall,
                    color = Theme.colores.error
                )
            }
        }

        // 3. al tocar enviar se valida todo
        Button(onClick = onEnviar, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.con_enviar))
        }
    }
}

// ----------------- PREVIEWS -----------------

@Preview(showBackground = true)
@Composable
private fun ContactoSoporteVacioPreview() {
    PagoFlexTheme {
        ContactoSoporteContent(
            uiState = ContactoSoporteUiState(),
            onAsuntoCambia = {}, onMensajeCambia = {}, onTelefonoCambia = {},
            onAceptaCambia = {}, onEnviar = {}
        )
    }
}

@Preview(showBackground = true, name = "Con errores")
@Composable
private fun ContactoSoporteErroresPreview() {
    PagoFlexTheme {
        ContactoSoporteContent(
            uiState = ContactoSoporteUiState(
                asunto = "Hola",
                telefono = "12",
                errorAsunto = R.string.con_error_asunto_corto,
                errorMensaje = R.string.con_error_mensaje_obligatorio,
                errorTelefono = R.string.val_telefono_invalido,
                errorAcepta = R.string.con_error_acepta
            ),
            onAsuntoCambia = {}, onMensajeCambia = {}, onTelefonoCambia = {},
            onAceptaCambia = {}, onEnviar = {}
        )
    }
}
