package com.ryaneid.atlascraft.nativev2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.RelationshipLesson

private enum class LessonStage { READ, CHECK, FEEDBACK }

/** These stand-alone checks do not write XP, mastery, spaced review, or study introductions. */
@Composable
internal fun RelationshipLessonScreen(
    lesson: RelationshipLesson,
    close: () -> Unit,
    openAtlas: () -> Unit,
) {
    var stageName by rememberSaveable(lesson.id, lesson.version) { mutableStateOf(LessonStage.READ.name) }
    var answers by rememberSaveable(lesson.id, lesson.version) {
        mutableStateOf(ArrayList(List(lesson.fields.size) { "" }))
    }
    val stage = LessonStage.valueOf(stageName)
    val scroll = rememberScrollState()
    LaunchedEffect(stage) { scroll.scrollTo(0) }
    BackHandler(onBack = close)
    val fullButton = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = close) { Text("Back to learning paths") }
        Text(lesson.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        when (stage) {
            LessonStage.READ -> {
                Text("Study the relationship", style = MaterialTheme.typography.titleMedium)
                Text(lesson.schematic)
                Text("Worked example", style = MaterialTheme.typography.titleMedium)
                Text(lesson.workedExample)
                Button(onClick = { stageName = LessonStage.CHECK.name }, modifier = fullButton) {
                    Text("Try from memory")
                }
                Text("Sources", style = MaterialTheme.typography.titleSmall)
                lesson.sources.forEach { Text(it.label, style = MaterialTheme.typography.bodySmall) }
                Text("This short check gives feedback. It does not award XP or count toward mastery.",
                    style = MaterialTheme.typography.bodySmall)
            }
            LessonStage.CHECK -> {
                Text("Recall check", style = MaterialTheme.typography.titleMedium)
                Text(lesson.prompt)
                lesson.fields.forEachIndexed { index, field ->
                    OutlinedTextField(
                        value = answers[index],
                        onValueChange = { value ->
                            answers = ArrayList(answers).apply { set(index, value.take(80)) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(field.label) },
                        singleLine = true,
                    )
                }
                Button(
                    enabled = answers.all(String::isNotBlank),
                    onClick = { stageName = LessonStage.FEEDBACK.name },
                    modifier = fullButton,
                ) { Text("Check my answers") }
                OutlinedButton(onClick = { stageName = LessonStage.READ.name }, modifier = fullButton) {
                    Text("Review the example")
                }
            }
            LessonStage.FEEDBACK -> {
                val score = lesson.correctFields(answers)
                Text(
                    if (lesson.passes(answers)) "All parts correct" else "$score of ${lesson.fields.size} parts correct",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(lesson.explanation)
                Button(onClick = close, modifier = fullButton) { Text("Finish lesson") }
                OutlinedButton(
                    onClick = {
                        answers = ArrayList(List(lesson.fields.size) { "" })
                        stageName = LessonStage.READ.name
                    },
                    modifier = fullButton,
                ) { Text("Study and try again") }
                if (lesson.featureId != null || lesson.countryCode != null) {
                    TextButton(onClick = openAtlas) { Text("Explore this in Atlas") }
                }
            }
        }
    }
}
