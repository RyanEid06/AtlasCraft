package com.ryaneid.atlascraft.nativev2.ui

import android.os.SystemClock
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.ViewModel
import com.ryaneid.atlascraft.nativev2.domain.PracticeEligibility
import androidx.lifecycle.viewModelScope
import com.ryaneid.atlascraft.nativev2.AtlasApplication
import com.ryaneid.atlascraft.nativev2.data.encodeQuestionSnapshot
import com.ryaneid.atlascraft.nativev2.data.isFeaturedPuzzleSnapshot
import com.ryaneid.atlascraft.nativev2.data.questionSnapshot
import com.ryaneid.atlascraft.nativev2.data.putNumericFacts
import com.ryaneid.atlascraft.nativev2.data.readNumericFacts
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.DailyAssignment
import com.ryaneid.atlascraft.nativev2.data.PracticeAttemptRow
import com.ryaneid.atlascraft.nativev2.data.PracticeSessionRow
import com.ryaneid.atlascraft.nativev2.data.SavedPracticeSet
import com.ryaneid.atlascraft.nativev2.domain.capitalPairResults
import com.ryaneid.atlascraft.nativev2.domain.StarterPractice
import com.ryaneid.atlascraft.nativev2.data.SkillReview
import com.ryaneid.atlascraft.nativev2.data.SkillIntroduction
import com.ryaneid.atlascraft.nativev2.domain.ActivityTime
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.adjustDifficulty
import com.ryaneid.atlascraft.nativev2.domain.mistakes
import com.ryaneid.atlascraft.nativev2.domain.confusions
import com.ryaneid.atlascraft.nativev2.domain.weaknessOrder
import com.ryaneid.atlascraft.nativev2.domain.practiceQuestion
import com.ryaneid.atlascraft.nativev2.domain.practiceMapScope
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.DailyFocus
import com.ryaneid.atlascraft.nativev2.domain.PracticeChoice
import com.ryaneid.atlascraft.nativev2.domain.PracticeAnswerKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeDifficulty
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import com.ryaneid.atlascraft.nativev2.domain.PracticeFocus
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.PracticeQuestion
import com.ryaneid.atlascraft.nativev2.domain.PracticeReference
import com.ryaneid.atlascraft.nativev2.domain.RecallOutcome
import com.ryaneid.atlascraft.nativev2.domain.localReviewDay
import com.ryaneid.atlascraft.nativev2.domain.prioritizeReview
import com.ryaneid.atlascraft.nativev2.domain.skillReviewQuestions
import com.ryaneid.atlascraft.nativev2.domain.exposedSkills
import com.ryaneid.atlascraft.nativev2.domain.dailyContent
import com.ryaneid.atlascraft.nativev2.domain.countryLessonSkills
import com.ryaneid.atlascraft.nativev2.domain.canonicalSkillId
import com.ryaneid.atlascraft.nativev2.domain.canonicalFeatureId
import com.ryaneid.atlascraft.nativev2.domain.practicePoints
import com.ryaneid.atlascraft.nativev2.domain.practiceQuestions
import com.ryaneid.atlascraft.nativev2.domain.ordinaryModes
import com.ryaneid.atlascraft.nativev2.domain.standaloneModes
import com.ryaneid.atlascraft.nativev2.domain.resolveCountryName
import com.ryaneid.atlascraft.nativev2.domain.referenceModes
import com.ryaneid.atlascraft.nativev2.domain.physicalModes
import com.ryaneid.atlascraft.nativev2.domain.physicalQuestions
import com.ryaneid.atlascraft.nativev2.domain.PracticeLocation
import com.ryaneid.atlascraft.nativev2.domain.GeographyShape
import com.ryaneid.atlascraft.nativev2.domain.MapFrame
import com.ryaneid.atlascraft.nativev2.domain.MapPoint
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.ryaneid.atlascraft.nativev2.domain.MapPuzzlePick
import com.ryaneid.atlascraft.nativev2.domain.classifyMapPuzzlePick

data class PracticeRun(
    val row: PracticeSessionRow,
    val questions: List<PracticeQuestion>,
    val attempts: List<PracticeAttemptRow> = emptyList(),
    val paused: Boolean = false,
) {
    val typeAllCapitals get() = row.mode == PracticeMode.TYPE_ALL_CAPITALS.name
    val typeAll get() = row.mode == PracticeMode.TYPE_ALL.name || typeAllCapitals
    val timed get() = row.mode == PracticeMode.TIMED.name
    val survival get() = row.mode == PracticeMode.SURVIVAL.name
    val daily get() = DailyKind.entries.any { it.mode.name == row.mode }
    val question get() = questions.getOrNull(row.position)
    val wrongPuzzleGuesses get() = row.puzzleWrongGuesses.split(',').filter(String::isNotBlank)
    val feedback get() = attempts.firstOrNull { it.position == row.position }
    val done get() = row.endedAt != null
    val elapsedBeforeCurrentSegment get() = (row.elapsedMs - attempts.sumOf { it.responseMs }).coerceAtLeast(0L)

    fun missed(): List<PracticeQuestion> {
        val correct = attempts.filter { it.correct }
        return if (typeAll) {
            val found = correct.mapTo(mutableSetOf()) { it.targetCode }
            questions.filter { it.subjectId !in found }
        } else {
            val completed = correct.mapTo(mutableSetOf()) { it.position }
            questions.filterIndexed { index, _ -> index !in completed }
        }
    }
}

