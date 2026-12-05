package com.pagoflex.app.core.ui.components.buttons

import androidx.compose.material3.ButtonColors
import com.pagoflex.app.core.ui.styles.EstilosBoton
import android.content.res.Configuration
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pagoflex.app.core.ui.components.model.ComponentSize
import com.pagoflex.app.core.ui.components.model.ComponentVariant
import com.pagoflex.app.core.ui.components.model.buttonSize
import com.pagoflex.app.core.ui.theme.PagoFlexTheme
import androidx.compose.material3.OutlinedButton as MaterialOutlinedButton


@Composable
fun OutlinedButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    enabled: Boolean = true,
    variant: ComponentVariant = ComponentVariant.Primary,
    size: ComponentSize = ComponentSize.Default,
    // colores propios para un botón puntual; si no se pasan, se usan los de EstilosBoton
    colors: ButtonColors = EstilosBoton.coloresContorno(variant),
    content: @Composable RowScope.() -> Unit,
) {
    MaterialOutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.buttonSize(size),
        shape = EstilosBoton.forma,
        colors = colors,
        border = EstilosBoton.bordeContorno(variant, size),
        contentPadding = EstilosBoton.relleno(size),
    ) {
        content()
    }
}

// ----------------- PREVIEWS -----------------

@Preview(
    showBackground = true
)
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun PrimaryOutlinedButtonPreview() {
    PagoFlexTheme {
        Surface {
            OutlinedButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Primary,
                size = ComponentSize.Default,
            ) {
                Text("Botón preview")
            }
        }

    }


}

@Preview(
    showBackground = true
)
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun SecondaryOutlinedButtonPreview() {
    PagoFlexTheme {
        Surface {
            OutlinedButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Secondary,
                size = ComponentSize.Default,
            ) {
                Text("Botón preview")
            }
        }
    }
}

@Preview(
    showBackground = true
)
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun DestructiveOutlinedButtonPreview() {
    PagoFlexTheme {
        Surface {
            OutlinedButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Destructive,
                size = ComponentSize.Default,
            ) {
                Text("Botón preview")
            }
        }
    }
}


@Preview(
    showBackground = true
)
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun PrimaryOutlinedButtonPreviewSmall() {
    PagoFlexTheme {
        Surface {
            OutlinedButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Primary,
                size = ComponentSize.Small,
            ) {
                Text("Botón preview")
            }
        }
    }

}

@Preview(
    showBackground = true
)
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun SecondaryOutlinedButtonPreviewSmall() {
    PagoFlexTheme {
        Surface {
            OutlinedButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Secondary,
                size = ComponentSize.Small,
            ) {
                Text("Botón preview")
            }
        }
    }
}

@Preview(
    showBackground = true
)
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun DestructiveOutlinedButtonPreviewSmall() {
    PagoFlexTheme {
        Surface {
            OutlinedButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Destructive,
                size = ComponentSize.Small,
            ) {
                Text("Botón preview")
            }
        }
    }
}