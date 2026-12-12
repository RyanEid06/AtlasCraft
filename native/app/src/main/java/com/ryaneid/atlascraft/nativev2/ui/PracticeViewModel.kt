package com.ryaneid.atlascraft.nativev2.ui

import android.os.SystemClock
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ryaneid.atlascraft.nativev2.AtlasApplication
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.PracticeAttemptRow
import com.ryaneid.atlascraft.nativev2.data.PracticeSessionRow
import com.ryaneid.atlascraft.nativev2.data.SavedPracticeSet
import com.ryaneid.atlascraft.nativev2.data.SkillReview
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.PracticeChoice
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.PracticeQuestion
import com.ryaneid.atlascraft.nativev2.domain.RecallOutcome
import com.ryaneid.atlascraft.nativev2.domain.localReviewDay
import com.ryaneid.atlascraft.nativev2.domain.prioritizeReview
import com.ryaneid.atlascraft.nativev2.domain.skillReviewQuestions
import com.ryaneid.atlascraft.nativev2.domain.exposedSkills
import com.ryaneid.atlascraft.nativev2.domain.practicePoints
import com.ryaneid.atlascraft.nativev2.domain.practiceQuestions
import com.ryaneid.atlascraft.nativev2.domain.resolveCountryName
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class PracticeRun(
    val row: PracticeSessionRow,
    val questions: List<PracticeQuestion>,
    val attempts: List<PracticeAttemptRow> = emptyList(),
    val paused: Boolean = false,
) {
    val typeAll get() = row.mode == PracticeMode.TYPE_ALL.name
    val question get() = questions.getOrNull(row.position)
    val feedback get() = attempts.firstOrNull { it.position == row.position }
    val done get() = row.endedAt != null
    val elapsedBeforeCurrentSegment get() = (row.elapsedMs - attempts.sumOf { it.responseMs }).coerceAtLeast(0L)
}

class PracticeViewModel(app: AtlasApplication) : ViewModel() {
    private val dao = app.practice
    private val learning = app.learning
    private val sharing = SharingStarted.WhileSubscribed(5_000)
    val sets = dao.sets().stateIn(viewModelScope, sharing, emptyList())
    val setRecords = dao.setRecords().stateIn(viewModelScope, sharing, emptyList())
    val history = dao.history().stateIn(viewModelScope, sharing, emptyList())
    val skills = dao.skillProgress().stateIn(viewModelScope, sharing, emptyList())
    val reviews = dao.recentReviews().stateIn(viewModelScope, sharing, emptyList())
    val geographyBadges = combine(
        dao.uniqueCorrect(listOf(PracticeMode.FIND_COUNTRY.name, PracticeMode.NAME_HIGHLIGHT.name)),
        dao.uniqueCorrect(listOf(PracticeMode.CAPITAL_MATCH.name, PracticeMode.FIND_CAPITAL.name)),
        dao.uniqueCorrect(listOf(PracticeMode.FLAG_TO_COUNTRY.name, PracticeMode.COUNTRY_TO_FLAG.name, PracticeMode.FLAG_ON_MAP.name)),
    ) { countries, capitals, flags ->
        buildList {
            if (countries >= 25) add("Border Pathfinder")
            if (capitals >= 25) add("Capital Scholar")
            if (flags >= 25) add("Master Vexillologist")
        }
    }.stateIn(viewModelScope, sharing, emptyList())
    val totals: StateFlow<AttemptTotals?> = dao.totals().stateIn(viewModelScope, sharing, null)
    private val _run = MutableStateFlow<PracticeRun?>(null)
    val run = _run.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private var hasRestored = false
    private var stageStarted = 0L
    private var typingStarted = false
    private var pauseAfterWrite = false
    private var tones: ToneGenerator? = null

    fun restore(countries: List<Country>) {
        if (hasRestored || countries.isEmpty()) return
        hasRestored = true
        write {
            dao.resumable()?.let { row ->
                val frozen = restoreQuestions(row.questions, countries)
                val restored = PracticeRun(row, frozen, dao.answers(row.id), paused = true)
                typingStarted = restored.attempts.isNotEmpty() || row.elapsedMs > 0
                _run.value = restored
            }
        }
    }

    fun start(countries: List<Country>, config: PracticeConfig, set: SavedPracticeSet? = null) {
        if (_run.value?.done == false) return
        val generated = practiceQuestions(countries, config, Random.Default)
        startSnapshot(generated, config.mode, config.scopes, set?.id, set?.name)
    }

    fun replay(countries: List<Country>, id: String) {
        if (_run.value?.done == false) {
            _message.value = "End your active round before replaying this one."
            return
        }
        write {
            val row = dao.completed(id) ?: return@write
            createRun(restoreQuestions(row.questions, countries), row.mode, row.scopeKeys, row.setId, row.setName)
        }
    }