internal const val timedRoundLimitMs = 60_000L

internal fun roundClockSeconds(elapsed: Long, timed: Boolean): Long =
    if (timed) ((timedRoundLimitMs - elapsed).coerceAtLeast(0L) + 999L) / 1000L
    else elapsed.coerceAtLeast(0L) / 1000L

internal fun nextClockTick(elapsed: Long, timed: Boolean): Long {
    val next = 1000L - (elapsed.coerceAtLeast(0L) % 1000L)
    return if (timed) minOf(next, timedRoundLimitMs - elapsed).coerceAtLeast(1L) else next
}

internal data class BlockedRoundRecovery(val id: String, val title: String, val facts: List<String>)

class PracticeViewModel(private val app: AtlasApplication) : ViewModel() {
    private val dao = app.practice
    private val learning = app.learning
    private val sharing = SharingStarted.WhileSubscribed(5_000)
    val sets = dao.sets().stateIn(viewModelScope, sharing, emptyList())
    val setRecords = dao.setRecords().stateIn(viewModelScope, sharing, emptyList())

    fun historyForSet(setId: String) = dao.historyForSet(setId)
    val history = dao.history().stateIn(viewModelScope, sharing, emptyList())
    val pausedRounds = dao.pausedRounds().stateIn(viewModelScope, sharing, emptyList())
    private val canonicalProgress = dao.skillProgress().map { rows ->
        rows.groupBy { canonicalSkillId(it.skillId) }.map { (id, aliased) ->
            (aliased.firstOrNull { it.skillId == id } ?: aliased.minBy { it.recall.intervalStep }).copy(skillId = id)
        }
    }
    val skills = canonicalProgress.stateIn(viewModelScope, sharing, emptyList())
    val insights = dao.studyEvidence(25_000)
    val reviews = dao.recentReviews().stateIn(viewModelScope, sharing, emptyList())
    val assignments = dao.assignments().stateIn(viewModelScope, sharing, emptyList())
    val rewards = dao.rewards().stateIn(viewModelScope, sharing, emptyList())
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
    private val _blockedRound = MutableStateFlow<BlockedRoundRecovery?>(null)
    internal val blockedRound = _blockedRound.asStateFlow()
    private val _preset = MutableStateFlow<PracticeConfig?>(null)
    val preset = _preset.asStateFlow()

    fun configure(config: PracticeConfig) {
        if (_run.value?.done == true) leaveFinished()
        _preset.value = config
    }

    internal fun configureStarter(starter: StarterPractice) = write {
        val features = if (starter.needsFeatures) practiceFeatures() else emptyList()
        val config = starter.config(features)
        if (config == null) _message.value = "This collection has no eligible items."
        else {
            _message.value = null
            configure(config)
        }
    }

    fun consumePreset() { _preset.value = null }
    private var hasRestored = false
    private var stageStarted = 0L
    private var typingStarted = false
    private var pauseAfterWrite = false
    private var tones: ToneGenerator? = null

    suspend fun restore(countries: List<Country>) {
        if (countries.isEmpty()) return
        while (!hasRestored) {
            busy.first { !it }
            if (hasRestored) return
            if (tryWrite {
                dao.resumable()?.let { row ->
                    val assignment = if (DailyKind.entries.any { it.mode.name == row.mode }) dao.assignmentForSession(row.id) else null
                    if (assignment != null && assignment.day < ActivityTime.now().day) dao.update(row.copy(shelved = true))
                    else restoreRun(row, countries)
                }
                hasRestored = true
            }) return
        }
    }

