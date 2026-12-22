package com.ryaneid.atlascraft.nativev2.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun FeaturedPlacesScreen(
    countryName: String,
    shortlist: LandmarkShortlist?,
    heritage: List<GeographyFeature>,
    open: (CountryLandmark) -> Unit,
    openHeritage: (String) -> Unit,
    retry: (() -> Unit)? = null,
) {
    val items = shortlist?.landmarks.orEmpty()
    val featuredIds = items.flatMapTo(HashSet()) { it.aliases + it.id }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(countryName, style = MaterialTheme.typography.titleLarge)
            when {
                shortlist == null && retry == null -> Text("Loading offline places.")
                shortlist == null -> TextButton(onClick = { retry?.invoke() }) { Text("Retry places") }
                items.isEmpty() -> Text("No sourced highlights in this edition.")
                else -> {
                    Text(if (items.size == 1) "1 place" else "${items.size} places", style = MaterialTheme.typography.labelLarge)
                    if (!shortlist.curated) Text("Selected from reviewed Atlas locations and UNESCO records.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(items, key = { "featured-${it.id}" }) { landmark ->
            Card(onClick = { open(landmark) }, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(landmark.name, style = MaterialTheme.typography.titleMedium)
                    val format = when {
                        landmark.photo != null -> "Photo"
                        landmark.presentation == LandmarkPresentation.AUTHORED_3D -> "3D expedition"
                        landmark.presentation == LandmarkPresentation.MAP -> "Atlas location"
                        else -> "Site facts"
                    }
                    Text(format, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(landmark.description, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        val additional = heritage.filterNot { it.id in featuredIds }
        if (additional.isNotEmpty()) {
            item { Text("More World Heritage sites", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleMedium) }
            items(additional, key = { "heritage-${it.id}" }) { site ->
                TextButton(onClick = { openHeritage(site.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(site.name) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LandmarkStory(landmark: CountryLandmark, modifier: Modifier = Modifier, showLocation: Boolean = false) {
    val context = LocalContext.current.applicationContext
    val media = landmark.photo
    val photo by produceState<ImageBitmap?>(null, media?.asset) {
        value = if (media == null) null else withContext(Dispatchers.IO) {
            try {
                context.assets.open(media.asset).use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            } catch (_: java.io.IOException) {
                null
            }
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (media != null) {
            photo?.let { image ->
                Image(image, contentDescription = media.alt, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().aspectRatio(image.width.toFloat() / image.height))
            }
            Text("Photo: ${media.author} · ${media.license}", style = MaterialTheme.typography.bodySmall)
            if (media.changes.isNotBlank()) Text(media.changes, style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoryReferenceButton("Photo source", media.sourceUrl)
                StoryReferenceButton("Photo license", media.licenseUrl)
            }
        }
        Text(landmark.description)
        if (showLocation) Text(String.format(java.util.Locale.ROOT, "%+.4f°, %+.4f°",
            landmark.latitude, landmark.longitude), style = MaterialTheme.typography.bodySmall)
        StoryReferenceButton(landmark.sourceName, landmark.sourceUrl)
    }
}
@Composable
private fun StoryReferenceButton(label: String, url: String) {
    val uri = LocalUriHandler.current
    OutlinedButton(
        onClick = { runCatching { uri.openUri(url) } },
        modifier = Modifier.heightIn(min = 48.dp),
    ) { Text(label) }
}
