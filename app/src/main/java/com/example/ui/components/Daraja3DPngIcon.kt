package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Renders a real transparent 3D matte-clay PNG icon from `res/drawable-nodpi/`
 * without any heavy solid background square so the artwork shines cleanly on both
 * Light (Pearl-Mint) and Dark (Obsidian-Emerald) frosted cards.
 */
@Composable
fun Daraja3DPngIcon(
    @DrawableRes resId: Int,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    contentDescription: String? = null
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