    private suspend fun restoreRun(row: PracticeSessionRow, countries: List<Country>, playing: Boolean = false) {
        val frozen = withContext(Dispatchers.Default) { restoreQuestions(row.questions, countries) }
        val attempted = dao.answers(row.id)
        val answered = attempted.mapTo(hashSetOf()) { it.targetCode }
        val remaining = if (row.mode in setOf(PracticeMode.TYPE_ALL.name, PracticeMode.TYPE_ALL_CAPITALS.name)) {
            frozen.filterNot { it.subjectId in answered }
        } else frozen.drop(row.position)
        val studied = studiedFacts()
        if (remaining.any { !studied.allows(it) }) {
            dao.update(row.copy(shelved = true))
            val ordinary = DailyKind.entries.none { it.mode.name == row.mode }
            val facts = if (ordinary) remaining.asSequence().mapNotNull(studied::missingFacts)
                .flatten().distinct().take(12).toList() else emptyList()
            _blockedRound.value = if (facts.isEmpty()) null else BlockedRoundRecovery(
                row.id, row.setName ?: PracticeMode.valueOf(row.mode).title, facts,
            )
            _message.value = "This saved round is still here. Study its topics before resuming."
            return
        }
        if (_blockedRound.value?.id == row.id) {
            _blockedRound.value = null
            _message.value = null
        }
        val restored = PracticeRun(row, frozen, attempted, paused = !playing)
        typingStarted = restored.attempts.isNotEmpty() || row.elapsedMs > 0
        if (playing) stageStarted = SystemClock.elapsedRealtime()
        _run.value = restored
    }

    fun resumeStored(
        countries: List<Country>, id: String, playImmediately: Boolean = false, onStarted: () -> Unit = {},
    ) {
        if (_run.value?.done == false) return
        write {
            val row = dao.resume(id) ?: return@write
            restoreRun(row, countries, playing = playImmediately)
            if (_run.value?.row?.id == row.id) onStarted()
        }
    }

    fun shelve() {
        val run = _run.value?.takeUnless { it.done } ?: return
        val elapsed = elapsed(run)
        write {
            dao.update(run.row.copy(elapsedMs = elapsed, shelved = true))
            _run.value = null
            _message.value = null
        }
    }

    suspend fun shelvePastDaily(today: Long) {
        busy.first { !it }
        val run = _run.value?.takeIf { it.daily && !it.done } ?: return
        if (dao.assignmentForSession(run.row.id)?.day?.let { it < today } == true &&
            _run.value?.row?.id == run.row.id) shelve()
    }

    fun reloadAfterBackup(countries: List<Country>) {
        _run.value = null
        _message.value = null
        hasRestored = false
        viewModelScope.launch { restore(countries) }
    }

    fun start(countries: List<Country>, config: PracticeConfig, set: SavedPracticeSet? = null) {
        if (_run.value?.done == false) return
        write {
            val questions = generate(countries, config, Random.Default)
            if (questions.isEmpty()) {
                _message.value = "Study the topics for this round first, or choose a different mode."
                return@write
            }
            val mode = when {
                config.oneMinute && config.mode !in standaloneModes -> PracticeMode.TIMED
                config.additionalModes.isEmpty() -> config.mode
                else -> PracticeMode.MIXED_EXAM
            }
            val scopes = practiceMapScope(config.scopes, countries, config.countryCodes)
            createRun(questions, mode.name, encodeScopes(scopes), set?.id, set?.name)
        }
    }

    suspend fun previewCount(countries: List<Country>, config: PracticeConfig): Int =
        generate(countries, config, Random(0)).size

    internal suspend fun previewEligibility(countries: List<Country>, config: PracticeConfig): PracticeEligibility {
        val studied = studiedFacts()
        val ready = generate(countries, config, Random(0), studied).size
        val raw = generate(countries, config.copy(questionCount = null), Random(0), null)
        val total = (config.questionCount?.let { raw.size.coerceAtMost(it) } ?: raw.size).coerceAtLeast(ready)
        val next = if (ready >= total) emptyList() else raw.asSequence()
            .mapNotNull(studied::missingFacts)
            .filter { it.isNotEmpty() }
            .minWithOrNull(compareBy<Set<String>> { it.size }.thenBy { it.sorted().joinToString("|") })
            ?.sorted().orEmpty()
        return PracticeEligibility(ready, total, next)
    }

    suspend fun practiceFeatures() = withContext(Dispatchers.IO) { app.geography.load().features }

    private suspend fun studiedFacts() = StudiedFacts(learning.introductions().first())

    private suspend fun generate(countries: List<Country>, config: PracticeConfig, random: Random): List<PracticeQuestion> =
        generate(countries, config, random, studiedFacts())

