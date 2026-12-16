package com.ryaneid.atlascraft.nativev2.ui

import com.ryaneid.atlascraft.nativev2.data.isFeaturedPuzzleSnapshot
import com.ryaneid.atlascraft.nativev2.data.questionSnapshot
import android.Manifest
import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.glance.appwidget.updateAll
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.BackupStore
import com.ryaneid.atlascraft.nativev2.data.DailyAssignment
import com.ryaneid.atlascraft.nativev2.data.DailyReward
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.data.PracticeHistoryRow
import com.ryaneid.atlascraft.nativev2.data.SkillReview
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.DailyFocus
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.RecallOutcome
import com.ryaneid.atlascraft.nativev2.domain.RecallState
import com.ryaneid.atlascraft.nativev2.domain.exposedSkills
import com.ryaneid.atlascraft.nativev2.domain.activityStreak
import com.ryaneid.atlascraft.nativev2.domain.dailyGoals
import com.ryaneid.atlascraft.nativev2.domain.LearningStatus
import com.ryaneid.atlascraft.nativev2.domain.localReviewDay
import com.ryaneid.atlascraft.nativev2.domain.prioritizeReview
import com.ryaneid.atlascraft.nativev2.domain.canonicalFeatureId
import com.ryaneid.atlascraft.nativev2.widget.AtlasWidget
import com.ryaneid.atlascraft.nativev2.widget.WidgetRoute
import com.ryaneid.atlascraft.nativev2.widget.canNotify
import com.ryaneid.atlascraft.nativev2.widget.scheduleReminder
import com.ryaneid.atlascraft.nativev2.widget.earthMascot
import com.ryaneid.atlascraft.nativev2.widget.MascotMood
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class Destination(val label: String, val icon: Int) {
    Home("Home", R.drawable.ic_nav_home),
    Atlas("Atlas", R.drawable.ic_nav_atlas),
    Practice("Practice", R.drawable.ic_nav_practice),
    Progress("Progress", R.drawable.ic_nav_progress),
}

