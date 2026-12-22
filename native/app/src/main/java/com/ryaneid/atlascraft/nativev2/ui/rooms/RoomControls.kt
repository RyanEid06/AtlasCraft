package com.ryaneid.atlascraft.nativev2.ui.rooms

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun RoomBanner(art: Int, title: String, subtitle: String) {
    val c = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.large, color = c.primaryContainer, contentColor = c.onPrimaryContainer,
        border = BorderStroke(1.dp, c.outlineVariant)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 116.dp)) {
            Image(painterResource(art), null, Modifier.align(Alignment.CenterEnd)
                .padding(end = 12.dp).size(104.dp).alpha(.20f))
            Column(Modifier.align(Alignment.CenterStart).padding(start = 16.dp, end = 54.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
internal fun RoomRow(title: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            Text("\u203A", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleMedium)
        }
    }
}


@Composable
internal fun SubjectPracticeMenu(room: PracticeRoomSpec, open: (PracticeMode) -> Unit, learn: () -> Unit) {
    room.surface {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RoomBanner(room.art, room.title, room.description)
            room.modes.forEach { mode -> RoomRow(room.modeLabel(mode)) { open(mode) } }
            OutlinedButton(onClick = learn, modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) {
                Text("Back to learning")
            }
        }
    }
}