    private suspend fun generate(
        countries: List<Country>, config: PracticeConfig, random: Random, studied: StudiedFacts?,
    ): List<PracticeQuestion> {
        val eligible = focusedSkills(config.focus)
        val modes = listOf(config.mode) + config.additionalModes.filter { it != config.mode && it !in standaloneModes }
        val mixPhysical = config.mode == PracticeMode.MIXED_EXAM && modes.size == 1 &&
            config.focus == PracticeFocus.ALL && config.scopes.isEmpty() && config.countryCodes.isEmpty()
        val reference = if (mixPhysical || modes.any { it in referenceModes || it in physicalModes }) withContext(Dispatchers.IO) {
            val data = app.geography.load()
            val outlines = if (PracticeMode.SILHOUETTE in modes) {
                app.maps.load().scene(emptySet()).countries.filter { it.polygon != null }.mapTo(mutableSetOf()) { it.code }
            } else emptySet()
            PracticeReference(data.countries, outlines, data.year, data.features, hasBundledWdi = true)
        } else PracticeReference()
        return withContext(Dispatchers.Default) {
            val banks = modes.map { mode ->
                val selected = config.copy(mode = mode)
                if (mode in physicalModes) physicalQuestions(reference.features, selected, random,
                    countries = countries, eligibleSkills = eligible, studied = studied)
                else practiceQuestions(countries, selected, random, reference, eligibleSkills = eligible, studied = studied)
                    .map { question ->
                        if (modes.size > 1 && mode == PracticeMode.TYPE_ALL_CAPITALS) {
                            question.target?.let { question.copy(prompt = "Name a capital of ${it.name}.") } ?: question
                        } else question
                    }
            }
            if (modes.size == 1) {
                val questions = banks.single()
                if (!mixPhysical || questions.size < 3) return@withContext questions
                val physical = physicalQuestions(reference.features,
                    PracticeConfig(PracticeMode.IDENTIFY_FEATURE, questionCount = (questions.size / 3).coerceAtMost(15)), random, studied = studied)
                return@withContext (questions.dropLast(physical.size) + physical).shuffled(random)
            }
            val interleaved = buildList {
                repeat(banks.maxOf { it.size }) { position ->
                    banks.forEach { bank -> bank.getOrNull(position)?.let(::add) }
                }
            }.distinctBy { it.skillId }
            val distinctSubjects = interleaved.distinctBy { it.subjectId }
            val selectedSkills = distinctSubjects.mapTo(mutableSetOf()) { it.skillId }
            val limit = config.questionCount ?: interleaved.size
            (distinctSubjects + interleaved.filterNot { it.skillId in selectedSkills }).take(limit)
        }
    }

    private suspend fun focusedSkills(focus: PracticeFocus): Set<String>? {
        if (focus == PracticeFocus.ALL) return null
        val today = ActivityTime.now()
        val ids = if (focus == PracticeFocus.RECENT) {
            val cutoff = today.instant - 7 * 86_400_000L
            learning.introductionsSince(cutoff).first() + dao.practicedSince(cutoff)
        } else {
            canonicalProgress.first().filter {
                when (focus) {
                    PracticeFocus.DUE -> (it.recall.dueDay ?: Long.MAX_VALUE) <= today.day
                    PracticeFocus.INCORRECT -> it.recall.incorrect > 0
                    PracticeFocus.HARD -> it.recall.correct + it.recall.incorrect >= 2 && it.recall.difficulty >= 0.6
                    PracticeFocus.MASTERED -> it.recall.intervalStep >= 4 && (it.recall.dueDay ?: Long.MAX_VALUE) > today.day
                    else -> false
                }
            }.map { it.skillId }
        }
        return exposedSkills(ids, emptySet())
    }

    fun replay(countries: List<Country>, id: String) {
        if (_run.value?.done == false) {
            _message.value = "End your active round before replaying this one."
            return
        }
        write {
            val row = dao.completed(id) ?: return@write
            val mode = if (DailyKind.entries.any { it.mode.name == row.mode }) PracticeMode.DAILY_REPLAY.name else row.mode
            createRun(restoreQuestions(row.questions, countries), mode, row.scopeKeys, row.setId, row.setName)
        }
    }

