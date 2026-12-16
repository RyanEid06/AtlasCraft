package com.ryaneid.atlascraft.nativev2.ui

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.R

@Composable
internal fun WidgetArrival(event: Int, onFinished: () -> Unit) {
    val progress = remember(event) { Animatable(0f) }
    LaunchedEffect(event) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled()) {
            progress.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
        }
        onFinished()
    }
    Image(painterResource(R.drawable.atlas_widget_compass), contentDescription = null,
        modifier = Modifier.size(34.dp).graphicsLayer {
            val t = progress.value
            rotationZ = -22f * (1f - t)
            scaleX = 0.72f + t * 0.28f
            scaleY = scaleX
            alpha = (t * 3f).coerceIn(0f, 1f)
        })
}
