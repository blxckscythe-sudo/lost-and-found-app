/**
 * Header: Composable that reconstructs the launcher icon's artwork from its adaptive-icon layers.
 * Composites the background/foreground vector layers directly since painterResource can't load the <adaptive-icon> XML itself.
 * Used as an in-app logo on the Start and Sign In screens.
 */

package com.example.lostandfound.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.lostandfound.R

/** The launcher icon's artwork (magnifying glass + location pin over a teal-to-blue gradient),
 *  reused in-app as a prominent logo on the Start and Sign In screens. Composited from the
 *  adaptive icon's two layers directly, since [painterResource] can't load the `<adaptive-icon>`
 *  XML (`R.mipmap.ic_launcher`) itself — only the plain `<vector>` layers it wraps. */
@Composable
fun AppLogo(modifier: Modifier = Modifier, size: Dp = 112.dp) {
    Box(modifier = modifier.size(size).clip(CircleShape)) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}