    fun startFocusedLearning(countries: List<Country>, codes: Set<String>, exactSkill: String? = null,
        weakness: Boolean = false, limit: Int = 8, difficulty: PracticeDifficulty = PracticeDifficulty.STANDARD,
        contrast: Boolean = false,
    ) {
        if (_run.value?.done == false) return
        write {
            val progress = canonicalProgress.first().associate { it.skillId to it.recall }
            val evidence = if (weakness) insights.first() else emptyList()
            val today = localReviewDay(System.currentTimeMillis())
            val seed = Random(today xor codes.sorted().joinToString().hashCode().toLong())
            val eligible = countries.filter { it.code in codes }
            val focused = when {
                exactSkill != null -> listOf(exactSkill)
                weakness -> weaknessOrder(mistakes(evidence), confusions(countries, evidence), progress, today)
                    .filter { id -> id.startsWith("feature.") && codes.size == countries.size ||
                        id.startsWith("country.") && id.substringAfter('.').substringBefore('.') in codes }
                else -> eligible.map { "country.${it.code}.location" }
            }
            val studied = studiedFacts()
            val source = reviewReference(focused.toSet())
            val questions = withContext(Dispatchers.Default) {
                if (contrast && eligible.size == 2) return@withContext eligible.map { target ->
                    val standard = practiceQuestion(countries, PracticeConfig(PracticeMode.CAPITAL_MATCH), target, seed)
                    val pairOptions = eligible.map { PracticeChoice(it.code, it.capital) }
                    if (pairOptions.map { it.label }.distinct().size == 2) standard.copy(choices = pairOptions.shuffled(seed))
                    else standard
                }.filter(studied::allows)
                focused.flatMap { id ->
                    val country = eligible.firstOrNull { it.code == id.substringAfter('.').substringBefore('.') }
                    val stage = progress[id]
                    val convert = difficulty == PracticeDifficulty.ADVANCED || (stage?.intervalStep ?: -1) >= 1
                    if (country != null && id.endsWith(".capital") && convert) {
                        listOf(practiceQuestion(countries, PracticeConfig(PracticeMode.TYPE_ALL_CAPITALS), country, seed)
                            .copy(prompt = "Name a capital of ${country.name}."))
                    } else skillReviewQuestions(countries, listOf(id), 1, seed, source,
                        recallChallenges = if (convert) setOf(id) else emptySet(), studied = studied)
                }.filter(studied::allows).take(limit.coerceIn(1, 12)).map { it.adjustDifficulty(difficulty, seed) }
            }
            if (questions.isEmpty()) {
                _message.value = "No studied questions are available here yet. Study a place or open a guided lesson first."
                return@write
            }
            createRun(questions, PracticeMode.REVIEW.name, "[]", null, null)
        }
    }

    fun startReview(countries: List<Country>) {
        if (_run.value?.done == false) return
        write {
            val progress = canonicalProgress.first().associate { it.skillId to it.recall }
            val introductions = learning.introductions().first()
            val studied = StudiedFacts(introductions)
            val exposed = exposedSkills(introductions, progress.keys).filterTo(mutableSetOf()) { it in studied }
            val order = prioritizeReview(exposed, progress, localReviewDay(System.currentTimeMillis()))
            val questions = withContext(Dispatchers.Default) {
                skillReviewQuestions(countries, order, 10, Random.Default, reviewReference(exposed), studied = studied)
            }
            if (questions.isEmpty()) {
                _message.value = "Study a country or feature to start skill review."
                return@write
            }
            createRun(questions, PracticeMode.REVIEW.name, "[]", null, null)
        }
    }

    private suspend fun reviewReference(exposed: Set<String>, includeCurriculum: Boolean = false): PracticeReference {
        val needed = includeCurriculum || exposed.any { it.startsWith("feature.") || it.substringAfterLast('.') in
            setOf("neighbors", "areaComparison", "population", "populationComparison", "populationRanking",
                "areaRanking", "densityRanking", "silhouette", "capitalMatching") }
        if (!needed) return PracticeReference()
        val data = withContext(Dispatchers.IO) { app.geography.load() }
        val outlines = if (exposed.any { it.endsWith(".silhouette") }) withContext(Dispatchers.IO) {
            app.maps.load().scene(emptySet()).countries.filter { it.polygon != null }.mapTo(mutableSetOf()) { it.code }
        } else emptySet()
        return PracticeReference(data.countries, outlines, data.year, data.features, hasBundledWdi = true)
    }

