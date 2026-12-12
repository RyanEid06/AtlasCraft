package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.data.PracticeHistoryRow
import com.ryaneid.atlascraft.nativev2.data.ThemeChoice
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode

private enum class Destination(val label: String, val symbol: String) {
    Home("Home", "⌂"),
    Atlas("Atlas", "◎"),
    Practice("Practice", "◆"),
    Progress("Progress", "▥"),
    Profile("Profile", "●"),
}

private fun NavHostController.visit(destination: Destination) {
    navigate(destination.name) {
        popUpTo(Destination.Home.name) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AtlasScreen(model: AtlasViewModel, practice: PracticeViewModel) {
    val profile by model.profile.collectAsStateWithLifecycle()
    val catalog by model.catalog.collectAsStateWithLifecycle()
    val map by model.map.collectAsStateWithLifecycle()
    val studied by model.introductions.collectAsStateWithLifecycle()
    val totals by model.totals.collectAsStateWithLifecycle()
    val practiceTotals by practice.totals.collectAsStateWithLifecycle()
    val history by practice.history.collectAsStateWithLifecycle()
    val geographyBadges by practice.geographyBadges.collectAsStateWithLifecycle()
    val run by practice.run.collectAsStateWithLifecycle()
    val practiceBusy by practice.busy.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(error) {
        error?.let { snackbar.showSnackbar(it); model.dismissError() }
    }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    LaunchedEffect(catalog.countries) { practice.restore(catalog.countries) }
    LaunchedEffect(route) { if (route != Destination.Practice.name) practice.pause() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { practice.pause() }
    val fullMap = route == "atlas-map"
    val active = if (route == "country/{code}" || route == "flashcards" || fullMap) Destination.Atlas
        else Destination.entries.firstOrNull { it.name == route } ?: Destination.Home

    AtlasTheme(profile.theme) {
        BoxWithConstraints {
            val wide = maxWidth >= 720.dp
            Scaffold(
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (!wide && !fullMap) NavigationBar {
                        Destination.entries.forEach { destination ->
                            NavigationBarItem(
                                selected = active == destination,
                                onClick = { if (active != destination || route == "country/{code}") nav.visit(destination) },
                                icon = { Text(destination.symbol) },
                                label = { Text(destination.label) },
                            )
                        }
                    }
                },
            ) { insets ->
                Row(Modifier.fillMaxSize().padding(insets)) {
                    if (wide && !fullMap) NavigationRail {
                        Destination.entries.forEach { destination ->
                            NavigationRailItem(
                                selected = active == destination,
                                onClick = { if (active != destination || route == "country/{code}") nav.visit(destination) },
                                icon = { Text(destination.symbol) },
                                label = { Text(destination.label) },
                            )
                        }
                    }
                    NavHost(nav, startDestination = Destination.Home.name, modifier = Modifier.weight(1f)) {
                        composable(Destination.Home.name) {
                            Page {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Image(painterResource(R.drawable.ic_atlas), contentDescription = null, Modifier.size(42.dp))
                                    Heading("AtlasCraft")
                                }
                                Text("Hello, ${profile.name}", style = MaterialTheme.typography.titleLarge)
                                if (catalog.countries.isNotEmpty()) {
                                    StudyCard {
                                        Text("Explore the world", style = MaterialTheme.typography.titleLarge)
                                        Text("${catalog.countries.size} countries to study")
                                        Button(onClick = { nav.visit(Destination.Atlas) }) { Text("Open Atlas") }
                                    }
                                    StudyCard {
                                        Text("Capital practice", style = MaterialTheme.typography.titleLarge)
                                        Button(onClick = { nav.visit(Destination.Practice) }) { Text("Start practice") }
                                    }
                                } else CatalogStatus(catalog, model::loadCatalog)
                            }
                        }
                        composable(Destination.Atlas.name) {
                            LaunchedEffect(Unit) { model.loadMap() }
                            val openCountry: (Country) -> Unit = {
                                model.camera.selected = it.code
                                nav.navigate("country/${it.code}")
                            }
                            val studiedCountries = remember(studied) {
                                studied.orEmpty().mapTo(mutableSetOf()) { it.substringAfter('.').substringBefore('.') }
                            }
                            if (wide) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) {
                                    AtlasMapPanel(
                                        map, catalog.countries, model.camera, model::loadMap, openCountry,
                                        toggleFullScreen = { nav.navigate("atlas-map") },
                                        modifier = Modifier.weight(1.3f).padding(vertical = 16.dp, horizontal = 12.dp),
                                    )
                                    AtlasDirectory(catalog, studiedCountries, model::loadCatalog, openCountry, Modifier.weight(1f),
                                        model.camera.scope, onFlashcards = { nav.navigate("flashcards") })
                                }
                            } else {
                                AtlasDirectory(catalog, studiedCountries, model::loadCatalog, openCountry, scope = model.camera.scope,
                                    onFlashcards = { nav.navigate("flashcards") }) {
                                    AtlasMapPanel(
                                        map, catalog.countries, model.camera, model::loadMap, openCountry,
                                        toggleFullScreen = { nav.navigate("atlas-map") },
                                    )
                                }
                            }
                        }
                        composable("flashcards") {
                            Flashcards(catalog.countries, model.camera.scope, studied.orEmpty(), model::introduce) {
                                nav.popBackStack()
                            }
                        }
                        composable("atlas-map") {
                            LaunchedEffect(Unit) { model.loadMap() }
                            AtlasMapPanel(
                                map, catalog.countries, model.camera, model::loadMap,
                                openDetails = { nav.navigate("country/${it.code}") },
                                toggleFullScreen = { nav.popBackStack() },
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                fullScreen = true,
                            )
                        }
                        composable("country/{code}") { detail ->
                            val country = catalog.countries.firstOrNull { it.code == detail.arguments?.getString("code") }
                            Page {
                                TextButton(onClick = { nav.popBackStack() }) { Text("Back to Atlas") }
                                if (country == null) CatalogStatus(catalog, model::loadCatalog) else {
                                    Heading(country.name)
                                    CountryFlag(country.code, Modifier.size(144.dp, 90.dp), description = "Flag of ${country.name}")
                                    Text("${country.subregion} · ${country.continent}")
                                    StudyCard {
                                        Text("Capital", style = MaterialTheme.typography.titleMedium)
                                        Text(country.capital, style = MaterialTheme.typography.titleLarge)
                                        val introductions = studied
                                        when {
                                            introductions == null -> Text("Opening progress…")
                                            country.capitalSkill in introductions -> Text("Capital studied")
                                            else -> Button(onClick = { model.introduce(country) }) { Text("Mark capital studied") }
                                        }
                                    }
                                    if (country.fact.isNotBlank()) Text(country.fact)
                                }
                            }
                        }
                        composable(Destination.Practice.name) {
                            LegacyPracticeScreen(catalog.countries, map, model::loadMap, practice, profile)
                        }
                        composable(Destination.Progress.name) {
                            val merged = totals?.let { legacy -> practiceTotals?.let { newer ->
                                AttemptTotals(legacy.total + newer.total, legacy.correct + newer.correct)
                            } }
                            val badges = buildList {
                                if (history.isNotEmpty()) add("First Voyage")
                                if (history.any { round ->
                                    decodeScopes(round.scopeKeys).map { it.substringAfter(':').substringBefore('|') }
                                        .distinct().size >= 2
                                }) add("Cross-Continental")
                                if (history.any { it.bestStreak >= 10 }) add("Unbroken Compass")
                                if (history.any { it.total >= 10 && it.correct == it.total }) add("Precision Cartographer")
                                addAll(geographyBadges)
                                if (studied.orEmpty().map { it.substringBeforeLast('.') }.distinct().size >= 20) add("Field Researcher")
                            }
                            Progress(studied?.count { it.endsWith(".capital") }, merged, history, badges,
                                canReplay = catalog.countries.isNotEmpty() && !practiceBusy && run?.done != false,
                                replay = { id ->
                                    practice.replay(catalog.countries, id)
                                    nav.visit(Destination.Practice)
                                },
                            )
                        }
                        composable(Destination.Profile.name) {
                            Profile(profile, model::rename, model::setTheme, model::setQuizSound, model::setAutoAdvance)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AtlasDirectory(
    catalog: CatalogState,
    studiedCountries: Set<String>,
    retry: () -> Unit,
    select: (Country) -> Unit,
    modifier: Modifier = Modifier,
    scope: String = "",
    onFlashcards: () -> Unit,
    map: (@Composable () -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var hideNames by rememberSaveable { mutableStateOf(false) }
    var hideFlags by rememberSaveable { mutableStateOf(false) }
    val results = remember(catalog.countries, query, scope) {
        catalog.countries.filter { it.inScope(scope) && it.matches(query) }
    }
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Heading("Atlas")
                map?.invoke()
                TextButton(onClick = onFlashcards) { Text("Flashcards") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = hideNames, onClick = { hideNames = !hideNames }, label = { Text("Hide names") })
                    FilterChip(selected = hideFlags, onClick = { hideFlags = !hideFlags }, label = { Text("Hide flags") })
                }
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth(),
                    label = { Text("Search countries, capitals or regions") }, singleLine = true,
                )
                if (catalog.countries.isEmpty()) CatalogStatus(catalog, retry)
                else Text(if (results.isEmpty()) "No matches" else "${results.size} countries")
            }
        }
        items(results, key = { it.code }) { country ->
            Card(
                onClick = { select(country) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!hideFlags) CountryFlag(country.code, Modifier.size(32.dp, 24.dp))
                        Text(if (hideNames) "Reveal country" else country.name, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(country.subregion, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (country.code in studiedCountries) Text("Studied", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun CapitalPractice(round: CapitalRound?, answer: (String) -> Unit, next: () -> Unit) {
    StudyCard {
        Text("Capitals", style = MaterialTheme.typography.titleLarge)
        if (round == null) {
            Button(onClick = next) { Text("Practice capitals") }
        } else {
            val country = round.question.country
            Text("What is the capital of ${country.name}?", style = MaterialTheme.typography.titleMedium)
            round.question.options.forEach { option ->
                if (round.submitted == null) {
                    TextButton(
                        onClick = { answer(option) }, enabled = !round.saving,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(option) }
                }
            }
            round.submitted?.let { submitted ->
                Text(if (submitted == country.capital) "Correct!" else "You chose $submitted.")
                Text("${country.capital} is the capital of ${country.name}.")
                Button(onClick = next) { Text("Next question") }
            }
        }
    }
}

@Composable
private fun Progress(
    studiedCount: Int?, totals: AttemptTotals?, history: List<PracticeHistoryRow>, badges: List<String>,
    canReplay: Boolean, replay: (String) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Heading("Progress") }
        item {
            StudyCard {
                if (studiedCount == null || totals == null) {
                    Text("Opening progress…")
                } else {
                    Text("Capitals studied: $studiedCount")
                    Text("Answers: ${totals.total}")
                    Text("Correct: ${totals.correct}")
                }
            }
        }
        item {
            StudyCard {
                Text("Badges", style = MaterialTheme.typography.titleMedium)
                if (badges.isEmpty()) Text("Complete a practice round to earn your first badge.")
                badges.forEach { Text(it) }
            }
        }
        item { Text("Round history", style = MaterialTheme.typography.titleLarge) }
        if (history.isEmpty()) item { Text("Completed rounds appear here.") }
        items(history, key = { it.id }) { round ->
            StudyCard {
                val mode = PracticeMode.valueOf(round.mode).title
                Text(round.setName ?: mode, style = MaterialTheme.typography.titleMedium)
                if (round.setName != null) Text(mode)
                Text("${round.correct} / ${round.total} correct · ${round.score} points")
                TextButton(onClick = { replay(round.id) }, enabled = canReplay) { Text("Replay round") }
            }
        }
    }
}

@Composable
private fun Profile(
    profile: ProfilePreferences, save: (String) -> Unit, setTheme: (ThemeChoice) -> Unit,
    setQuizSound: (Boolean) -> Unit, setAutoAdvance: (Boolean) -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    Page {
        Heading("Profile")
        StudyCard {
            OutlinedTextField(
                value = draft ?: profile.name, onValueChange = { if (it.length <= 32) draft = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Display name") }, singleLine = true,
            )
            Button(onClick = { draft?.let(save) }, enabled = draft != null && draft != profile.name) { Text("Save name") }
        }
        StudyCard {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            ThemeChoice.entries.forEach { theme ->
                FilterChip(selected = profile.theme == theme, onClick = { setTheme(theme) }, label = { Text(theme.label) })
            }
        }
        StudyCard {
            ProfileSwitch("Quiz sound", profile.quizSound, setQuizSound)
            ProfileSwitch("Auto-advance quiz questions", profile.autoAdvance, setAutoAdvance)
        }
    }
}

@Composable
private fun ProfileSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun CatalogStatus(state: CatalogState, retry: () -> Unit) {
    if (state.failed) {
        Text("AtlasCraft couldn’t open the bundled country list.")
        TextButton(onClick = retry) { Text("Retry") }
    } else if (state.countries.isNotEmpty()) {
        Text("Country unavailable")
    } else Text("Opening the atlas…")
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun StudyCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun Heading(title: String) = Text(title, style = MaterialTheme.typography.headlineMedium)
