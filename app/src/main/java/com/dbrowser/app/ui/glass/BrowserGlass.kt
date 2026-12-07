package com.dbrowser.app.ui.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.rentalx.playa.ui.components.backdrop.Backdrop
import com.rentalx.playa.ui.components.backdrop.drawBackdrop
import com.rentalx.playa.ui.components.backdrop.effects.blur
import com.rentalx.playa.ui.components.backdrop.effects.colorControls
import com.rentalx.playa.ui.components.backdrop.effects.lens
import com.rentalx.playa.ui.components.backdrop.highlight.Highlight
import com.rentalx.playa.ui.components.backdrop.shadow.Shadow

/**
 * Browser-chrome-only material. Website pixels are sampled as the backdrop;
 * page content itself is never decorated or recolored.
 */
fun Modifier.browserGlass(
    backdrop: Backdrop,
    enabled: Boolean,
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Color,
    outline: Color,
    backdropScale: Float = 0.33f
): Modifier {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return background(tint.copy(alpha = 0.96f), shape)
            .border(1.dp, outline, shape)
    }

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 1.42f)
            blur(9.dp.toPx() * backdropScale)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = 24.dp.toPx() * backdropScale,
                    refractionAmount = 22.dp.toPx() * backdropScale,
                    depthEffect = true,
                    chromaticAberration = true
                )
            }
        },
        highlight = { Highlight.Default },
        shadow = { Shadow.Default },
        onDrawSurface = { drawRect(tint.copy(alpha = 0.42f)) },
        backdropScale = backdropScale.coerceIn(0.12f, 0.5f)
    ).border(1.dp, outline, shape)
}
