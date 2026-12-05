package com.pagoflex.app.core.ui.components.buttons

import com.pagoflex.app.core.ui.styles.EstilosBoton
import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pagoflex.app.R
import com.pagoflex.app.core.ui.components.model.ComponentSize
import com.pagoflex.app.core.ui.components.model.ComponentVariant
import com.pagoflex.app.core.ui.theme.IconButtonShape
import com.pagoflex.app.core.ui.theme.PagoFlexTheme
import com.pagoflex.app.core.ui.theme.Theme
import androidx.compose.material3.IconButton as MaterialIconButton


@Composable
fun TonalIconButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    enabled: Boolean = true,
    variant: ComponentVariant = ComponentVariant.Primary,
    size: ComponentSize = ComponentSize.Default,
    @DrawableRes iconRes: Int,
    description: String? = null
) {

    MaterialIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = if (size == ComponentSize.Small) {
            modifier
                .height(Theme.dimens.componentsHeightSmall)
                .width(Theme.dimens.componentsHeightSmall)
        } else {
            modifier
        },
        shape = IconButtonShape,
        colors = EstilosBoton.coloresIconoTonal(variant),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description
        )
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
private fun PrimaryTonalIconButtonPreview() {
    PagoFlexTheme {
        Surface {
            TonalIconButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Primary,
                size = ComponentSize.Default,
                iconRes = R.drawable.ic_home,
            )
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
private fun SecondaryTonalIconButtonPreview() {
    PagoFlexTheme {
        Surface {
            TonalIconButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Secondary,
                size = ComponentSize.Default,
                iconRes = R.drawable.ic_home,
            )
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
private fun DestructiveTonalIconButtonPreview() {
    PagoFlexTheme {
        Surface {
            TonalIconButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Destructive,
                size = ComponentSize.Default,
                iconRes = R.drawable.ic_home,
            )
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
private fun PrimaryTonalIconButtonPreviewSmall() {
    PagoFlexTheme {
        Surface {
            TonalIconButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Primary,
                size = ComponentSize.Small,
                iconRes = R.drawable.ic_home,
            )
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
private fun SecondaryTonalIconButtonPreviewSmall() {
    PagoFlexTheme {
        Surface {
            TonalIconButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Secondary,
                size = ComponentSize.Small,
                iconRes = R.drawable.ic_home,
            )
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
private fun DestructiveTonalIconButtonPreviewSmall() {
    PagoFlexTheme {
        Surface {
            TonalIconButton(
                modifier = Modifier.padding(16.dp),
                onClick = {},
                enabled = true,
                variant = ComponentVariant.Destructive,
                size = ComponentSize.Small,
                iconRes = R.drawable.ic_home,
            )
        }
    }
}
