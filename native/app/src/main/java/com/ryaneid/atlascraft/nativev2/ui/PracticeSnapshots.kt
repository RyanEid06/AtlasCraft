package com.ryaneid.atlascraft.nativev2.ui

import com.ryaneid.atlascraft.nativev2.data.DailyAssignment
import com.ryaneid.atlascraft.nativev2.data.SavedPracticeSet
import com.ryaneid.atlascraft.nativev2.data.encodeQuestionSnapshot
import com.ryaneid.atlascraft.nativev2.data.putNumericFacts
import com.ryaneid.atlascraft.nativev2.data.questionSnapshot
import com.ryaneid.atlascraft.nativev2.data.readNumericFacts
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.MapPoint
import com.ryaneid.atlascraft.nativev2.domain.PracticeChoice
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeDifficulty
import com.ryaneid.atlascraft.nativev2.domain.PracticeFocus
import com.ryaneid.atlascraft.nativev2.domain.PracticeLocation
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.PracticeQuestion
import com.ryaneid.atlascraft.nativev2.domain.SourcedMapGeometry
import com.ryaneid.atlascraft.nativev2.domain.canonicalFeatureId
import com.ryaneid.atlascraft.nativev2.domain.countryLessonSkills
import com.ryaneid.atlascraft.nativev2.domain.ordinaryModes
import com.ryaneid.atlascraft.nativev2.domain.standaloneModes
import org.json.JSONArray
import org.json.JSONObject

internal fun encodeScopes(scopes: Set<String>) = JSONArray(scopes.toList()).toString()

internal fun dailyIntroductionSkills(row: DailyAssignment): List<String> {
    val entries = JSONArray(row.introductionCodes)
    val entry = entries.optJSONObject(row.guidedCount)
    val skills = entry?.optJSONArray("skills")
    val code = entry?.optString("code") ?: entries.optString(row.guidedCount)
    val targetSkills = skills?.let { array -> List(array.length()) { array.getString(it) } }
        ?: if (code.isEmpty()) emptyList() else countryLessonSkills.map { "country.$code.$it" }
    if (code.isEmpty() || targetSkills.isEmpty()) return targetSkills
    // A country card always shows its name, region, flag and capital, even in a single-topic lesson.
    return (targetSkills + listOf("name", "continent", "subregion", "flag", "capital")
        .map { "country.$code.$it" }).distinct()
}

internal fun decodeScopes(encoded: String): Set<String> {
    val list = JSONArray(encoded)
    return (0 until list.length()).mapTo(mutableSetOf()) { list.getString(it) }
}

internal fun savedConfig(set: SavedPracticeSet): PracticeConfig {
    val keys = decodeScopes(set.scopeKeys)
    return PracticeConfig(
        PracticeMode.valueOf(set.mode),
        keys.filterTo(mutableSetOf()) { it.startsWith("c:") || it.startsWith("r:") },
        set.length.takeIf { it > 0 },
        keys.filter { it.startsWith("i:") }.mapTo(mutableSetOf()) { canonicalFeatureId(it.substringAfter(':')) },
        PracticeFocus.entries.firstOrNull { "f:${it.name}" in keys } ?: PracticeFocus.ALL,
        ordinaryModes.filterTo(mutableSetOf()) { "m:${it.name}" in keys && it !in standaloneModes },
        PracticeDifficulty.entries.firstOrNull { "d:${it.name}" in keys } ?: PracticeDifficulty.STANDARD,
        "t:60" in keys,
    )
}

internal fun freezeQuestions(questions: List<PracticeQuestion>): String {
    val json = JSONArray().apply {
        questions.forEach { question ->
            put(JSONObject().apply {
                put("mode", question.mode.name)
                put("target", question.target?.code)
                put("prompt", question.prompt)
                put("answer", question.answer)
                put("label", question.answerLabel)
                put("highlight", question.highlightedCode)
                put("flag", question.flagCode)
                put("skill", question.skillId)
                put("studyPeer", question.studyPeerCode)
                put("tolerance", question.tolerance)
                putNumericFacts(question.numericFacts)
                if (question.guessLimit > 1) put("guessLimit", question.guessLimit)
                put("clues", JSONArray(question.clues))
                put("locations", JSONArray().apply {
                    question.locations.forEach { location ->
                        val (anchor, frame, path) = location.shape
                        put(JSONArray(listOf(location.value, location.label, anchor.x, anchor.y,
                            frame.x, frame.y, frame.width, frame.height, path)).apply {
                            location.shape.sourcedGeometry?.let { put(it.key) }
                        })
                    }
                })
                put("choices", JSONArray().apply {
                    question.choices.forEach { choice ->
                        put(JSONObject().put("value", choice.value).put("label", choice.label).put("flag", choice.flagCode))
                    }
                })
            })
        }
    }.toString()
    return encodeQuestionSnapshot(json)
}

internal fun restoreQuestions(encoded: String, countries: List<Country>): List<PracticeQuestion> {
    val countryByCode = countries.associateBy { it.code }
    val list = questionSnapshot(encoded)
    return List(list.length()) { index ->
        val entry = list.getJSONObject(index)
        val choices = entry.getJSONArray("choices")
        PracticeQuestion(
            mode = PracticeMode.valueOf(entry.getString("mode")),
            target = entry.optionalText("target")?.let { code ->
                countryByCode[code] ?: throw org.json.JSONException("Missing target country")
            },
            prompt = entry.getString("prompt"),
            choices = List(choices.length()) {
                val choice = choices.getJSONObject(it)
                PracticeChoice(choice.getString("value"), choice.getString("label"), choice.optionalText("flag"))
            },
            answer = entry.getString("answer"),
            answerLabel = entry.getString("label"),
            highlightedCode = entry.optionalText("highlight"),
            flagCode = entry.optionalText("flag"),
            skillId = entry.getString("skill"),
            clues = entry.optJSONArray("clues")?.let { clues -> List(clues.length()) { clues.getString(it) } }.orEmpty(),
            tolerance = entry.optDouble("tolerance").takeIf(Double::isFinite),
            numericFacts = entry.readNumericFacts(),
            guessLimit = entry.optInt("guessLimit", 1).coerceIn(1, 5),
            studyPeerCode = entry.optionalText("studyPeer") ?: if (entry.getString("mode") == PracticeMode.HIGHER_LOWER.name) {
                val prompt = entry.getString("prompt")
                countries.singleOrNull { prompt.endsWith(" than " + it.name + "'s?") }?.code
            } else null,
            locations = entry.optJSONArray("locations")?.let { locations ->
                List(locations.length()) { index ->
                    val row = locations.getJSONArray(index)
                    PracticeLocation(row.getString(0), row.getString(1), GeographyShape(
                        MapPoint(row.getDouble(2).toFloat(), row.getDouble(3).toFloat()),
                        MapFrame(row.getDouble(4).toFloat(), row.getDouble(5).toFloat(),
                            row.getDouble(6).toFloat(), row.getDouble(7).toFloat()), row.getString(8),
                        sourcedGeometry = SourcedMapGeometry.fromKey(row.optString(9)),
                    ))
                }
            }.orEmpty(),
        )
    }
}

private fun JSONObject.optionalText(key: String) = if (isNull(key)) null else getString(key)