    fun startReview(countries: List<Country>) {
        if (_run.value?.done == false) return
        write {
            val progress = dao.skillProgress().first().associate { it.skillId to it.recall }
            val exposed = exposedSkills(learning.introductions().first(), progress.keys)
            val order = prioritizeReview(exposed, progress, localReviewDay(System.currentTimeMillis()))
            val questions = skillReviewQuestions(countries, order, 10, Random.Default)
            if (questions.isEmpty()) {
                _message.value = "Study a country or answer a practice question to start skill review."
                return@write
            }
            createRun(questions, PracticeMode.REVIEW.name, "[]", null, null)
        }
    }

    private fun startSnapshot(
        questions: List<PracticeQuestion>,
        mode: PracticeMode,
        scopes: Set<String>,
        setId: String?,
        setName: String?,
    ) {
        if (questions.isEmpty()) {
            _message.value = "No countries match this practice set."
            return
        }
        write {
            createRun(questions, mode.name, encodeScopes(scopes), setId, setName)
        }
    }

    private suspend fun createRun(
        questions: List<PracticeQuestion>, mode: String, scopes: String, setId: String?, setName: String?,
    ) {
        val row = PracticeSessionRow(
            UUID.randomUUID().toString(), setId, mode, setName, scopes,
            freezeQuestions(questions), questions.size, 0, 0, 0, 0, 0, 0, System.currentTimeMillis(),
        )
        dao.create(row)
        stageStarted = SystemClock.elapsedRealtime()
        typingStarted = false
        _run.value = PracticeRun(row, questions)
        _message.value = null
    }

    fun submit(value: String?, sound: Boolean) {
        val active = _run.value ?: return
        if (active.done || active.paused || active.feedback != null) return
        val question = active.question ?: return
        val attempt = if (active.typeAll) {
            if (value.isNullOrBlank()) return
            if (!typingStarted) {
                typingStarted = true
                stageStarted = SystemClock.elapsedRealtime()
            }
            val match = resolveCountryName(value, active.questions.map { it.target })
            if (match == null) {
                _message.value = "No matching country in this set."
                return
            }
            if (active.attempts.any { it.targetCode == match.code }) {
                _message.value = "${match.name} is already on your list."
                return
            }
            active.questions.first { it.target.code == match.code }
        } else question
        write {
            val correct = active.typeAll || (value != null && attempt.accepts(value))
            val segmentMs = currentSegment(active)
            val responseMs = active.elapsedBeforeCurrentSegment + segmentMs
            val points = practicePoints(correct, active.row.streak, responseMs)
            val streak = if (correct) active.row.streak + 1 else 0
            val position = active.row.position + if (active.typeAll) 1 else 0
            val record = PracticeAttemptRow(
                active.row.id, active.row.position, attempt.target.code, attempt.prompt,
                attempt.answerLabel, value?.let { raw -> attempt.choices.firstOrNull { it.value == raw }?.label ?: raw },
                correct, points, responseMs, System.currentTimeMillis(),
            )
            val review = SkillReview(
                record.sessionId, record.position, attempt.skillId,
                when {
                    value == null -> RecallOutcome.OMITTED
                    correct -> RecallOutcome.CORRECT
                    else -> RecallOutcome.INCORRECT
                },
                active.row.guided, localReviewDay(record.answeredAt),
                record.expected, record.submitted, record.responseMs, record.answeredAt,
            )
            val row = active.row.copy(
                position = position,
                correct = active.row.correct + if (correct) 1 else 0,
                score = active.row.score + points,
                streak = streak,
                bestStreak = maxOf(streak, active.row.bestStreak),
                elapsedMs = active.row.elapsedMs + segmentMs,
                endedAt = if (position >= active.row.total) System.currentTimeMillis() else null,
            )
            if (!dao.recordAnswer(row, record, review)) return@write
            stageStarted = SystemClock.elapsedRealtime()
            _run.value = active.copy(row = row, attempts = active.attempts + record)
            _message.value = null
            if (sound && value != null) {
                runCatching {
                    val player = tones ?: ToneGenerator(AudioManager.STREAM_MUSIC, 35).also { tones = it }
                    player.startTone(if (correct) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK, 150)
                }
            }
        }
    }

    fun next() {
        val active = _run.value ?: return
        if (active.done || active.paused || active.feedback == null) return
        val position = active.row.position + 1
        write {
            val row = active.row.copy(
                position = position,
                endedAt = if (position >= active.row.total) System.currentTimeMillis() else null,
            )
            dao.update(row)
            stageStarted = SystemClock.elapsedRealtime()
            _run.value = active.copy(row = row)
        }
    }

    fun finishTyping() {
        val active = _run.value ?: return
        if (!active.typeAll || active.done) return
        write {
            val now = System.currentTimeMillis()
            val row = active.row.copy(
                elapsedMs = elapsed(active),
                endedAt = now,
            )
            val answered = active.attempts.mapTo(mutableSetOf()) { it.targetCode }
            val omitted = active.questions.filter { it.target.code !in answered }.mapIndexed { index, question ->
                SkillReview(row.id, active.row.position + index, question.skillId, RecallOutcome.OMITTED,
                    row.guided, localReviewDay(now), question.answerLabel, null, 0L, now)
            }
            dao.finishTyping(row, omitted)
            _run.value = active.copy(row = row)
        }
    }