private fun NavHostController.visit(destination: Destination) {
    if (destination == Destination.Home) {
        popBackStack(Destination.Home.name, inclusive = false)
        return
    }
    navigate(destination.name) {
        popUpTo(Destination.Home.name) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AtlasScreen(model: AtlasViewModel, practice: PracticeViewModel, target: WidgetRoute?, consumeTarget: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val profile by model.profile.collectAsStateWithLifecycle()
    val catalog by model.catalog.collectAsStateWithLifecycle()
    val map by model.map.collectAsStateWithLifecycle()
    val geography by model.geography.collectAsStateWithLifecycle()
    val studied by model.introductions.collectAsStateWithLifecycle()
    val totals by model.totals.collectAsStateWithLifecycle()
    val practiceTotals by practice.totals.collectAsStateWithLifecycle()
    val history by practice.history.collectAsStateWithLifecycle()
    val geographyBadges by practice.geographyBadges.collectAsStateWithLifecycle()
    val run by practice.run.collectAsStateWithLifecycle()
    val practiceBusy by practice.busy.collectAsStateWithLifecycle()
    val skills by practice.skills.collectAsStateWithLifecycle()
    val reviews by practice.reviews.collectAsStateWithLifecycle()
    val assignments by practice.assignments.collectAsStateWithLifecycle()
    val rewards by practice.rewards.collectAsStateWithLifecycle()
    val dailyMessage by practice.message.collectAsStateWithLifecycle()
    val skillProgress = remember(skills) { skills.associate { it.skillId to it.recall } }
    val exposed = remember(studied, skillProgress) { exposedSkills(studied.orEmpty(), skillProgress.keys) }
    var reviewDay by remember { mutableStateOf(localReviewDay(System.currentTimeMillis())) }
    LaunchedEffect(Unit) {
        while (true) {
            reviewDay = localReviewDay(System.currentTimeMillis())
            delay(30_000)
        }
    }
    val dueCount = remember(skills, reviewDay) { skills.count { (it.recall.dueDay ?: Long.MAX_VALUE) <= reviewDay } }
    val assignmentDay = maxOf(reviewDay, assignments.firstOrNull { it.endedAt != null }?.day ?: reviewDay,
        rewards.firstOrNull()?.day ?: reviewDay)
    val todayAssignments = assignments.filter { it.day == assignmentDay }
    val featuredPuzzleStreak = remember(assignments, assignmentDay) {
        val featured = assignments.asSequence().filter {
            it.kind == DailyKind.PUZZLE && it.endedAt != null && it.total == 1
        }.filter {
            isFeaturedPuzzleSnapshot(it.questions)
        }.toList()
        if (featured.any { it.day == assignmentDay && it.correct != 1 }) 0
        else activityStreak(featured.filter { it.correct == 1 }.map { it.day }, assignmentDay).current
    }
    LaunchedEffect(assignmentDay, assignments, rewards) { AtlasWidget().updateAll(context) }
    LaunchedEffect(profile.reminderMinute) { profile.reminderMinute?.let { scheduleReminder(context, it) } }
    val reviewReady = exposed.isNotEmpty() && catalog.countries.isNotEmpty() && !practiceBusy && run?.done != false
    val error by model.error.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(error) {
        error?.let { snackbar.showSnackbar(it); model.dismissError() }
    }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    var widgetAnimation by remember { mutableStateOf(0) }
    LaunchedEffect(route, target, run, practiceBusy) {
        if (route != null && target != null) {
            val daily = target == WidgetRoute.LESSON || target == WidgetRoute.PUZZLE
            // A widget tap on a paused round must not route through the daily
            // screen, whose navigation pause can interrupt that same round.
            if (daily && practiceBusy) return@LaunchedEffect
            if (daily && run?.done == false) {
                if (!practice.resumePlaying()) return@LaunchedEffect
                consumeTarget()
                widgetAnimation += 1
                if (route != Destination.Practice.name) nav.visit(Destination.Practice)
                return@LaunchedEffect
            }
            consumeTarget()
            if (daily) widgetAnimation += 1
            val widgetRequest = android.os.SystemClock.elapsedRealtimeNanos()
            when (target) {
                WidgetRoute.LESSON, WidgetRoute.PUZZLE -> {
                    val kind = if (target == WidgetRoute.LESSON) DailyKind.LESSON else DailyKind.PUZZLE
                    // Lesson and puzzle share one Navigation destination ID.
                    // SingleTop can reuse its already-consumed entry state.
                    if (route.startsWith("daily/")) nav.popBackStack()
                    nav.navigate("daily/${kind.name}?widget=$widgetRequest")
                }
                WidgetRoute.REVIEW -> nav.navigate("skill-progress") { launchSingleTop = true }
                WidgetRoute.HOME -> nav.visit(Destination.Home)
                WidgetRoute.ATLAS -> nav.visit(Destination.Atlas)
            }
        }
    }
    LaunchedEffect(catalog.countries) { practice.restore(catalog.countries) }
    LaunchedEffect(route) { if (route != Destination.Practice.name) practice.pause() }
    LaunchedEffect(route, reviewDay) {
        if (route != Destination.Practice.name) practice.shelvePastDaily(reviewDay)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { practice.pause() }
    val fullMap = route == "atlas-map"
    val active = if (route == "country/{code}" || route == "flashcards" || route == "country-compare" || fullMap ||
        route?.startsWith("geography") == true) Destination.Atlas
        else if (route == "skill-progress" || route == "Profile" || route == "learning/{page}") Destination.Progress
        else Destination.entries.firstOrNull { it.name == route } ?: Destination.Home
    val openReview = {
        practice.startReview(catalog.countries)
        nav.visit(Destination.Practice)
    }

    val showNavigation = !fullMap && route != "geography/{id}" && route?.startsWith("daily/") != true &&
        !(route == Destination.Practice.name && run != null)
    AtlasTheme {
        BoxWithConstraints {
            val wide = maxWidth >= 720.dp
            Scaffold(
                topBar = {
                    val title = when {
                        route?.startsWith("daily/") == true -> entry?.arguments?.getString("kind")?.let(DailyKind::valueOf)?.title ?: "Daily learning"
                        route == Destination.Practice.name && run != null ->
                            run?.row?.mode?.let { PracticeMode.valueOf(it).title } ?: "Practice"
                        else -> "AtlasCraft"
                    }
                    Row(
                        Modifier.fillMaxWidth().background(atlasNavy).statusBarsPadding().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (widgetAnimation != 0) WidgetArrival(widgetAnimation) { widgetAnimation = 0 }
                        else if (showNavigation) Image(painterResource(R.drawable.ic_atlas), null, Modifier.size(26.dp))
                        Text(title, Modifier.weight(1f).padding(vertical = 12.dp),
                            style = MaterialTheme.typography.titleMedium, color = Color.White)
                        if (route == Destination.Progress.name) TextButton(onClick = { nav.navigate("Profile") }) {
                            Text("Preferences", color = Color.White)
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (!wide && showNavigation) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        Destination.entries.forEach { destination ->
                            NavigationBarItem(
                                selected = active == destination,
                                onClick = { if (route != destination.name) nav.visit(destination) },
                                icon = { Icon(painterResource(destination.icon), null) },
                                label = { Text(destination.label) },
                            )
                        }
                    }
                },
            ) { insets ->
                Row(Modifier.fillMaxSize().padding(insets)) {
                    if (wide && showNavigation) NavigationRail {
                        Destination.entries.forEach { destination ->
                            NavigationRailItem(
                                selected = active == destination,
                                onClick = { if (route != destination.name) nav.visit(destination) },
                                icon = { Icon(painterResource(destination.icon), null) },
                                label = { Text(destination.label) },
                            )
                        }
                    }
                    NavHost(nav, startDestination = Destination.Home.name, modifier = Modifier.weight(1f)) {
                        composable(Destination.Home.name) {
                            Page {
                                Heading("Hello, ${profile.name}")
                                if (catalog.countries.isNotEmpty()) {
                                    StudyCard {
                                        Text("Continue learning", style = MaterialTheme.typography.titleLarge)
                                        Text(if (run?.done == false) "Pick up where you left off."
                                            else "Learn locations, then flags, then capitals.")
                                        Button(onClick = {
                                            if (run?.done == false) nav.visit(Destination.Practice)
                                            else nav.navigate("learning/${StudyPage.PATHS.name}")
                                        }) { Text(if (run?.done == false) "Resume round" else "Open learning track") }
                                    }
                                    val lesson = todayAssignments.firstOrNull { it.kind == DailyKind.LESSON }
                                    val completed = lesson?.endedAt != null
                                    val mascot = remember(completed) {
                                        earthMascot(if (completed) MascotMood.CELEBRATING else MascotMood.CURIOUS).asImageBitmap()
                                    }
                                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1D8))) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("Daily Challenge", style = MaterialTheme.typography.titleLarge)
                                                Text(if (completed) "${lesson?.correct} of ${lesson?.total} correct"
                                                    else "${profile.dailyFocus.label} · up to ${profile.dailyGoal} ${if (profile.dailyFocus == DailyFocus.COUNTRIES) "countries" else "skills"}")
                                                Button(onClick = { nav.navigate("daily/${DailyKind.LESSON.name}") }) {
                                                    Text(when {
                                                        completed -> "View results"
                                                        lesson?.sessionId != null || (lesson?.guidedCount ?: 0) > 0 -> "Resume challenge"
                                                        else -> "Start challenge"
                                                    })
                                                }
                                            }
                                            Image(mascot, null, Modifier.size(66.dp))
                                        }
                                    }
                                    val puzzle = todayAssignments.firstOrNull { it.kind == DailyKind.PUZZLE }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        HomeShortcut("Daily Puzzle", when {
                                            puzzle?.endedAt != null && puzzle.correct == puzzle.total -> "Solved today"
                                            puzzle?.endedAt != null -> "Finished today"
                                            puzzle?.sessionId != null -> "In progress"
                                            featuredPuzzleStreak > 0 -> "$featuredPuzzleStreak-day puzzle streak"
                                            else -> "Find one country in 5 guesses"
                                        }, Modifier.weight(1f)) { nav.navigate("daily/${DailyKind.PUZZLE.name}") }
                                        HomeShortcut("Quick Review", "$dueCount due", Modifier.weight(1f)) {
                                            if (reviewReady) openReview() else nav.navigate("skill-progress")
                                        }
                                    }
                                    StudyCard {
                                        Text("World Mastery", style = MaterialTheme.typography.titleMedium)
                                        MasteryRows(catalog.countries, skillProgress, reviewDay)
                                        TextButton(onClick = { nav.navigate("learning/${StudyPage.MAP.name}") }) { Text("Explore mastery map") }
                                    }
                                } else CatalogStatus(catalog, model::loadCatalog)
                            }
                        }
                        composable(Destination.Atlas.name) {
                            LaunchedEffect(Unit) { model.loadMap(); model.loadGeography() }
                            val openCountry: (Country) -> Unit = {
                                model.camera.selected = it.code
                                nav.navigate("country/${it.code}")
                            }
                            val studiedCountries = remember(studied) {
                                studied.orEmpty().mapTo(mutableSetOf()) { it.substringAfter('.').substringBefore('.') }
                            }
                            val practiceCountry: (Country) -> Unit = { country ->
                                practice.start(catalog.countries, PracticeConfig(PracticeMode.FIND_COUNTRY, countryCodes = setOf(country.code)))
                                nav.visit(Destination.Practice)
                            }
                            val setCountry: (Country) -> Unit = { country ->
                                practice.configure(PracticeConfig(PracticeMode.CAPITAL_MATCH, countryCodes = setOf(country.code)))
                                nav.visit(Destination.Practice)
                            }
                            val openGeography: (String) -> Unit = { category ->
                                nav.navigate("geography?category=${Uri.encode(category)}")
                            }
                            if (wide) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) {
                                    AtlasMapPanel(
                                        map, catalog.countries, model.camera, model::loadMap, openCountry,
                                        toggleFullScreen = { nav.navigate("atlas-map") },
                                        modifier = Modifier.weight(1.3f).padding(vertical = 16.dp, horizontal = 12.dp),
                                        startPractice = practiceCountry, addToSet = setCountry,
                                        geographicFeatures = geography.data?.features.orEmpty(),
                                        openFeature = { nav.navigate("geography/$it") },
                                    )
                                    AtlasDirectory(catalog, studiedCountries, model::loadCatalog, openCountry, Modifier.weight(1f),
                                        model.camera.scope, onFlashcards = { nav.navigate("flashcards") },
                                        onGeography = openGeography, onCompare = { nav.navigate("country-compare") })
                                }
                            } else {
                                AtlasDirectory(catalog, studiedCountries, model::loadCatalog, openCountry, scope = model.camera.scope,
                                    onFlashcards = { nav.navigate("flashcards") },
                                    onGeography = openGeography, onCompare = { nav.navigate("country-compare") }) {
                                    AtlasMapPanel(
                                        map, catalog.countries, model.camera, model::loadMap, openCountry,
                                        toggleFullScreen = { nav.navigate("atlas-map") },
                                        startPractice = practiceCountry, addToSet = setCountry,
                                        geographicFeatures = geography.data?.features.orEmpty(),
                                        openFeature = { nav.navigate("geography/$it") },
                                    )
                                }
                            }
                        }
                        composable("country-compare") {
                            LaunchedEffect(Unit) { model.loadGeography(); model.loadMap() }
                            CountryComparison(catalog.countries, geography.data, map, profile.quizSound,
                                canPractice = !practiceBusy && run?.done != false,
                                back = { nav.popBackStack() },
                                open = { nav.navigate("country/$it") },
                                practice = { codes ->
                                    practice.start(catalog.countries, PracticeConfig(PracticeMode.FIND_COUNTRY, countryCodes = codes))
                                    nav.visit(Destination.Practice)
                                })
                        }
                        composable("geography?category={category}", arguments = listOf(navArgument("category") { defaultValue = "" })) { page ->
                            LaunchedEffect(Unit) { model.loadGeography() }
                            GeographyDirectory(geography, model::loadGeography, back = { nav.popBackStack() },
                                initialCategory = page.arguments?.getString("category").orEmpty(), map = map, loadMap = model::loadMap) { id ->
                                nav.navigate("geography/$id")
                            }
                        }
                        composable("geography/{id}") { detail ->
                            LaunchedEffect(Unit) {
                                model.loadGeography()
                                model.loadMap()
                            }
                            val id = canonicalFeatureId(detail.arguments?.getString("id").orEmpty())
                            val feature = geography.data?.features?.firstOrNull { it.id == id }
                            val skill = "feature.$id.${when (feature?.category) {
                                "Wonders" -> "place"
                                "Mountain ranges" -> "location"
                                else -> "identity"
                            }}"
                            val expedition = context.expeditionAction(geographicExpedition(id))
                            GeographyDetails(feature, map, catalog.countries, model::loadMap, back = { nav.popBackStack() },
                                studied = skill in exposed,
                                explore = expedition ?: feature?.takeIf { it.hasRegionalRelief }?.let {
                                    context.regionalReliefAction(it.id)
                                },
                                exploreLabel = if (expedition != null) "Explore in 3D" else "Explore regional terrain",
                                catalogueLoaded = geography.data != null,
                                catalogueFailed = geography.failed,
                                retryCatalogue = model::loadGeography,
                                study = { if (feature != null) model.introduceFeature(skill) },
                                practice = {
                                    val mode = when (feature?.category) {
                                        "Wonders" -> PracticeMode.WONDER_LOCATION
                                        "Mountain ranges" -> PracticeMode.FIND_RANGE
                                        else -> PracticeMode.IDENTIFY_FEATURE
                                    }
                                    practice.configure(PracticeConfig(mode, countryCodes = setOf(id)))
                                    nav.visit(Destination.Practice)
                                })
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
                                geographicFeatures = geography.data?.features.orEmpty(),
                                openFeature = { nav.navigate("geography/$it") },
                            )
                        }
                        composable("country/{code}") { detail ->
                            LaunchedEffect(Unit) { model.loadGeography() }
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
                                        country.capitalRoles.forEach { (city, role) -> Text("$city • $role") }
                                        country.capitalSource?.let { Text("Reference: $it", style = MaterialTheme.typography.bodySmall) }
                                        PronunciationActions(country, profile.quizSound)
                                        val introductions = studied
                                        when {
                                            introductions == null -> Text("Opening progress…")
                                            country.capitalSkill in introductions -> Text("Capital studied")
                                            else -> Button(onClick = { model.introduce(country) }) { Text("Mark capital studied") }
                                        }
                                    }
                                    geography.data?.let { data ->
                                        val stats = data.countries[country.code]
                                        if (stats != null) {
                                            val format = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 } }
                                            val population = stats.population
                                            val landKm2 = stats.landKm2
                                            val neighbors = stats.neighbors.mapNotNull { code -> catalog.countries.firstOrNull { it.code == code }?.name }
                                            StudyCard {
                                                Text("Geography", style = MaterialTheme.typography.titleMedium)
                                                population?.let { Text("Population (${data.year}) ${format.format(it)}") }
                                                landKm2?.let { Text("Land area (${data.year}) ${format.format(it)} km²") }
                                                if (population != null && landKm2 != null && landKm2 > 0) {
                                                    Text("Density ${format.format(population / landKm2)} people/km² of land")
                                                }
                                                if (neighbors.isNotEmpty()) Text("Mapped land neighbors · ${neighbors.joinToString(", ")}")
                                                if (population != null || landKm2 != null) Text("Source: World Bank")
                                            }
                                        }
                                        data.territories[country.code]?.let { details ->
                                            StudyCard {
                                                Text("Languages and time zones", style = MaterialTheme.typography.titleMedium)
                                                val languageName: (String) -> String = { tag ->
                                                    Locale.forLanguageTag(tag.replace('_', '-')).displayName.ifBlank { tag }
                                                }
                                                if (details.officialLanguages.isNotEmpty()) Text(
                                                    "Official languages · ${details.officialLanguages.joinToString(", ", transform = languageName)}")
                                                if (details.regionalOrDeFactoLanguages.isNotEmpty()) Text(
                                                    "Regional or de facto · ${details.regionalOrDeFactoLanguages.joinToString(", ", transform = languageName)}")
                                                if (details.currencies.isNotEmpty()) Text(
                                                    "Currencies (${data.currencyDate}) · ${details.currencies.joinToString(", ")}")
                                                if (details.zones.isNotEmpty()) Text("IANA time zones · ${details.zones.joinToString(", ")}")
                                            }
                                        }
                                    }
                                    val places = remember(country.code) { context.reviewedPlaces(country.code) }
                                    val heritage = geography.data?.heritageByCountry?.get(country.code).orEmpty()
                                    if (places.isNotEmpty() || heritage.isNotEmpty()) StudyCard {
                                        Text("Places to visit", style = MaterialTheme.typography.titleMedium)
                                        for (place in places) {
                                            Text(place.name, style = MaterialTheme.typography.titleSmall)
                                            Text(place.description)
                                            val explore = context.expeditionAction(place.expedition)
                                            if (explore != null) {
                                                TextButton(onClick = explore) { Text("Explore in 3D") }
                                            } else {
                                                TextButton(onClick = { nav.navigate("geography/${place.id}") }) { Text("View on map") }
                                            }
                                        }
                                        if (heritage.isNotEmpty()) {
                                            var allHeritage by rememberSaveable(country.code) { mutableStateOf(false) }
                                            Text("UNESCO World Heritage", style = MaterialTheme.typography.titleSmall)
                                            for (site in if (allHeritage) heritage else heritage.take(3)) {
                                                TextButton(onClick = { nav.navigate("geography/${site.id}") }) { Text(site.name) }
                                            }
                                            if (heritage.size > 3) {
                                                TextButton(onClick = { allHeritage = !allHeritage }) {
                                                    Text(if (allHeritage) "Show fewer" else "Show all ${heritage.size} sites")
                                                }
                                            }
                                        }
                                    }
                                    StudyCard {
                                        Text("Learning progress", style = MaterialTheme.typography.titleMedium)
                                        for (topic in listOf("location", "flag", "capital", "continent", "subregion", "population", "area", "neighbors")) {
                                            val id = "country.${country.code}.$topic"
                                            val recall = skillProgress[id] ?: RecallState()
                                            Text("${topic.replaceFirstChar { it.titlecase() }} · ${recall.status(reviewDay, id in exposed).label}")
                                        }
                                    }
                                    if (country.fact.isNotBlank()) Text(country.fact)
                                }
                            }
                        }
                        composable(Destination.Practice.name) {
                            LegacyPracticeScreen(catalog.countries, map, model::loadMap, practice, profile) {
                                nav.navigate("learning/${StudyPage.NOTEBOOK.name}")
                            }
                        }
                        composable("learning/{page}") { learningEntry ->
                            val page = StudyPage.entries.firstOrNull { it.name == learningEntry.arguments?.getString("page") } ?: StudyPage.MAP
                            val studyRows by practice.insights.collectAsStateWithLifecycle(initialValue = null)
                            LearningStudio(page, catalog.countries, studyRows, skillProgress, exposed, reviewDay, map,
                                canStart = catalog.countries.isNotEmpty() && !practiceBusy && run?.done != false,
                                back = { nav.popBackStack() },
                                switch = { next -> nav.navigate("learning/${next.name}") {
                                    popUpTo("learning/{page}") { inclusive = true }
                                } },
                                loadMap = model::loadMap,
                                atlas = { code -> if (code == null) nav.visit(Destination.Atlas) else nav.navigate("country/$code") },
                                feature = { nav.navigate("geography/$it") },
                                start = { config -> practice.start(catalog.countries, config); nav.visit(Destination.Practice) },
                                review = { codes, skill, weaknesses, count, difficulty, contrast ->
                                    practice.startFocusedLearning(catalog.countries, codes, skill, weaknesses, count, difficulty, contrast)
                                    nav.visit(Destination.Practice)
                                })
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
                                }) {
                                    add("Cross-Continental")
                                }
                                if (history.any { it.bestStreak >= 10 }) add("Unbroken Compass")
                                if (history.any { it.total >= 10 && it.correct == it.total }) add("Precision Cartographer")
                                addAll(geographyBadges)
                                if (studied.orEmpty().map { it.substringBeforeLast('.') }.distinct().size >= 20) add("Field Researcher")
                                if (assignments.any { it.kind == DailyKind.LESSON && it.endedAt != null && it.guidedCount > 0 }) add("First country learned")
                                if (assignments.any { it.kind == DailyKind.PUZZLE && it.total != null && it.correct == it.total }) add("Perfect daily puzzle")
                                val streak = activityStreak(rewards.map { it.day }, reviewDay)
                                listOf(7, 30, 100, 365).filter { it <= streak.longest }.forEach { add("$it-day streak") }
                                val mastered = skills.filter { it.masteredBefore }.mapTo(mutableSetOf()) { it.skillId }
                                val full = catalog.countries.filter { country ->
                                    listOf("location", "flag", "capital").all { "country.${country.code}.$it" in mastered }
                                }
                                if (full.size >= 10) add("10 countries mastered")
                                if (mastered.count { it.endsWith(".flag") } >= 100) add("100 flags mastered")
                                val europe = catalog.countries.filter { it.continent == "Europe" }
                                if (europe.isNotEmpty() && full.containsAll(europe)) add("European geography mastery")
                                if (catalog.countries.isNotEmpty() && catalog.countries.all { it.capitalSkill in mastered }) add("All capitals mastered")
                                if (full.isNotEmpty() && full.size == catalog.countries.size) add("World geography mastery")
                            }
                            Progress(studied?.count { it.endsWith(".capital") }, merged, history, badges, dueCount,
                                assignments, rewards, reviewDay, assignmentDay, catalog.countries, skillProgress,
                                openSkills = { nav.navigate("skill-progress") },
                                openLearning = { nav.navigate("learning/${it.name}") },
                                canReplay = catalog.countries.isNotEmpty() && !practiceBusy && run?.done != false,
                                replay = { id ->
                                    practice.replay(catalog.countries, id)
                                    nav.visit(Destination.Practice)
                                },
                            )
                        }
                        composable("daily/{kind}?widget={widget}", arguments = listOf(
                            navArgument("widget") { type = NavType.LongType; defaultValue = 0L },
                        )) { destination ->
                            val kind = destination.arguments?.getString("kind")?.let(DailyKind::valueOf)
                                ?: return@composable
                            val assignment = todayAssignments.firstOrNull { it.kind == kind }
                            LaunchedEffect(kind, catalog.countries, assignmentDay, exposed, profile.dailyFocus, profile.dailyGoal) {
                                practice.prepareDaily(kind, profile.dailyGoal, catalog.countries, profile.dailyFocus)
                            }
                            val widgetRequest = destination.arguments?.getLong("widget") ?: 0L
                            var widgetEntry by rememberSaveable(destination.id, widgetRequest) {
                                mutableStateOf(widgetRequest != 0L)
                            }
                            val showPractice = { nav.visit(Destination.Practice) }
                            val startToday: (com.ryaneid.atlascraft.nativev2.data.DailyAssignment) -> Unit = {
                                practice.startDaily(it, catalog.countries, showPractice)
                            }
                            val resumeToday: (String?, Boolean, () -> Unit) -> Unit = { sessionId, fromWidget, onStarted ->
                                if (sessionId != null && sessionId != run?.row?.id) {
                                    practice.resumeStored(catalog.countries, sessionId, playImmediately = fromWidget,
                                        onStarted = onStarted)
                                } else {
                                    if (!fromWidget || practice.resumePlaying()) onStarted()
                                }
                            }
                            LaunchedEffect(widgetEntry, assignment, run, practiceBusy, catalog.countries) {
                                if (!widgetEntry || practiceBusy || catalog.countries.isEmpty()) return@LaunchedEffect
                                val hasGuidedSteps = assignment?.let {
                                    it.guidedCount < questionSnapshot(it.introductionCodes).length()
                                } == true
                                val decision = widgetDailyLaunch(assignment != null, assignment?.endedAt != null,
                                    hasGuidedSteps, assignment?.sessionId, run?.takeUnless { it.done }?.row?.id)
                                val showWidgetPractice = {
                                    widgetEntry = false
                                    showPractice()
                                }
                                when (decision) {
                                    WidgetDailyLaunch.Start -> assignment?.let {
                                        // Assignment preparation can start a write before Compose
                                        // receives the busy state. Consume only on a real start.
                                        practice.startDaily(it, catalog.countries, showWidgetPractice)
                                    }
                                    WidgetDailyLaunch.ResumeStored -> resumeToday(assignment?.sessionId, true, showWidgetPractice)
                                    WidgetDailyLaunch.ResumeActive -> resumeToday(null, true, showWidgetPractice)
                                    WidgetDailyLaunch.ShowDaily -> widgetEntry = false
                                    WidgetDailyLaunch.Wait -> Unit
                                }
                            }
                            DailyScreen(
                                kind, assignment, catalog.countries, map, model::loadMap,
                                run, practiceBusy, dailyMessage, geography.data?.features.orEmpty(), model::loadGeography,
                                practice::advanceDaily,
                                start = startToday,
                                resume = { sessionId -> resumeToday(sessionId, false, showPractice) },
                                shelve = practice::shelve,
                                back = { nav.popBackStack() },
                                startLearning = {
                                    nav.navigate("daily/${DailyKind.LESSON.name}") { launchSingleTop = true }
                                },
                                rewardXp = rewards.firstOrNull { it.source == "$kind:${assignment?.day}" }?.xp,
                                featuredStreak = featuredPuzzleStreak,
                                openExtras = if (kind == DailyKind.PUZZLE) {
                                    { nav.navigate("daily/${DailyKind.EXTRAS.name}") }
                                } else null,
                                replay = { id ->
                                    practice.replay(catalog.countries, id)
                                    nav.visit(Destination.Practice)
                                },
                            )
                        }
                        composable("skill-progress") {
                            val hasPhysicalSkills = exposed.any { it.startsWith("feature.") }
                            LaunchedEffect(hasPhysicalSkills) { if (hasPhysicalSkills) model.loadGeography() }
                            SkillProgressPage(catalog.countries, geography.data?.features.orEmpty(), skillProgress, exposed, reviews, reviewDay,
                                reviewReady, openReview, back = { nav.popBackStack() })
                        }
                        composable("Profile") {
                            Preferences(profile, model::rename, model::setQuizSound, model::setAutoAdvance,
                                model::setDailyGoal, model::setDailyFocus, model::setReminder, model.backup,
                                back = { nav.popBackStack() }) {
                                practice.reloadAfterBackup(catalog.countries)
                            }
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
    onGeography: (String) -> Unit,
    onCompare: () -> Unit,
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
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth(),
                    label = { Text("Search countries, capitals or regions") }, singleLine = true,
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onFlashcards) { Text("Flashcards") }
                    listOf("Rivers" to "Rivers", "Mountain ranges" to "Mountain ranges", "Mountain peaks" to "Mountain peaks", "Lakes" to "Lakes and reservoirs",
                        "Wonders" to "Wonders", "Volcanoes" to "Volcanoes", "Waterfalls" to "Waterfalls",
                        "More" to "").forEach { (label, category) ->
                        TextButton(onClick = { onGeography(category) }) { Text(label) }
                    }
                }
                TextButton(onClick = onCompare) { Text("Compare countries") }
                if (query.isBlank()) map?.invoke()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = hideNames, onClick = { hideNames = !hideNames }, label = { Text("Hide names") })
                    FilterChip(selected = hideFlags, onClick = { hideFlags = !hideFlags }, label = { Text("Hide flags") })
                }
                if (catalog.countries.isEmpty()) CatalogStatus(catalog, retry)
                else Text(when (results.size) {
                    0 -> "No matches"
                    1 -> "1 country"
                    else -> "${results.size} countries"
                })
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
private fun HomeShortcut(title: String, summary: String, modifier: Modifier, open: () -> Unit) {
    Card(onClick = open, modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MasteryRows(countries: List<Country>, skills: Map<String, RecallState>, today: Long) {
    listOf("Locations" to "location", "Flags" to "flag", "Capitals" to "capital").forEach { (label, topic) ->
        val mastered = countries.count { skills["country.${it.code}.$topic"]?.status(today, true) == LearningStatus.MASTERED }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$mastered / ${countries.size}", style = MaterialTheme.typography.labelMedium)
        }
        LinearProgressIndicator(
            progress = { if (countries.isEmpty()) 0f else mastered.toFloat() / countries.size },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ActivityCalendar(rewards: List<DailyReward>, today: Long) {
    val dateFormat = remember {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") }
    }
    val byDay = remember(rewards) { rewards.groupBy { it.day } }
    fun count(day: Long): Int = byDay[day].orEmpty().count { it.source.startsWith("activity:") }
        .takeIf { it > 0 } ?: byDay[day].orEmpty().size
    val first = today - Math.floorMod(today + 3, 7L) - 7 * 7
    var selected by rememberSaveable(today) { mutableStateOf(today) }
    val colors = listOf(Color(0xFFE8EEF5), Color(0xFFB2D5F9), Color(0xFF539BF0), Color(0xFF0969DA))
    fun date(day: Long) = dateFormat.format(Date(day * 86_400_000L))
    Text("Learning Activity", style = MaterialTheme.typography.titleMedium)
    Text("${date(first)} – ${date(today)}", style = MaterialTheme.typography.bodySmall)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { letter ->
                Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                    Text(letter, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        repeat(8) { week ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(7) { weekday ->
                    val day = first + 7 * week + weekday
                    val count = count(day)
                    val caption = "${date(day)}, ${if (count == 0) "no activity" else "learning activity"}"
                    val activeCell = if (day > today) Modifier else Modifier
                        .semantics { contentDescription = caption }
                        .clickable { selected = day }
                        .background(colors[count.coerceAtMost(3)])
                    Box(Modifier.fillMaxWidth().heightIn(min = 18.dp).clip(RoundedCornerShape(3.dp)).then(activeCell),
                        contentAlignment = Alignment.Center) {
                        if (day == today) Text("•", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Less", style = MaterialTheme.typography.labelSmall)
        colors.forEach { Box(Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)).background(it)) }
        Text("More", style = MaterialTheme.typography.labelSmall)
    }
    val dayRewards = byDay[selected].orEmpty()
    Text("${date(selected)} · ${if (dayRewards.isEmpty()) "No completed activity" else "${count(selected)} activities · ${dayRewards.sumOf { it.xp }} XP earned"}",
        style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Progress(
    studiedCount: Int?, totals: AttemptTotals?, history: List<PracticeHistoryRow>, badges: List<String>, dueCount: Int,
    assignments: List<DailyAssignment>, rewards: List<DailyReward>, today: Long, assignmentDay: Long,
    countries: List<Country>, skills: Map<String, RecallState>,
    openSkills: () -> Unit, openLearning: (StudyPage) -> Unit, canReplay: Boolean, replay: (String) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Box(Modifier.padding(top = 12.dp)) { Heading("Progress") } }
        item {
            StudyCard {
                DailyOverview(assignments.filter { it.day == assignmentDay }, rewards, today)
                Text("Longest streak · ${activityStreak(rewards.map { it.day }, today).longest} days")
            }
        }
        item {
            StudyCard(Color(0xFFF1EAF8)) {
                Text("Your learning tools", style = MaterialTheme.typography.titleMedium)
                StudyPage.entries.forEach { page -> TextButton(onClick = { openLearning(page) }) { Text(page.label) } }
            }
        }
        item { StudyCard { ActivityCalendar(rewards, today) } }
        item {
            StudyCard {
                Text("Category Mastery", style = MaterialTheme.typography.titleMedium)
                MasteryRows(countries, skills, today)
                if (studiedCount == null || totals == null) {
                    Text("Opening progress…")
                } else {
                    Text("Capitals studied: $studiedCount")
                    Text("Answers: ${totals.total}")
                    Text("Correct: ${totals.correct}")
                }
                Text("Due for review: $dueCount")
                TextButton(onClick = openSkills) { Text("Skill progress and answers") }
            }
        }
        item {
            StudyCard {
                Text("Badges", style = MaterialTheme.typography.titleMedium)
                var detail by rememberSaveable { mutableStateOf<String?>(null) }
                var showAll by rememberSaveable { mutableStateOf(false) }
                val longest = activityStreak(rewards.map { it.day }, today).longest
                val earned = badges.toSet()
                val main = linkedMapOf(
                    "First Voyage" to "Complete your first qualifying round.",
                    "Perfect daily puzzle" to "Answer every question correctly in an official daily puzzle.",
                    "7-day streak" to "Complete qualifying learning on seven consecutive local dates. Best streak · $longest days.",
                    "100 flags mastered" to "Reach a 30-day review interval for 100 different country flags.",
                )
                val names = if (showAll) (main.keys + badges).distinct() else main.keys.take(3)
                names.forEach { name ->
                    TextButton(onClick = { detail = name }) { Text("$name · ${if (name in earned) "Earned" else "Locked"}") }
                }
                TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Show fewer badges" else "View all badges") }
                detail?.let { name ->
                    val date = when (name) {
                        "First Voyage" -> history.minOfOrNull { it.endedAt }
                        "Perfect daily puzzle" -> assignments.asSequence().filter { it.kind == DailyKind.PUZZLE &&
                            it.correct != null && it.correct == it.total }.mapNotNull { it.endedAt }.minOrNull()
                        else -> null
                    }
                    val formatted = date?.let { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(it)) }
                    AlertDialog(onDismissRequest = { detail = null }, title = { Text(name) },
                        text = { Text(listOfNotNull(
                            if (name in earned) formatted?.let { "Earned $it" } ?: "Earned" else "Locked",
                            main[name],
                        ).joinToString("\n\n")) },
                        confirmButton = { TextButton(onClick = { detail = null }) { Text("Done") } })
                }
            }
        }
        val weak = skills.entries
            .filter { (_, skill) -> skill.correct + skill.incorrect >= 3 && skill.difficulty >= 0.6 }
            .groupBy { it.key.substringAfterLast('.') }
            .entries.sortedByDescending { (_, items) -> items.size }.take(3)
        if (weak.isNotEmpty()) item {
            StudyCard {
                Text("Topics to review", style = MaterialTheme.typography.titleMedium)
                weak.forEach { (topic, items) ->
                    Text("${topic.replaceFirstChar { it.titlecase() }} · ${items.size} skills need practice")
                }
                TextButton(onClick = openSkills) { Text("Review progress") }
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
private fun DailyOverview(assignments: List<DailyAssignment>, rewards: List<DailyReward>, today: Long) {
    val xp = rewards.sumOf { it.xp }
    val streak = activityStreak(rewards.map { it.day }, today)
    Text("Level ${xp / 100 + 1} · $xp XP · ${streak.current}-day streak",
        style = MaterialTheme.typography.titleMedium)
    val completed = assignments.count { it.kind != DailyKind.EXTRAS && it.endedAt != null }
    if (completed > 0) Text("Today: $completed of 2 daily rounds completed")
}

@Composable
private fun SkillProgressPage(
    countries: List<Country>, features: List<GeographyFeature>, progress: Map<String, RecallState>, exposed: Set<String>, reviews: List<SkillReview>,
    today: Long, ready: Boolean, start: () -> Unit, back: () -> Unit,
) {
    val byCode = remember(countries) { countries.associateBy { it.code } }
    val byFeature = remember(features) { features.associateBy { it.id } }
    val ordered = remember(exposed, progress, today) { prioritizeReview(exposed, progress, today) }
    var showAnswers by rememberSaveable { mutableStateOf(false) }
    fun describe(id: String): String {
        if (id.startsWith("feature.")) {
            val feature = byFeature[id.removePrefix("feature.").substringBeforeLast('.')]
            return if (feature != null) "${feature.name} · Location" else "Physical geography · Location"
        }
        val code = id.substringAfter("country.").substringBefore('.')
        val topic = id.substringAfterLast('.').replaceFirstChar { it.titlecase() }
        return "${byCode[code]?.name ?: code} · $topic"
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = back) { Text("Back to Progress") }
                Heading("Skill progress")
                if (ordered.isEmpty()) Text("Study a country or answer a question to start skill review.")
                else Button(onClick = start, enabled = ready) { Text("Review skills") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !showAnswers, onClick = { showAnswers = false }, label = { Text("Skills") })
                    FilterChip(selected = showAnswers, onClick = { showAnswers = true }, label = { Text("Recent answers") })
                }
            }
        }
        if (!showAnswers) items(ordered, key = { it }) { id ->
            val state = progress[id] ?: RecallState()
            StudyCard {
                Text(describe(id), style = MaterialTheme.typography.titleMedium)
                Text(state.status(today, id in exposed).label)
                val attempts = state.correct + state.incorrect
                if (attempts > 0) Text("${state.correct} correct · ${state.incorrect} incorrect · ${state.responseTotalMs / attempts / 1000.0}s average")
                state.dueDay?.let { due ->
                    if (due == today + 1L) Text("Review tomorrow")
                    else if (due > today) Text("Review in ${due - today} days")
                }
            }
        }
        if (showAnswers && reviews.isEmpty()) item { Text("Your practice answers appear here.") }
        if (showAnswers) items(reviews, key = { "${it.sessionId}:${it.position}" }) { answer ->
            StudyCard {
                Text(describe(answer.skillId), style = MaterialTheme.typography.titleMedium)
                val label = when (answer.outcome) {
                    RecallOutcome.CORRECT -> "Correct"
                    RecallOutcome.INCORRECT -> "Incorrect"
                    RecallOutcome.OMITTED -> "Skipped"
                }
                Text(if (answer.assisted) "$label with hints" else label)
                Text("Answer: ${answer.expected}")
                answer.submitted?.let { Text("You answered: $it") }
            }
        }
    }
}

@Composable
private fun Preferences(
    profile: ProfilePreferences, save: (String) -> Unit,
    setQuizSound: (Boolean) -> Unit, setAutoAdvance: (Boolean) -> Unit, setDailyGoal: (Int) -> Unit,
    setDailyFocus: (DailyFocus) -> Unit, setReminder: (Int?) -> Unit, backup: BackupStore,
    back: () -> Unit, onRestored: () -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    Page {
        TextButton(onClick = back) { Text("Back to Progress") }
        Heading("Preferences")
        StudyCard {
            OutlinedTextField(
                value = draft ?: profile.name, onValueChange = { if (it.length <= 32) draft = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Display name") }, singleLine = true,
            )
            Button(onClick = { draft?.let(save) }, enabled = draft != null && draft != profile.name) { Text("Save name") }
        }
        StudyCard {
            Text("Daily focus", style = MaterialTheme.typography.titleMedium)
            var chooseFocus by remember { mutableStateOf(false) }
            Box {
                TextButton(onClick = { chooseFocus = true }) { Text(profile.dailyFocus.label) }
                androidx.compose.material3.DropdownMenu(expanded = chooseFocus, onDismissRequest = { chooseFocus = false }) {
                    DailyFocus.entries.forEach { focus ->
                        androidx.compose.material3.DropdownMenuItem(text = { Text(focus.label) }, onClick = {
                            setDailyFocus(focus)
                            chooseFocus = false
                        })
                    }
                }
            }
            Text(if (profile.dailyFocus == DailyFocus.COUNTRIES) "New countries per day" else "New skills per day")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dailyGoals.forEach { goal ->
                    FilterChip(selected = profile.dailyGoal == goal, onClick = { setDailyGoal(goal) }, label = { Text(goal.toString()) })
                }
            }
            ProfileSwitch("Quiz sound", profile.quizSound, setQuizSound)
            ProfileSwitch("Auto-advance quiz questions", profile.autoAdvance, setAutoAdvance)
        }
        ReminderSettings(profile.reminderMinute, setReminder)
        BackupSettings(backup) {
            draft = null
            onRestored()
        }
    }
}

@Composable
private fun ReminderSettings(minute: Int?, setReminder: (Int?) -> Unit) {
    val context = LocalContext.current
    var pending by rememberSaveable { mutableStateOf<Int?>(null) }
    var denied by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pending?.let(setReminder)
        denied = !granted
        pending = null
    }
    StudyCard {
        Text("Daily reminder", style = MaterialTheme.typography.titleMedium)
        val time = minute ?: (19 * 60)
        val label = "${time / 60}:${(time % 60).toString().padStart(2, '0')}"
        Text(if (minute == null) "Off" else label)
        if (denied) Text("Allow AtlasCraft notifications in Android settings to enable reminders.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                TimePickerDialog(context, { _, hour, selectedMinute ->
                    val chosen = hour * 60 + selectedMinute
                    if (canNotify(context)) setReminder(chosen)
                    else {
                        pending = chosen
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }, time / 60, time % 60, android.text.format.DateFormat.is24HourFormat(context)).show()
            }) { Text(if (minute == null) "Set reminder" else "Change time") }
            if (minute != null) TextButton(onClick = { setReminder(null) }) { Text("Turn off") }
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
private fun StudyCard(tint: Color = MaterialTheme.colorScheme.surface, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = tint),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun Heading(title: String) = Text(title, style = MaterialTheme.typography.headlineMedium)
