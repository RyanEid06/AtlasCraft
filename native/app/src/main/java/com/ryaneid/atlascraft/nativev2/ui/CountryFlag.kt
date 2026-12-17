package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import java.util.Locale

@Composable
fun CountryFlag(code: String, modifier: Modifier = Modifier, description: String? = null) {
    val context = LocalContext.current
    val flag = remember(code, context) {
        context.resources.getIdentifier("flag_${code.lowercase(Locale.ROOT)}", "drawable", context.packageName)
    }
    if (flag == 0) {
        androidx.compose.material3.Icon(
            painterResource(com.ryaneid.atlascraft.nativev2.R.drawable.ic_nav_atlas),
            description, modifier,
        )
        return
    }
    Image(
        painter = painterResource(flag),
        contentDescription = description,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}
