package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

internal const val NIAGARA_STUDY_PILOT = "waterfall-niagara"
internal enum class GeographyVisit { REFERENCE, STUDY, LOOKUP }
private const val STUDY_DWELL_MILLIS = 5_000L

@Composable
internal fun NiagaraStudyCredit(enabled: Boolean, save: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val onSave by rememberUpdatedState(save)
    LaunchedEffect(owner, enabled) {
        if (!enabled) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(STUDY_DWELL_MILLIS)
            onSave()
        }
    }
}

@Composable
internal fun NiagaraPilotFacts(modifier: Modifier = Modifier) {
    val browser = LocalUriHandler.current
    var couldNotOpen by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Key facts", style = MaterialTheme.typography.titleLarge)
                for (fact in listOf(
                    "Niagara Falls sits on the Ontario–New York border.",
                    "It has three waterfalls: Horseshoe, American and Bridal Veil.",
                    "Horseshoe Falls is 57 m high, the tallest of the three.",
                    "The Niagara River carries water from Lake Erie to Lake Ontario.",
                )) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("•", color = MaterialTheme.colorScheme.primary)
                        Text(fact, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        OutlinedButton(onClick = {
            couldNotOpen = runCatching {
                browser.openUri("https://www.niagaraparks.com/media/2023/01/2022-23_NP_Study-Guide_EN_FINAL_Pages.pdf#page=5")
            }.isFailure
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )) {
            Text("Niagara Parks source (internet) ↗")
        }
        if (couldNotOpen) Text("No browser could open the source.", style = MaterialTheme.typography.bodySmall)
    }
}
