package com.pagoflex.app.core.ui.styles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.pagoflex.app.core.ui.components.model.ComponentSize
import com.pagoflex.app.core.ui.components.model.ComponentVariant
import com.pagoflex.app.core.ui.theme.ButtonShape
import com.pagoflex.app.core.ui.theme.Theme

// todos los estilos de los botones en un solo lugar, igual que EstilosBoton del profe:
// para cambiar el color de un tipo de botón se cambia aquí y se aplica en toda la app
object EstilosBoton {

    // ---------- forma y relleno ----------
    val forma: Shape = ButtonShape

    @Composable
    fun relleno(size: ComponentSize): PaddingValues = when (size) {
        ComponentSize.Default -> Theme.dimens.paddingButton
        ComponentSize.Small -> Theme.dimens.paddingButtonSmall
    }

    // ---------- botón principal (relleno) ----------
    @Composable
    fun coloresPrincipal(variant: ComponentVariant): ButtonColors = when (variant) {
        ComponentVariant.Primary -> ButtonDefaults.buttonColors(
            containerColor = Theme.colores.primary,
            contentColor = Theme.colores.onPrimary,
            disabledContainerColor = Theme.colores.primary.copy(alpha = 0.20f),
            disabledContentColor = Theme.colores.onPrimary.copy(alpha = 0.50f)
        )

        ComponentVariant.Secondary -> ButtonDefaults.buttonColors(
            containerColor = Theme.colores.secondary,
            contentColor = Theme.colores.onSecondary,
            disabledContainerColor = Theme.colores.secondary.copy(alpha = 0.20f),
            disabledContentColor = Theme.colores.onSecondary.copy(alpha = 0.50f)
        )

        ComponentVariant.Destructive -> ButtonDefaults.buttonColors(
            containerColor = Theme.colores.error,
            contentColor = Theme.colores.onError,
            disabledContainerColor = Theme.colores.error.copy(alpha = 0.20f),
            disabledContentColor = Theme.colores.onPrimary.copy(alpha = 0.50f)
        )
    }

    // ---------- botón con borde ----------
    @Composable
    private fun colorBorde(variant: ComponentVariant): Color = when (variant) {
        ComponentVariant.Primary -> Theme.colores.primary
        ComponentVariant.Secondary -> Theme.colores.outline
        ComponentVariant.Destructive -> Theme.colores.error
    }

    @Composable
    fun coloresContorno(variant: ComponentVariant): ButtonColors = ButtonDefaults.outlinedButtonColors(
        containerColor = Color.Transparent,
        contentColor = when (variant) {
            ComponentVariant.Primary -> Theme.colores.primary
            ComponentVariant.Secondary -> Theme.colores.onSurface
            ComponentVariant.Destructive -> Theme.colores.error
        },
        disabledContainerColor = Theme.colores.surfaceContainerHighest,
        disabledContentColor = Theme.colores.outline
    )

    @Composable
    fun bordeContorno(variant: ComponentVariant, size: ComponentSize): BorderStroke = BorderStroke(
        width = if (size == ComponentSize.Small) 1.5.dp else 2.dp,
        color = colorBorde(variant)
    )

    // ---------- botón de texto ----------
    @Composable
    fun coloresTexto(variant: ComponentVariant): ButtonColors = when (variant) {
        ComponentVariant.Primary -> ButtonDefaults.textButtonColors(
            contentColor = Theme.colores.primary,
            disabledContentColor = Theme.colores.primary.copy(alpha = 0.50f)
        )

        ComponentVariant.Secondary -> ButtonDefaults.textButtonColors(
            contentColor = Theme.colores.secondary,
            disabledContentColor = Theme.colores.secondary.copy(alpha = 0.50f)
        )

        ComponentVariant.Destructive -> ButtonDefaults.textButtonColors(
            contentColor = Theme.colores.error,
            disabledContentColor = Theme.colores.error.copy(alpha = 0.50f)
        )
    }.copy(containerColor = Color.Transparent)

    // ---------- botón tonal (fondo suave) ----------
    @Composable
    fun coloresTonal(variant: ComponentVariant): ButtonColors = when (variant) {
        ComponentVariant.Primary -> ButtonDefaults.filledTonalButtonColors(
            containerColor = Theme.colores.primaryContainer,
            contentColor = Theme.colores.onPrimaryContainer,
            disabledContainerColor = Theme.colores.primaryContainer.copy(alpha = 0.20f),
            disabledContentColor = Theme.colores.onPrimaryContainer.copy(alpha = 0.50f)
        )

        ComponentVariant.Secondary -> ButtonDefaults.filledTonalButtonColors(
            containerColor = Theme.colores.secondaryContainer,
            contentColor = Theme.colores.onSecondaryContainer,
            disabledContainerColor = Theme.colores.secondaryContainer.copy(alpha = 0.20f),
            disabledContentColor = Theme.colores.onSecondaryContainer.copy(alpha = 0.50f)
        )

        ComponentVariant.Destructive -> ButtonDefaults.filledTonalButtonColors(
            containerColor = Theme.colores.errorContainer,
            contentColor = Theme.colores.onErrorContainer,
            disabledContainerColor = Theme.colores.errorContainer.copy(alpha = 0.20f),
            disabledContentColor = Theme.colores.onErrorContainer.copy(alpha = 0.50f)
        )
    }

    // ---------- botones de ícono ----------
    @Composable
    fun coloresIcono(variant: ComponentVariant): IconButtonColors {
        val contenido = when (variant) {
            ComponentVariant.Primary -> Theme.colores.primary
            ComponentVariant.Secondary -> Theme.colores.secondary
            ComponentVariant.Destructive -> Theme.colores.error
        }
        return IconButtonDefaults.iconButtonColors(
            containerColor = Color.Transparent,
            contentColor = contenido,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = contenido.copy(alpha = 0.38f)
        )
    }

    @Composable
    fun coloresIconoTonal(variant: ComponentVariant): IconButtonColors = when (variant) {
        ComponentVariant.Primary -> IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = Theme.colores.primaryContainer,
            contentColor = Theme.colores.onPrimaryContainer,
            disabledContainerColor = Theme.colores.primaryContainer.copy(alpha = 0.20f),
            disabledContentColor = Theme.colores.onPrimaryContainer.copy(alpha = 0.50f)
        )

        ComponentVariant.Secondary -> IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = Theme.colores.secondaryContainer,
            contentColor = Theme.colores.onSecondaryContainer,
            disabledContainerColor = Theme.colores.secondaryContainer.copy(alpha = 0.20f),
            disabledContentColor = Theme.colores.onSecondaryContainer.copy(alpha = 0.50f)
        )

        ComponentVariant.Destructive -> IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = Theme.colores.errorContainer,
            contentColor = Theme.colores.onErrorContainer,
            disabledContainerColor = Theme.colores.errorContainer.copy(alpha = 0.20f),
            disabledContentColor = Theme.colores.onErrorContainer.copy(alpha = 0.50f)
        )
    }
}