    suspend fun prepareDaily(kind: DailyKind, goal: Int, countries: List<Country>, focus: DailyFocus) {
        if (countries.isEmpty()) return
        busy.first { !it }
        write {
            _message.value = null
            val time = ActivityTime.now()
            val day = maxOf(time.day, dao.latestActivityDay() ?: time.day)
            val existing = dao.assignment(day, kind)
            val introductions = learning.introductions().first()
            val studied = StudiedFacts(introductions)
            if (existing != null && (kind == DailyKind.LESSON || existing.sessionId != null || existing.endedAt != null ||
                    (kind != DailyKind.PUZZLE || isFeaturedPuzzleSnapshot(existing.questions)) &&
                    restoreQuestions(existing.questions, countries).all(studied::allows))) return@write
            val progress = canonicalProgress.first().associate { it.skillId to it.recall }
            val exposed = exposedSkills(introductions, progress.keys).filterTo(mutableSetOf()) { it in studied }
            val reference = reviewReference(exposed, kind == DailyKind.LESSON && focus !in
                setOf(DailyFocus.COUNTRIES, DailyFocus.FLAGS, DailyFocus.CAPITALS))
            val previous = if (kind == DailyKind.LESSON) null else dao.previousAssignment(day, kind)
            val content = withContext(Dispatchers.Default) {
                val previousSkills = previous?.let { last ->
                    restoreQuestions(last.questions, countries).mapTo(mutableSetOf()) { it.skillId }
                }.orEmpty()
                dailyContent(kind, day, goal, countries, exposed, progress, reference, previousSkills, focus)
            }
            if (content.questions.isEmpty() || kind == DailyKind.EXTRAS && content.questions.size < 3) {
                _message.value = when (kind) {
                    DailyKind.EXTRAS -> "Study three geography skills to unlock today's three optional challenges."
                    DailyKind.PUZZLE -> "Study a country on the map to unlock today's puzzle."
                    DailyKind.LESSON -> "There are no eligible skills in this focus. Choose a different focus in Preferences."
                }
                return@write
            }
            val targetCount = if (kind == DailyKind.LESSON) goal else content.questions.size
            val assignment = DailyAssignment(day, kind, time.zone, targetCount,
                JSONArray().apply {
                    content.introductions.forEach { country ->
                        put(JSONObject().put("code", country.code).put("name", country.name).put("capital", country.capital)
                            .put("continent", country.continent).put("subregion", country.subregion)
                            .put("detail", content.questions.firstOrNull { it.skillId == "country.${country.code}.population" }?.answerLabel)
                            .put("skills", JSONArray(content.newSkills.filter { it.startsWith("country.${country.code}.") })))
                    }
                    content.featureIntroductions.forEach { feature ->
                        val skills = content.newSkills.filter { it.startsWith("feature.${feature.id}.") }
                        put(JSONObject().put("feature", feature.id).put("name", feature.name).put("category", feature.category)
                            .put("region", feature.region).put("fact", feature.fact)
                            .put("detail", content.questions.firstOrNull { it.skillId in skills }?.answerLabel)
                            .put("skills", JSONArray(skills)))
                    }
                }.toString(), freezeQuestions(content.questions))
            if (existing == null) dao.createAssignment(assignment)
            else dao.replaceUnstartedAssignment(existing, assignment)
        }
    }

    fun advanceDaily(row: DailyAssignment) = write {
        val now = System.currentTimeMillis()
        val studied = dailyIntroductionSkills(row).map { SkillIntroduction(it, now) }
        if (studied.isEmpty()) return@write
        dao.advanceLesson(row, row.guidedCount, studied)
    }