    fun enableTypingHints() {
        val active = _run.value ?: return
        if (!active.typeAll || active.done || active.row.guided) return
        write {
            val row = active.row.copy(guided = true)
            dao.update(row)
            _run.value = active.copy(row = row)
        }
    }

    fun togglePause() {
        val active = _run.value ?: return
        if (active.done || _busy.value) return
        if (active.paused) {
            stageStarted = SystemClock.elapsedRealtime()
            _run.value = active.copy(paused = false)
        } else pause()
    }

    fun pause() {
        if (_busy.value) {
            pauseAfterWrite = true
            return
        }
        val active = _run.value ?: return
        if (active.done || active.paused) return
        val row = active.row.copy(elapsedMs = elapsed(active))
        write {
            dao.update(row)
            _run.value = active.copy(row = row, paused = true)
        }
    }

    fun leaveFinished() {
        if (_run.value?.done == true) _run.value = null
    }

    fun discard() {
        val active = _run.value ?: return
        if (active.done) {
            leaveFinished()
            return
        }
        write {
            dao.discard(active.row.id)
            _run.value = null
        }
    }

    fun retryMisses() {
        val active = _run.value ?: return
        if (!active.done) return
        val correct = active.attempts.filter { it.correct }.mapTo(mutableSetOf()) { it.targetCode }
        val missed = active.questions.filter { it.target.code !in correct }
        if (missed.isNotEmpty()) startSnapshot(missed, PracticeMode.valueOf(active.row.mode),
            decodeScopes(active.row.scopeKeys), active.row.setId, active.row.setName)
    }

    fun playAgain() {
        val active = _run.value ?: return
        if (!active.done) return
        write {
            createRun(active.questions.shuffled(), active.row.mode, active.row.scopeKeys, active.row.setId, active.row.setName)
        }
    }

    fun saveSet(id: String?, name: String, config: PracticeConfig) = write {
        dao.save(SavedPracticeSet(id ?: UUID.randomUUID().toString(), name.trim().take(60),
            config.mode.name, encodeScopes(config.scopes), config.questionCount ?: 0, System.currentTimeMillis()))
    }

    fun duplicate(set: SavedPracticeSet) = write {
        dao.save(set.copy(id = UUID.randomUUID().toString(), name = (set.name + " copy").take(60),
            editedAt = System.currentTimeMillis()))
    }

    fun delete(set: SavedPracticeSet) = write { dao.archive(set.id) }

    fun elapsed(active: PracticeRun) = active.row.elapsedMs + currentSegment(active)

    private fun currentSegment(active: PracticeRun): Long =
        if (active.paused || active.done || active.feedback != null || (active.typeAll && !typingStarted)) 0
        else (SystemClock.elapsedRealtime() - stageStarted).coerceAtLeast(0)

    override fun onCleared() {
        tones?.release()
    }

    private fun write(operation: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                operation()
            } catch (_: android.database.SQLException) {
                _message.value = "AtlasCraft couldn’t save this practice change."
            } catch (_: org.json.JSONException) {
                _message.value = "AtlasCraft couldn’t read the saved practice session."
            } finally {
                _busy.value = false
                if (pauseAfterWrite) {
                    pauseAfterWrite = false
                    pause()
                }
            }
        }
    }
}

internal fun encodeScopes(scopes: Set<String>) = JSONArray(scopes.toList()).toString()

internal fun decodeScopes(encoded: String): Set<String> {
    val list = JSONArray(encoded)
    return (0 until list.length()).mapTo(mutableSetOf()) { list.getString(it) }
}

private fun freezeQuestions(questions: List<PracticeQuestion>): String = JSONArray().apply {
    questions.forEach { question ->
        put(JSONObject().apply {
            put("mode", question.mode.name)
            put("target", question.target.code)
            put("prompt", question.prompt)
            put("answer", question.answer)
            put("label", question.answerLabel)
            put("highlight", question.highlightedCode)
            put("flag", question.flagCode)
            put("skill", question.skillId)
            put("choices", JSONArray().apply {
                question.choices.forEach { choice ->
                    put(JSONObject().put("value", choice.value).put("label", choice.label).put("flag", choice.flagCode))
                }
            })
        })
    }
}.toString()

private fun restoreQuestions(encoded: String, countries: List<Country>): List<PracticeQuestion> {
    val countryByCode = countries.associateBy { it.code }
    val list = JSONArray(encoded)
    return List(list.length()) { index ->
        val entry = list.getJSONObject(index)
        val choices = entry.getJSONArray("choices")
        PracticeQuestion(
            mode = PracticeMode.valueOf(entry.getString("mode")),
            target = countryByCode[entry.getString("target")] ?: throw org.json.JSONException("Missing target country"),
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
        )
    }
}

private fun JSONObject.optionalText(key: String) = if (isNull(key)) null else getString(key)
