package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.AccessibleMapAnswer
import com.ryaneid.atlascraft.nativev2.domain.normalize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccessibleMapChoiceSheet(
    prompt: String,
    answers: List<AccessibleMapAnswer>,
    tried: Set<String>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onChoose: (String) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf("") }
    val visible = remember(answers, filter) {
        val key = normalize(filter)
        answers.filter { key.isEmpty() || normalize(it.label).contains(key) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Choose a map position", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Text(prompt)
            Text("Positions use the map's west and north edges. Search by region, not country name.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(filter, { filter = it.take(80) }, Modifier.fillMaxWidth(),
                label = { Text("Search map positions") }, singleLine = true)
            LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (visible.isEmpty()) item { Text("No matching positions.") }
                items(visible, key = { it.code }) { answer ->
                    val used = answer.code in tried
                    OutlinedButton(enabled = !busy && !used, onClick = { onChoose(answer.code) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(if (used) "${answer.label} Already tried." else answer.label)
                    }
                }
            }
        }
    }
}