    fun startDaily(row: DailyAssignment, countries: List<Country>, onStarted: () -> Unit) {
        if (_run.value?.done == false) return
        write {
            val questions = restoreQuestions(row.questions, countries)
            val studied = studiedFacts()
            if (questions.isEmpty() || questions.any { !studied.allows(it) }) {
                _message.value = "Study the material before starting this round."
                return@write
            }
            val session = newSession(questions, row.kind.mode.name, "[]", null, null)
            if (dao.startAssignment(row, session)) {
                activate(session, questions)
                onStarted()
            }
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
        val studied = studiedFacts()
        val ready = questions.filter(studied::allows)
        if (ready.isEmpty()) {
            _message.value = "Study this round's material first. Your past scores and saved sets are still here."
            return
        }
        val row = newSession(ready, mode, scopes, setId, setName)
        dao.create(row)
        activate(row, ready)
    }

    private fun newSession(
        questions: List<PracticeQuestion>, mode: String, scopes: String, setId: String?, setName: String?,
    ) = PracticeSessionRow(
        UUID.randomUUID().toString(), setId, mode, setName, scopes,
        freezeQuestions(questions), questions.size, 0, 0, 0, 0, 0, 0, System.currentTimeMillis(),
    )

    private fun activate(row: PracticeSessionRow, questions: List<PracticeQuestion>) {
        stageStarted = SystemClock.elapsedRealtime()
        typingStarted = false
        _run.value = PracticeRun(row, questions)
        _message.value = null
    }

    fun submit(value: String?, sound: Boolean, alternateMapInput: Boolean = false) {
        val active = _run.value ?: return
        if (active.done || active.paused || active.feedback != null) return
        if (active.timed && elapsed(active) >= timedRoundLimitMs) {
            expireTimedRound()
            return
        }
        val question = active.question ?: return
        val attempt = if (active.typeAll) {
            if (value.isNullOrBlank()) return
            if (!typingStarted) {
                typingStarted = true
                stageStarted = SystemClock.elapsedRealtime()
            }
            val typed = if (active.typeAllCapitals) active.questions.firstOrNull { it.accepts(value) }
            else resolveCountryName(value, active.questions.mapNotNull { it.target })?.let { match ->
                active.questions.first { it.subjectId == match.code }
            }
            if (typed == null) {
                _message.value = if (active.typeAllCapitals) "No matching capital in this set." else "No matching country in this set."
                return
            }
            if (active.attempts.any { it.targetCode == typed.subjectId }) {
                _message.value = "${typed.answerLabel} is already on your list."
                return
            }
            typed
        } else question
        write {
            val time = ActivityTime.now()
            val correct = active.typeAll || (value != null && attempt.accepts(value))
            val segmentMs = currentSegment(active)
            val responseMs = active.elapsedBeforeCurrentSegment + segmentMs
            var wrongPuzzleGuesses = active.row.puzzleWrongGuesses
            if (attempt.guessLimit > 1 && value != null) {
                val wrong = active.wrongPuzzleGuesses
                when (classifyMapPuzzlePick(wrong, value, correct, attempt.guessLimit)) {
                    MapPuzzlePick.IGNORED -> return@write
                    MapPuzzlePick.SOLVED -> Unit
                    MapPuzzlePick.TRY_AGAIN, MapPuzzlePick.FAILED -> {
                        wrongPuzzleGuesses = (wrong + value).joinToString(",")
                        if (wrong.size + 1 < attempt.guessLimit) {
                            val updated = active.row.copy(puzzleWrongGuesses = wrongPuzzleGuesses,
                                elapsedMs = active.row.elapsedMs + segmentMs)
                            dao.update(updated)
                            stageStarted = SystemClock.elapsedRealtime()
                            _run.value = active.copy(row = updated)
                            return@write
                        }
                    }
                }
            }
            val replay = active.row.mode == PracticeMode.DAILY_REPLAY.name
            val points = if (replay) 0 else practicePoints(correct, active.row.streak, responseMs)
            val streak = if (correct) active.row.streak + 1 else 0
            val position = active.row.position + if (active.typeAll) 1 else 0
            val record = PracticeAttemptRow(
                active.row.id, active.row.position, attempt.subjectId, attempt.prompt,
                attempt.answerLabel, value?.let { raw ->
                    raw.split('|', limit = 12).joinToString(" → ") { token ->
                        attempt.choices.firstOrNull { it.value == token }?.label ?: token.trim().take(160)
                    }.take(600)
                },
                correct, points, responseMs, time.instant,
            )
            val review = SkillReview(
                record.sessionId, record.position, attempt.skillId,
                when {
                    value == null -> RecallOutcome.OMITTED
                    correct -> RecallOutcome.CORRECT
                    else -> RecallOutcome.INCORRECT
                },
                active.row.guided || alternateMapInput, time.day,
                record.expected, record.submitted, record.responseMs, record.answeredAt, attempt.mode.name,
            )
            val row = active.row.copy(
                position = position,
                correct = active.row.correct + if (correct) 1 else 0,
                score = active.row.score + points,
                streak = streak,
                bestStreak = maxOf(streak, active.row.bestStreak),
                elapsedMs = active.row.elapsedMs + segmentMs,
                puzzleWrongGuesses = wrongPuzzleGuesses,
                endedAt = if (position >= active.row.total || (active.survival && !correct)) time.instant else null,
            )
            val pairs = if (replay || active.row.guided) emptyList() else
                attempt.capitalPairResults(value).mapIndexed { index, pair ->
                    // Negative review positions separate individual matches from question-level attempts.
                    review.copy(position = -1 - 3 * record.position - index, skillId = pair.skillId,
                        outcome = if (pair.correct) RecallOutcome.CORRECT else RecallOutcome.INCORRECT,
                        expected = pair.expected, submitted = pair.submitted)
                }
            if (!dao.recordAnswer(row, record, review.takeUnless { replay }, time, pairs)) return@write
            stageStarted = SystemClock.elapsedRealtime()
            _run.value = active.copy(row = finishedRow(row), attempts = active.attempts + record)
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
            val time = ActivityTime.now()
            val row = active.row.copy(
                position = position,
                endedAt = if (position >= active.row.total) time.instant else null,
                guided = false,
            )
            if (row.endedAt != null) dao.completeRound(row, time) else dao.update(row)
            stageStarted = SystemClock.elapsedRealtime()
            _run.value = active.copy(row = finishedRow(row))
        }
    }

    fun finishTyping() {
        val active = _run.value ?: return
        if (!active.typeAll || active.done) return
        write {
            val time = ActivityTime.now()
            val row = active.row.copy(
                elapsedMs = elapsed(active),
                endedAt = time.instant,
            )
            val answered = active.attempts.mapTo(mutableSetOf()) { it.targetCode }
            val omitted = active.questions.filter { it.subjectId !in answered }.mapIndexed { index, question ->
                SkillReview(row.id, active.row.position + index, question.skillId, RecallOutcome.OMITTED,
                    row.guided, time.day, question.answerLabel, null, 0L, time.instant)
            }
            dao.finishTyping(row, omitted, time)
            _run.value = active.copy(row = finishedRow(row))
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

    fun enableQuestionHint() {
        val active = _run.value ?: return
        val question = active.question ?: return
        if (active.done || active.row.guided || active.feedback != null ||
            (question.clues.isEmpty() && question.mode.answerKind != PracticeAnswerKind.MAP)) return
        write {
            val row = active.row.copy(guided = true)
            dao.update(row)
            _run.value = active.copy(row = row)
        }
    }

    fun expireTimedRound() {
        val active = _run.value ?: return
        if (!active.timed || active.done || active.paused || elapsed(active) < timedRoundLimitMs) return
        write {
            val time = ActivityTime.now()
            val row = active.row.copy(elapsedMs = timedRoundLimitMs, endedAt = time.instant)
            dao.completeRound(row, time)
            _run.value = active.copy(row = finishedRow(row))
        }
    }

    fun togglePause() {
        val active = _run.value ?: return
        if (active.done || _busy.value) return
        if (active.paused) resumePlaying() else pause()
    }

    /** Intent-based resume must never toggle an already-playing round back to pause. */
    fun resumePlaying(): Boolean {
        val active = _run.value ?: return false
        if (active.done || _busy.value) return false
        if (active.paused) {
            stageStarted = SystemClock.elapsedRealtime()
            _run.value = active.copy(paused = false)
        }
        return true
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
            dao.discard(active.row.id, System.currentTimeMillis())
            _run.value = null
        }
    }

    fun retryMisses() {
        val active = _run.value ?: return
        if (!active.done) return
        val missed = active.missed()
        val mode = if (active.daily) PracticeMode.REVIEW else PracticeMode.valueOf(active.row.mode)
        if (missed.isNotEmpty()) startSnapshot(missed, mode,
            decodeScopes(active.row.scopeKeys), active.row.setId, active.row.setName)
    }

    fun playAgain() {
        val active = _run.value ?: return
        if (!active.done) return
        write {
            val mode = if (active.daily) PracticeMode.DAILY_REPLAY.name else active.row.mode
            createRun(active.questions.shuffled(), mode, active.row.scopeKeys, active.row.setId, active.row.setName)
        }
    }

    fun saveSet(id: String?, name: String, config: PracticeConfig) = write {
        val keys = config.scopes + config.countryCodes.map { "i:$it" } +
            config.additionalModes.map { "m:${it.name}" } +
            listOfNotNull(config.focus.takeUnless { it == PracticeFocus.ALL }?.let { "f:${it.name}" },
                config.difficulty.takeUnless { it == PracticeDifficulty.STANDARD }?.let { "d:${it.name}" },
                "t:60".takeIf { config.oneMinute })
        dao.save(SavedPracticeSet(id ?: UUID.randomUUID().toString(), name.trim().take(60),
            config.mode.name, encodeScopes(keys), config.questionCount ?: 0, System.currentTimeMillis()))
    }

    fun duplicate(set: SavedPracticeSet) = write {
        dao.save(set.copy(id = UUID.randomUUID().toString(), name = (set.name + " copy").take(60),
            editedAt = System.currentTimeMillis()))
    }

    fun delete(set: SavedPracticeSet) = write { dao.archive(set.id) }

    fun elapsed(active: PracticeRun) = active.row.elapsedMs + currentSegment(active)

    private suspend fun finishedRow(row: PracticeSessionRow): PracticeSessionRow =
        if (row.endedAt == null) row else dao.session(row.id) ?: row

    private fun currentSegment(active: PracticeRun): Long =
        if (active.paused || active.done || active.feedback != null || (active.typeAll && !typingStarted)) 0
        else (SystemClock.elapsedRealtime() - stageStarted).coerceAtLeast(0)

    override fun onCleared() {
        tones?.release()
    }

    private fun write(operation: suspend () -> Unit) {
        tryWrite(operation)
    }

    private fun tryWrite(operation: suspend () -> Unit): Boolean {
        if (_busy.value) return false
        _busy.value = true
        viewModelScope.launch {
            try {
                operation()
            } catch (_: android.database.SQLException) {
                _message.value = "AtlasCraft couldn’t save this practice change."
            } catch (_: org.json.JSONException) {
                _message.value = "AtlasCraft couldn’t read the saved practice session."
            } catch (_: java.io.IOException) {
                _message.value = "AtlasCraft couldn’t open the bundled practice data."
            } finally {
                _busy.value = false
                if (pauseAfterWrite) {
                    pauseAfterWrite = false
                    pause()
                }
            }
        }
        return true
    }
}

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
                            frame.x, frame.y, frame.width, frame.height, path)))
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
                    ))
                }
            }.orEmpty(),
        )
    }
}

private fun JSONObject.optionalText(key: String) = if (isNull(key)) null else getString(key)
