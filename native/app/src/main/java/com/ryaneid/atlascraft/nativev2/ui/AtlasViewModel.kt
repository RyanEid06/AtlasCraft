package com.ryaneid.atlascraft.nativev2.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ryaneid.atlascraft.nativev2.AtlasApplication
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.CapitalAttempt
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.data.GeographyData
import com.ryaneid.atlascraft.nativev2.data.SkillIntroduction
import com.ryaneid.atlascraft.nativev2.data.ThemeChoice
import com.ryaneid.atlascraft.nativev2.domain.CapitalQuestion
import com.ryaneid.atlascraft.nativev2.domain.AtlasGeometry
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.capitalQuestion
import com.ryaneid.atlascraft.nativev2.widget.scheduleReminder
import java.io.IOException
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CatalogState(val countries: List<Country> = emptyList(), val failed: Boolean = false)
data class MapContent(val geometry: AtlasGeometry? = null, val failed: Boolean = false)
data class GeographyContent(val data: GeographyData? = null, val failed: Boolean = false)

data class CapitalRound(
    val id: String,
    val question: CapitalQuestion,
    val submitted: String? = null,
    val saving: Boolean = false,
)

class AtlasViewModel(private val app: AtlasApplication) : ViewModel() {
    private val _catalog = MutableStateFlow(CatalogState())
    val catalog = _catalog.asStateFlow()
    private val _map = MutableStateFlow(MapContent())
    val map = _map.asStateFlow()
    private val _geography = MutableStateFlow(GeographyContent())
    val geography = _geography.asStateFlow()
    private var loadingGeography = false
    val camera = AtlasMapState()
    private var loadingMap = false
    private val _round = MutableStateFlow<CapitalRound?>(null)
    val round = _round.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val sharing = SharingStarted.WhileSubscribed(5_000)
    val backup get() = app.backup
    val profile = app.preferences.profile.stateIn(viewModelScope, sharing, ProfilePreferences())
    val introductions: StateFlow<List<String>?> = app.learning.introductions().stateIn(viewModelScope, sharing, null)
    val totals: StateFlow<AttemptTotals?> = app.learning.totals().stateIn(viewModelScope, sharing, null)

    init {
        loadCatalog()
        viewModelScope.launch {
            if (!app.backup.recover()) _error.value = "Backup preferences are waiting to be restored."
        }
    }

    fun loadGeography() {
        if (loadingGeography || _geography.value.data != null) return
        loadingGeography = true
        viewModelScope.launch {
            _geography.value = GeographyContent()
            try {
                _geography.value = GeographyContent(withContext(Dispatchers.IO) { app.geography.load() })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                _geography.value = GeographyContent(failed = true)
            } catch (_: org.json.JSONException) {
                _geography.value = GeographyContent(failed = true)
            } finally {
                loadingGeography = false
            }
        }
    }

    fun loadMap() {
        if (loadingMap || _map.value.geometry != null) return
        loadingMap = true
        viewModelScope.launch {
            _map.value = MapContent()
            try {
                _map.value = MapContent(geometry = withContext(Dispatchers.IO) { app.maps.load() })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _map.value = MapContent(failed = true)
            } finally {
                loadingMap = false
            }
        }
    }

    fun loadCatalog() {
        viewModelScope.launch {
            _catalog.value = CatalogState()
            try {
                _catalog.value = CatalogState(countries = withContext(Dispatchers.IO) { app.catalog.load() })
            } catch (_: IOException) {
                _catalog.value = CatalogState(failed = true)
            } catch (_: org.json.JSONException) {
                _catalog.value = CatalogState(failed = true)
            }
        }
    }

    fun introduce(country: Country, skill: String = "capital") = persist {
        app.learning.introduce(SkillIntroduction("country.${country.code}.$skill", System.currentTimeMillis()))
    }

    fun markStudied(skills: Set<String>) = persist {
        val now = System.currentTimeMillis()
        app.practice.introduceSkills(skills.map { SkillIntroduction(it, now) })
    }

    fun rename(name: String) = persist { app.preferences.rename(name) }
    fun setTheme(choice: ThemeChoice) = persist { app.preferences.setTheme(choice) }
    fun setQuizSound(enabled: Boolean) = persist { app.preferences.setQuizSound(enabled) }
    fun setAutoAdvance(enabled: Boolean) = persist { app.preferences.setAutoAdvance(enabled) }
    fun setDailyGoal(goal: Int) = persist { app.preferences.setDailyGoal(goal) }
    fun setDailyFocus(focus: com.ryaneid.atlascraft.nativev2.domain.DailyFocus) = persist { app.preferences.setDailyFocus(focus) }
    fun setReminder(minute: Int?) = persist {
        app.preferences.setReminder(minute)
        scheduleReminder(app, minute)
    }

    fun nextCapital() {
        if (_round.value?.saving == true) return
        val countries = _catalog.value.countries
        val previous = _round.value?.question?.country
        val target = countries.filter { it != previous }.randomOrNull() ?: return
        _round.value = CapitalRound(UUID.randomUUID().toString(), capitalQuestion(countries, target, Random.Default))
    }

    fun answerCapital(choice: String) {
        val round = _round.value ?: return
        if (round.saving || round.submitted != null || choice !in round.question.options) return
        _round.value = round.copy(saving = true)
        persist(onFailure = { _round.value = round }) {
            val expected = round.question.country.capital
            app.learning.record(
                CapitalAttempt(round.id, round.question.country.capitalSkill, choice, expected,
                    choice == expected, System.currentTimeMillis()),
            )
            _round.value = round.copy(submitted = choice)
        }
    }

    fun dismissError() { _error.value = null }

    private fun persist(onFailure: () -> Unit = {}, operation: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operation()
            } catch (_: android.database.SQLException) {
                onFailure()
                _error.value = "AtlasCraft couldn’t save this change. Try again."
            } catch (_: IOException) {
                onFailure()
                _error.value = "AtlasCraft couldn’t save this change. Try again."
            }
        }
    }
}
