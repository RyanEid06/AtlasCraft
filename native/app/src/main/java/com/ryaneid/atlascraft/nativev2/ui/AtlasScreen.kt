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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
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
import com.ryaneid.atlascraft.nativev2.data.ThemeChoice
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
import com.ryaneid.atlascraft.nativev2.domain.LearningActionInputs
import com.ryaneid.atlascraft.nativev2.domain.NextLearningAction
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import com.ryaneid.atlascraft.nativev2.domain.nextLearningAction
import com.ryaneid.atlascraft.nativev2.domain.localReviewDay
import com.ryaneid.atlascraft.nativev2.domain.prioritizeReview
import com.ryaneid.atlascraft.nativev2.domain.reviewScheduleSummary
import com.ryaneid.atlascraft.nativev2.domain.reviewEvidenceLabel
import com.ryaneid.atlascraft.nativev2.domain.ReviewScheduleSummary
import com.ryaneid.atlascraft.nativev2.domain.canonicalFeatureId
import com.ryaneid.atlascraft.nativev2.domain.normalize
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
        popBackStack(Destination.Home.name, inclusive = false, saveState = true)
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
    val reviewSchedule = remember(skillProgress, reviewDay, studied) {
        reviewScheduleSummary(skillProgress, StudiedFacts(studied.orEmpty()), reviewDay)
    }
    val dueCount = reviewSchedule.dueCount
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
    var atlasLayer by rememberSaveable { mutableStateOf<String?>(null) }
    var widgetAnimation by remember { mutableStateOf(0) }
    LaunchedEffect(route, target, run, practiceBusy) {
        if (route != null && target != null) {
            val daily = target == WidgetRoute.LESSON || target == WidgetRoute.PUZZLE
            // A repeated puzzle widget tap should not stack a second Daily page while
            // its focused lesson is already open. Its origin and day remain frozen.
            if (target == WidgetRoute.PUZZLE && route.startsWith("focused-study/") &&
                (entry?.arguments?.getLong("day") ?: -1L) >= 0L) {
                consumeTarget()
                return@LaunchedEffect
            }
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

    val practiceIme = route == Destination.Practice.name && WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val showNavigation = !fullMap && route != "geography/{id}" && route?.startsWith("daily/") != true &&
        route?.startsWith("focused-study/") != true && !practiceIme && !(route == Destination.Practice.name && run != null)
    val todayLesson = todayAssignments.firstOrNull { it.kind == DailyKind.LESSON }
    val todayPuzzle = todayAssignments.firstOrNull { it.kind == DailyKind.PUZZLE }
    val recommendation = nextLearningAction(LearningActionInputs(
        activeRound = run?.done == false,
        dueSkills = dueCount,
        lessonInProgress = todayLesson?.let { it.endedAt == null && (it.guidedCount > 0 || it.sessionId != null) } == true,
        hasStudied = !studied.isNullOrEmpty(),
        puzzleReady = todayPuzzle?.let { it.endedAt == null } == true,
    ))
    val followRecommendation: () -> Unit = {
        if (!practiceBusy) when (recommendation) {
            NextLearningAction.RESUME -> if (practice.resumePlaying()) nav.visit(Destination.Practice) else Unit
            NextLearningAction.REVIEW -> openReview()
            NextLearningAction.CONTINUE_LESSON -> nav.navigate("daily/${DailyKind.LESSON.name}") { launchSingleTop = true }
            NextLearningAction.START_PATH -> nav.navigate("learning/${StudyPage.PATHS.name}") { launchSingleTop = true }
            NextLearningAction.DAILY_PUZZLE -> nav.navigate("daily/${DailyKind.PUZZLE.name}") { launchSingleTop = true }
            NextLearningAction.PRACTICE -> nav.visit(Destination.Practice)
        }
    }
    AtlasTheme(profile.theme) {
        BoxWithConstraints {
            val wide = maxWidth >= 720.dp
            val mapActionInTopBar = maxHeight < 440.dp
            val navColumns = hybridColumnCount(maxWidth.value, LocalDensity.current.fontScale, limit = 4, minTileDp = 64f)
            // Stacked icons and labels take a large share of a short landscape viewport.
            // Keep all four names and 48 dp hit targets in one row when they fit.
            val shortLandscapeTabs = maxHeight <= 360.dp && maxWidth > maxHeight &&
                navColumns == Destination.entries.size
            Scaffold(
                topBar = {
                    val title = when {
                        route?.startsWith("daily/") == true -> entry?.arguments?.getString("kind")?.let(DailyKind::valueOf)?.title ?: "Daily learning"
                        route == Destination.Practice.name && run != null ->
                            run?.row?.mode?.let { PracticeMode.valueOf(it).title } ?: "Practice"
                        route?.startsWith("focused-study/") == true -> "Focused study"
                        route == "country/{code}" -> "Country profile"
                        route == "Profile" -> "Preferences"
                        fullMap -> "Atlas map"
                        else -> Destination.entries.firstOrNull { it.name == route }?.label
                            ?.takeUnless { it == "Home" } ?: "AtlasCraft"
                    }
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).statusBarsPadding()
                            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (route != null && !(fullMap && mapActionInTopBar) && (Destination.entries.none { it.name == route } ||
                                (route == Destination.Practice.name && run != null))) {
                            TextButton(onClick = { nav.popBackStack() },
                                modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Back" }) {
                                Text("‹", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        if (widgetAnimation != 0) WidgetArrival(widgetAnimation) { widgetAnimation = 0 }
                        else if (route == Destination.Home.name) Image(painterResource(R.drawable.ic_atlas), null, Modifier.size(28.dp))
                        Text(title, Modifier.weight(1f).padding(vertical = 8.dp),
                            style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                        if (route == Destination.Atlas.name && mapActionInTopBar && map.geometry != null) {
                            TextButton(onClick = { nav.navigate("atlas-map") },
                                modifier = Modifier.heightIn(min = 48.dp)) { Text("Full screen") }
                        }
                        if (fullMap && mapActionInTopBar) {
                            TextButton(onClick = { nav.popBackStack() },
                                modifier = Modifier.heightIn(min = 48.dp)) { Text("Exit full screen") }
                        }
                        if (showNavigation && route != "Profile") TextButton(onClick = { nav.navigate("Profile") },
                            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Preferences" }) {
                            Text("⚙", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (!wide && showNavigation) {
                        val visit: (Destination) -> Unit = { destination ->
                            if (route != destination.name) nav.visit(destination)
                        }
                        if (shortLandscapeTabs || navColumns < Destination.entries.size) {
                            TextTabNavigation(active, visit, columns = if (shortLandscapeTabs) navColumns else 2)
                        } else {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                Destination.entries.forEach { destination ->
                                    NavigationBarItem(
                                        selected = active == destination,
                                        onClick = { visit(destination) },
                                        icon = { Icon(painterResource(destination.icon), null) },
                                        label = { Text(destination.label) },
                                    )
                                }
                            }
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
                                Eyebrow("Your adventure")
                                Heading("Hello, ${profile.name}")
                                if (catalog.countries.isNotEmpty()) {
                                    val lesson = todayAssignments.firstOrNull { it.kind == DailyKind.LESSON }
                                    val puzzle = todayAssignments.firstOrNull { it.kind == DailyKind.PUZZLE }
                                    val completed = lesson?.endedAt != null
                                     val streak = activityStreak(rewards.map { it.day }, assignmentDay).current
                                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                                        containerColor = hybridForest, contentColor = Color.White)) {
                                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                                Box(Modifier.size(6.dp).clip(RoundedCornerShape(8.dp)).background(hybridGold))
                                                Eyebrow("Next for you", hybridGoldOnForest)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    Text(recommendation.title, style = MaterialTheme.typography.headlineMedium)
                                                    Text(recommendation.detail)
                                                }
                                                val mascot = remember(completed) { earthMascot(
                                                    if (completed) MascotMood.CELEBRATING else MascotMood.CURIOUS).asImageBitmap() }
                                                if (LocalDensity.current.fontScale < 1.5f) Image(mascot, null, Modifier.size(58.dp))
                                            }
                                            Button(
                                                onClick = followRecommendation,
                                                enabled = !practiceBusy && studied != null,
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7F5EE), contentColor = hybridForest),
                                            ) { Text(recommendation.action) }
                                        }
                                    }
                                    if (streak > 0) Text("🔥 $streak-day learning streak", color = MaterialTheme.colorScheme.primary)
                                    Text("Today’s adventures", style = MaterialTheme.typography.titleLarge)
                                    HybridGrid(listOf(DailyKind.LESSON, DailyKind.PUZZLE), limit = 2) { kind, tile ->
                                        if (kind == DailyKind.LESSON) HomeShortcut("Daily challenge", when {
                                            completed -> "${lesson?.correct} of ${lesson?.total} correct"
                                            lesson?.sessionId != null || (lesson?.guidedCount ?: 0) > 0 -> "Resume today"
                                            else -> "Learn and recall"
                                        }, tile, "🧭") { nav.navigate("daily/${DailyKind.LESSON.name}") }
                                        else HomeShortcut("Daily puzzle", when {
                                            puzzle?.endedAt != null && puzzle.correct == puzzle.total -> "Solved today"
                                            puzzle?.endedAt != null -> "Finished today"
                                            puzzle?.sessionId != null -> "In progress"
                                            featuredPuzzleStreak > 0 -> "$featuredPuzzleStreak-day puzzle streak"
                                            else -> "Find one country in 5 guesses"
                                        }, tile, "🧩") { nav.navigate("daily/${DailyKind.PUZZLE.name}") }
                                    }
                                    HomeShortcut("Learning paths", "Guided levels and relationship lessons", Modifier.fillMaxWidth(), "↗") {
                                        nav.navigate("learning/${StudyPage.PATHS.name}") { launchSingleTop = true }
                                    }
                                    HomeShortcut("Review what I've learned", if (studied.isNullOrEmpty()) "Study a place to unlock review" else "$dueCount skills due",
                                        Modifier.fillMaxWidth(), "🧠") {
                                        if (!studied.isNullOrEmpty()) openReview() else nav.navigate("learning/${StudyPage.PATHS.name}")
                                    }
                                    Text("Explore a topic", style = MaterialTheme.typography.titleLarge)
                                    val topics = listOf("Countries" to "🌍", "Flags" to "🚩", "Capitals" to "🏛️",
                                        "Rivers" to "🌊", "Mountain ranges" to "🏔️", "Wonders" to "🏰")
                                    HybridGrid(topics, limit = 2) { (topic, icon), tile ->
                                        HomeShortcut(topic, if (topic == "Flags" || topic == "Capitals") "Practice" else "Explore",
                                            tile, icon) {
                                            when (topic) {
                                                "Flags", "Capitals" -> {
                                                    practice.configure(PracticeConfig(if (topic == "Flags") PracticeMode.FLAG_TO_COUNTRY else PracticeMode.CAPITAL_TO_COUNTRY))
                                                    nav.visit(Destination.Practice)
                                                }
                                                "Countries" -> { atlasLayer = "Countries"; nav.visit(Destination.Atlas) }
                                                else -> nav.navigate("geography?category=${Uri.encode(topic)}")
                                            }
                                        }
                                    }
                                    TextButton(onClick = { nav.visit(Destination.Atlas) }) { Text("See all Atlas topics") }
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
                            val features = geography.data?.features.orEmpty()
                            val mapContent: @Composable (Modifier) -> Unit = { panel ->
                                AtlasMapPanel(map, catalog.countries, model.camera, model::loadMap, openCountry,
                                    toggleFullScreen = { nav.navigate("atlas-map") }, modifier = panel,
                                    startPractice = practiceCountry, addToSet = setCountry,
                                    geographicFeatures = features, openFeature = { nav.navigate("geography/$it") },
                                    selectedLayer = atlasLayer, showHeader = !mapActionInTopBar)
                            }
                            if (wide) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) {
                                    mapContent(Modifier.weight(1.2f).padding(12.dp))
                                    AtlasDirectory(catalog, studiedCountries, model::loadCatalog, openCountry,
                                        features, map.geometry, atlasLayer, { atlasLayer = it }, { nav.navigate("geography/$it") },
                                        Modifier.weight(1f), model.camera.scope,
                                        onFlashcards = { nav.navigate("flashcards") },
                                        onGeography = openGeography, onCompare = { nav.navigate("country-compare") })
                                }
                            } else {
                                AtlasDirectory(catalog, studiedCountries, model::loadCatalog, openCountry,
                                    features, map.geometry, atlasLayer, { atlasLayer = it }, { nav.navigate("geography/$it") },
                                    scope = model.camera.scope, onFlashcards = { nav.navigate("flashcards") },
                                    onGeography = openGeography, onCompare = { nav.navigate("country-compare") }) {
                                    mapContent(Modifier)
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
                                study = {
                                    if (feature != null) model.markStudied(buildSet {
                                        add(skill)
                                        add("feature.$id.identity")
                                        if (feature.maps.isNotEmpty()) add("feature.$id.location")
                                        if (feature.elevationM != null) add("feature.$id.elevation")
                                        if (feature.lengthKm != null) add("feature.$id.length")
                                        if (feature.mappedAreaKm2 != null) add("feature.$id.mappedArea")
                                    })
                                },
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
                                showHeader = !mapActionInTopBar,
                                selectedLayer = atlasLayer,
                                geographicFeatures = geography.data?.features.orEmpty(),
                                openFeature = { nav.navigate("geography/$it") },
                            )
                        }
                        composable("country/{code}") { detail ->
                            LaunchedEffect(Unit) { model.loadGeography(); model.loadMap() }
                            val country = catalog.countries.firstOrNull { it.code == detail.arguments?.getString("code") }
                            Page {
                                TextButton(onClick = { nav.popBackStack() }) { Text("Back to Atlas") }
                                if (country == null) CatalogStatus(catalog, model::loadCatalog) else {
                                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(Modifier.fillMaxWidth().padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally) {
                                            CountryFlag(country.code, Modifier.size(104.dp, 65.dp), description = "Flag of ${country.name}")
                                            Text(country.name, Modifier.fillMaxWidth().semantics { heading() },
                                                style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                                            Text(listOf(country.subregion, country.continent).distinct().joinToString(" · "),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                                            Text(country.capital, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                                        }
                                    }
                                    map.geometry?.let { geometry ->
                                        QuizMap(geometry, setOf("c:${country.continent}"), catalog.countries,
                                            MapHighlights(selection = country.code), focusCodes = setOf(country.code),
                                            viewport = Modifier.fillMaxWidth().height(208.dp),
                                            onSelect = { code -> if (code != country.code) nav.navigate("country/$code") })
                                    } ?: if (map.failed) {
                                        TextButton(onClick = model::loadMap) { Text("Retry map") }
                                    } else Text("Opening the country map.")
                                    val profileSkills = setOf("name", "location", "flag", "continent", "subregion")
                                        .mapTo(mutableSetOf()) { "country.${country.code}.$it" }
                                    if (studied.orEmpty().containsAll(profileSkills)) {
                                        Button(onClick = {
                                            practice.configure(PracticeConfig(PracticeMode.FIND_COUNTRY, countryCodes = setOf(country.code)))
                                            nav.visit(Destination.Practice)
                                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Practice this country") }
                                    } else {
                                        Button(onClick = { model.markStudied(profileSkills) }, enabled = map.geometry != null,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Mark country studied") }
                                    }
                                    OutlinedButton(onClick = { nav.navigate("country-compare") },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Compare countries") }
                                    Text("At a glance", style = MaterialTheme.typography.titleLarge)
                                    if (country.fact.isNotBlank()) StudyCard { Text(country.fact) }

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
                                                    Text("Density ${format.format(population / landKm2)} people/km² of land (population ÷ land area)")
                                                }
                                                if (neighbors.isNotEmpty()) Text("Mapped land neighbors · ${neighbors.joinToString(", ")}")
                                                if (population != null || landKm2 != null) Text(
                                                    "World Bank · World Development Indicators, ${data.year} observations",
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                                val facts = buildSet {
                                                    if (population != null) add("country.${country.code}.population")
                                                    if (landKm2 != null) add("country.${country.code}.area")
                                                    if (population != null && landKm2 != null && landKm2 > 0) add("country.${country.code}.density")
                                                    if (neighbors.isNotEmpty()) add("country.${country.code}.neighbors")
                                                }
                                                if (facts.isNotEmpty()) {
                                                    val saved = studied.orEmpty().containsAll(facts)
                                                    TextButton(onClick = { model.markStudied(facts) }, enabled = !saved) {
                                                        Text(if (saved) "Geography facts studied" else "Mark geography facts studied")
                                                    }
                                                }
                                            }
                                        }
                                        data.territories[country.code]?.let { details ->
                                            StudyCard {
                                                Text("Languages and time zones", style = MaterialTheme.typography.titleMedium)
                                                val languageName: (String) -> String = { tag ->
                                                    Locale.forLanguageTag(tag.replace('_', '-')).displayName.ifBlank { tag }
                                                }
                                                if (details.officialLanguages.isNotEmpty()) {
                                                    Text("Official languages · ${details.officialLanguages.joinToString(", ", transform = languageName)}")
                                                }
                                                if (details.regionalOrDeFactoLanguages.isNotEmpty()) {
                                                    Text("Regional or de facto · ${details.regionalOrDeFactoLanguages.joinToString(", ", transform = languageName)}")
                                                }
                                                if (details.currencies.isNotEmpty()) {
                                                    Text("Currencies (${data.currencyDate}) · ${details.currencies.joinToString(", ")}")
                                                }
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

                                }
                            }
                        }
                        composable(Destination.Practice.name) {
                            LegacyPracticeScreen(catalog.countries, map, model::loadMap, practice, profile, studied,
                                nextAction = recommendation.action, onNext = followRecommendation,
                                openStudy = { facts ->
                                    nav.navigate("focused-study/${Uri.encode(facts.joinToString("|"))}?day=-1") {
                                        launchSingleTop = true
                                    }
                                },
                                openResumeStudy = { roundId, facts ->
                                    nav.navigate("focused-study/${Uri.encode(facts.joinToString("|"))}?round=${Uri.encode(roundId)}") {
                                        launchSingleTop = true
                                    }
                                }) {
                                nav.navigate("learning/${StudyPage.NOTEBOOK.name}")
                            }
                        }
                        composable("learning/{page}") { learningEntry ->
                            val page = StudyPage.entries.firstOrNull { it.name == learningEntry.arguments?.getString("page") } ?: StudyPage.MAP
                            val studyRows by practice.insights.collectAsStateWithLifecycle(initialValue = null)
                            LearningStudio(page, catalog.countries, studyRows, skillProgress, exposed, reviewDay, map,
                                studied = studied.orEmpty().toSet(), markStudied = model::markStudied,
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
                            Progress(studied?.count { it.endsWith(".capital") }, merged, history, badges, reviewSchedule,
                                assignments, rewards, reviewDay, assignmentDay, catalog.countries, skillProgress,
                                next = recommendation.action, actNext = followRecommendation,
                                openSkills = { nav.navigate("skill-progress") },
                                openLearning = { nav.navigate("learning/${it.name}") },
                                canReplay = catalog.countries.isNotEmpty() && !practiceBusy && run?.done != false,
                                replay = { id ->
                                    practice.replay(catalog.countries, id)
                                    nav.visit(Destination.Practice)
                                },
                            )
                        }
                        composable("focused-study/{facts}?day={day}&round={round}", arguments = listOf(
                            navArgument("day") { type = NavType.LongType; defaultValue = -1L },
                            navArgument("round") { type = NavType.StringType; nullable = true; defaultValue = null },
                        )) { destination ->
                            val ids = destination.arguments?.getString("facts").orEmpty().split('|').filter(String::isNotBlank)
                            val originDay = destination.arguments?.getLong("day") ?: -1L
                            val resumeId = destination.arguments?.getString("round")
                            FocusedStudyScreen(ids, catalog.countries, geography.data, map, studied,
                                when {
                                    resumeId != null -> "Return to saved round"
                                    originDay >= 0 -> "Return to Daily Puzzle"
                                    else -> "Return to setup"
                                },
                                model::loadGeography, model::loadMap, model::markStudied) {
                                if (originDay >= 0 && originDay != assignmentDay) {
                                    nav.previousBackStackEntry?.savedStateHandle?.set("puzzle-day-changed", true)
                                }
                                nav.popBackStack()
                                if (resumeId != null) practice.resumeStored(catalog.countries, resumeId)
                            }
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
                                    if (kind == DailyKind.PUZZLE && assignment == null) {
                                        // Teach a neutral set; never look up or expose the puzzle's hidden target.
                                        val facts = catalog.countries.asSequence().filter { it.continent.isNotBlank() }
                                            .sortedBy { it.code }.take(3).map { "country.${it.code}.location" }.toList()
                                        if (facts.isNotEmpty()) {
                                            widgetEntry = false
                                            nav.navigate("focused-study/${Uri.encode(facts.joinToString("|"))}?day=$assignmentDay") {
                                                launchSingleTop = true
                                            }
                                        }
                                    } else nav.navigate("daily/${DailyKind.LESSON.name}") { launchSingleTop = true }
                                },
                                dayChanged = destination.savedStateHandle.get<Boolean>("puzzle-day-changed") == true,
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
                            SkillProgressPage(catalog.countries, geography.data?.features.orEmpty(), skillProgress, exposed, StudiedFacts(studied.orEmpty()), reviews, reviewDay,
                                reviewReady, openReview, back = { nav.popBackStack() })
                        }
                        composable("Profile") {
                            Preferences(profile, model::rename, model::setTheme, model::setQuizSound, model::setAutoAdvance,
                                model::setDailyGoal, model::setDailyFocus, model::setReminder, model.backup) {
                                practice.reloadAfterBackup(catalog.countries)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Keep full tab labels at the system font size instead of breaking individual words. */
@Composable
private fun TextTabNavigation(active: Destination, visit: (Destination) -> Unit, columns: Int) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(colors.surface).navigationBarsPadding().padding(horizontal = 6.dp)) {
        Destination.entries.chunked(columns).forEach { group ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                group.forEach { destination ->
                    val isCurrent = active == destination
                    TextButton(
                        onClick = { visit(destination) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics {
                            role = Role.Tab
                            selected = isCurrent
                        },
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = if (isCurrent) colors.secondaryContainer else Color.Transparent,
                            contentColor = if (isCurrent) colors.onSecondaryContainer else colors.onSurface,
                        ),
                    ) {
                        val showIcon = columns < Destination.entries.size
                        if (showIcon) Icon(painterResource(destination.icon), null, Modifier.size(18.dp))
                        Text(destination.label, Modifier.padding(start = if (showIcon) 6.dp else 0.dp),
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AtlasDirectory(
    catalog: CatalogState,
    studiedCountries: Set<String>,
    retry: () -> Unit,
    select: (Country) -> Unit,
    features: List<GeographyFeature>,
    geometry: com.ryaneid.atlascraft.nativev2.domain.AtlasGeometry?,
    layer: String?,
    chooseLayer: (String?) -> Unit,
    openFeature: (String) -> Unit,
    modifier: Modifier = Modifier,
    scope: String = "",
    onFlashcards: () -> Unit,
    onGeography: (String) -> Unit,
    onCompare: () -> Unit,
    map: (@Composable () -> Unit)? = null,
) {
    val mapFirst = LocalDensity.current.fontScale >= 1.5f
    var query by rememberSaveable { mutableStateOf("") }
    var hideNames by rememberSaveable { mutableStateOf(false) }
    var hideFlags by rememberSaveable { mutableStateOf(false) }
    var layerPicker by rememberSaveable { mutableStateOf(false) }
    var layerQuery by rememberSaveable { mutableStateOf("") }
    val layers = remember(features) {
        listOf("Countries") + features.flatMap { listOfNotNull(it.category, it.collection) }
            .distinct().sorted()
    }
    val results = remember(catalog.countries, query, scope, layer) {
        if (layer == null || layer == "Countries") catalog.countries.filter { it.inScope(scope) && it.matches(query) }
        else emptyList()
    }
    val featureResults = remember(features, query, layer, scope, geometry) {
        val term = normalize(query)
        if (layer == "Countries" || (layer == null && term.isEmpty())) emptyList()
        else features.filter { feature ->
            atlasLayerMatches(feature, layer) && atlasFeatureInScope(feature, geometry, scope) &&
                (term.isEmpty() || normalize(feature.name).contains(term))
        }.let { if (term.isEmpty()) it else it.sortedBy { feature -> normalize(feature.name) != term } }
    }
    LazyColumn(
        modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                    label = { Text("Search countries, capitals or regions") },
                    placeholder = { Text("Search the Atlas, including features") }, singleLine = true,
                    trailingIcon = if (query.isNotEmpty()) {
                        { TextButton(onClick = { query = "" }) { Text("Clear") } }
                    } else null,
                )
                if (query.isBlank()) {
                    if (mapFirst) map?.invoke()
                    OutlinedButton(onClick = { layerQuery = ""; layerPicker = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(if (layer == null) "Map layers · All features" else "Map layers · $layer")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onGeography("Rivers") }) { Text("Rivers") }
                        TextButton(onClick = { onGeography("Mountain ranges") }) { Text("Mountain ranges") }
                        TextButton(onClick = { onGeography(layer?.takeUnless { it == "Countries" }.orEmpty()) }) {
                            Text("Geography directory")
                        }
                    }
                    if (!mapFirst) map?.invoke()
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onFlashcards) { Text("Flashcards") }
                        OutlinedButton(onClick = onCompare) { Text("Compare countries") }
                    }
                    TextButton(onClick = { onGeography("3D expeditions") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("3D expeditions") }
                }
                Text(when {
                    query.isNotBlank() -> "Search results"
                    layer == null || layer == "Countries" -> "Browse countries"
                    else -> "Browse $layer"
                },
                    style = MaterialTheme.typography.titleLarge)
                if (layer == null || layer == "Countries") {
                    if (query.isBlank()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = hideNames, onClick = { hideNames = !hideNames }, label = { Text("Hide names") })
                            FilterChip(selected = hideFlags, onClick = { hideFlags = !hideFlags }, label = { Text("Hide flags") })
                        }
                    }
                    if (catalog.countries.isEmpty()) CatalogStatus(catalog, retry)
                    else if (results.isNotEmpty()) Text(when (results.size) {
                        1 -> "1 country"
                        else -> "${results.size} countries"
                    }, style = MaterialTheme.typography.bodySmall)
                }
                if (featureResults.isNotEmpty()) Text(
                    if (featureResults.size == 1) "1 geographic feature" else "${featureResults.size} geographic features",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (results.isEmpty() && featureResults.isEmpty() && catalog.countries.isNotEmpty()) {
                    Text("Try a different search, region, or map layer.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(results, key = { "country-${it.code}" }) { country ->
            Card(onClick = { select(country) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!hideFlags || query.isNotBlank()) CountryFlag(country.code, Modifier.size(36.dp, 26.dp),
                        if (hideNames && query.isBlank()) null else "Flag of ${country.name}")
                    Column(Modifier.weight(1f)) {
                        val revealName = !hideNames || query.isNotBlank()
                        Text(if (revealName) country.name else "Reveal country", style = MaterialTheme.typography.titleMedium)
                        if (revealName) Text(country.capital, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (country.code in studiedCountries && revealName) Text("Studied",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("›", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        items(featureResults, key = { "feature-${it.id}" }) { feature ->
            Card(onClick = { openFeature(feature.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(34.dp).clip(MaterialTheme.shapes.small).background(subjectSurface(feature.category)),
                        contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.ic_nav_atlas), null,
                            Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface) }
                    Column(Modifier.weight(1f)) {
                        Text(feature.name, style = MaterialTheme.typography.titleMedium)
                        val region = feature.region?.takeUnless { it.isBlank() || it.equals(feature.category, ignoreCase = true) }
                        val subtitle = if (region == null) feature.category else "${feature.category} · $region"
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
    if (layerPicker) ModalBottomSheet(onDismissRequest = { layerPicker = false }) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.78f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Map layers", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(layerQuery, { layerQuery = it }, Modifier.fillMaxWidth(),
                label = { Text("Find a layer") }, singleLine = true)
            val options = listOf("All features") + layers
            val filtered = options.filter { normalize(it).contains(normalize(layerQuery)) }
            if (filtered.isEmpty()) Text("No layers match. Try a shorter search.")
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(filtered) { name ->
                    val choice = name.takeUnless { it == "All features" }
                    FilterChip(selected = layer == choice,
                        label = { Text(name, Modifier.padding(vertical = 8.dp)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        onClick = { chooseLayer(choice); layerPicker = false })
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
private fun HomeShortcut(title: String, summary: String, modifier: Modifier, icon: String, open: () -> Unit) {
    Card(onClick = open, modifier = modifier.heightIn(min = 88.dp),
        colors = CardDefaults.cardColors(containerColor = subjectSurface(title), contentColor = MaterialTheme.colorScheme.onSurface)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(icon, style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.clearAndSetSemantics {})
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Eyebrow(title: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(title.uppercase(Locale.ROOT), color = color, style = MaterialTheme.typography.labelSmall)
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val colors = listOf(
        MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.secondaryContainer,
        androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, .55f),
        MaterialTheme.colorScheme.primary,
    )
    fun date(day: Long) = dateFormat.format(Date(day * 86_400_000L))
    fun detail(day: Long): String {
        val earned = byDay[day].orEmpty()
        return if (earned.isEmpty()) "No completed activity" else "${count(day)} activities · ${earned.sumOf { it.xp }} XP earned"
    }
    Text("Activity calendar", style = MaterialTheme.typography.titleMedium)
    Text("${date(first)} – ${date(today)}", style = MaterialTheme.typography.bodySmall)
    // Color gives an overview only. The date picker and date controls expose the
    // same complete history as text without requiring taps on tightly spaced cells.
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (LocalDensity.current.fontScale <= 1.3f) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { letter ->
                Box(Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                    Text(letter, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        repeat(8) { week ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(7) { weekday ->
                    val day = first + 7 * week + weekday
                    val tint = if (day <= today) colors[count(day).coerceAtMost(3)] else Color.Transparent
                    Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(3.dp)).background(tint))
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Less", style = MaterialTheme.typography.labelSmall)
        colors.forEach { Box(Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)).background(it)) }
        Text("More", style = MaterialTheme.typography.labelSmall)
    }
    Text(date(selected), style = MaterialTheme.typography.titleSmall)
    Text(detail(selected), style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { selected-- }, enabled = selected > first,
            modifier = Modifier.heightIn(min = 48.dp)) { Text("Previous day") }
        TextButton(onClick = { selected++ }, enabled = selected < today,
            modifier = Modifier.heightIn(min = 48.dp)) { Text("Next day") }
        OutlinedButton(onClick = { pickingDate = true },
            modifier = Modifier.heightIn(min = 48.dp)) { Text("Choose date") }
    }
    if (pickingDate) ModalBottomSheet(onDismissRequest = { pickingDate = false }) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.78f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Activity by date", style = MaterialTheme.typography.titleLarge)
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items((today downTo first).toList(), key = { it }) { day ->
                    FilterChip(selected = day == selected, onClick = { selected = day; pickingDate = false },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), label = {
                            Column(Modifier.padding(vertical = 7.dp)) {
                                Text(date(day), style = MaterialTheme.typography.titleSmall)
                                Text(detail(day), style = MaterialTheme.typography.bodySmall)
                            }
                        })
                }
            }
        }
    }
}

@Composable
private fun Progress(
    studiedCount: Int?, totals: AttemptTotals?, history: List<PracticeHistoryRow>, badges: List<String>, reviewSchedule: ReviewScheduleSummary,
    assignments: List<DailyAssignment>, rewards: List<DailyReward>, today: Long, assignmentDay: Long,
    countries: List<Country>, skills: Map<String, RecallState>,
    next: String, actNext: () -> Unit,
    openSkills: () -> Unit, openLearning: (StudyPage) -> Unit, canReplay: Boolean, replay: (String) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Eyebrow("Your journey")
                Heading("Look how far you’ve come.")
            }
        }
        item {
            StudyCard {
                Text("Next for you", style = MaterialTheme.typography.titleMedium)
                Button(onClick = actNext, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(next) }
                if (next != NextLearningAction.START_PATH.action) {
                    TextButton(onClick = { openLearning(StudyPage.PATHS) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Learning paths")
                    }
                }
                if (reviewSchedule.dueCount > 0 || reviewSchedule.nextDay != null) {
                    var explainReview by rememberSaveable { mutableStateOf(false) }
                    if (reviewSchedule.dueCount > 0) {
                        Text("Due for review: ${reviewSchedule.dueCount}")
                    } else {
                        val nextDay = reviewSchedule.nextDay
                        if (nextDay != null && nextDay in 0L..3_652_058L) {
                            val formatter = remember {
                                SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).apply {
                                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                                }
                            }
                            Text("Next review: ${formatter.format(Date(nextDay * 86_400_000L))}")
                        }
                    }
                    TextButton(onClick = { explainReview = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Why this review?")
                    }
                    if (explainReview) {
                        AlertDialog(
                            onDismissRequest = { explainReview = false },
                            title = { Text("Why this review?") },
                            text = { Text("Reviews start with studied skills that are overdue. A correct answer when a skill is due can lengthen the wait until the next review. Hints and skipped answers do not advance it.") },
                            confirmButton = { TextButton(onClick = { explainReview = false }) { Text("Done") } },
                        )
                    }
                }
            }
        }
        item {
            val longest = activityStreak(rewards.map { it.day }, today)
            HybridGrid(
                listOf("Day streak" to longest.current, "XP" to rewards.sumOf { it.xp }, "Badges" to badges.size),
                limit = 3, minTileDp = 84f,
            ) { (label, value), tile ->
                Card(tile, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(value.toString(), style = MaterialTheme.typography.titleLarge)
                        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        item {
            StudyCard {
                Text("World mastery", style = MaterialTheme.typography.titleLarge)
                Text("Measured recall by skill")
                MasteryRows(countries, skills, today)
                OutlinedButton(onClick = { openLearning(StudyPage.MAP) },
                    modifier = Modifier.fillMaxWidth()) { Text("Open mastery map") }
            }
        }
        item { StudyCard { ActivityCalendar(rewards, today) } }
        item {
            StudyCard {
                Text("Learning tools", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = openSkills) { Text("Skill progress and answers") }
                StudyPage.entries.filter { it != StudyPage.MAP && it != StudyPage.PATHS }.forEach { page ->
                    TextButton(onClick = { openLearning(page) }) { Text(page.label) }
                }
            }
        }
        item {
            StudyCard {
                Text("Daily learning", style = MaterialTheme.typography.titleMedium)
                DailyOverview(assignments.filter { it.day == assignmentDay }, rewards, today)
                Text("Longest streak · ${activityStreak(rewards.map { it.day }, today).longest} days")
                if (studiedCount == null || totals == null) {
                    Text("Opening progress.")
                } else {
                    Text("Capitals studied: $studiedCount")
                    Text("Answers: ${totals.total} · Correct: ${totals.correct}")
                }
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
    countries: List<Country>, features: List<GeographyFeature>, progress: Map<String, RecallState>, exposed: Set<String>, studied: StudiedFacts, reviews: List<SkillReview>,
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
                Text(state.reviewEvidenceLabel(today, id in studied))
                if (state.status(today, id in studied) == LearningStatus.MASTERED) Text("Mastered")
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
                Text(if (answer.assisted) "$label with assistance" else label)
                Text("Answer: ${answer.expected}")
                answer.submitted?.let { Text("You answered: $it") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Preferences(
    profile: ProfilePreferences, save: (String) -> Unit, setTheme: (ThemeChoice) -> Unit,
    setQuizSound: (Boolean) -> Unit, setAutoAdvance: (Boolean) -> Unit, setDailyGoal: (Int) -> Unit,
    setDailyFocus: (DailyFocus) -> Unit, setReminder: (Int?) -> Unit, backup: BackupStore,
    onRestored: () -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    Page {
        Eyebrow("Make it yours")
        Heading("Preferences")
        StudyCard {
            Text("Local profile", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = draft ?: profile.name, onValueChange = { if (it.length <= 32) draft = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Display name") }, singleLine = true,
            )
            Button(onClick = { draft?.let(save) }, enabled = draft != null && draft != profile.name) { Text("Save name") }
        }
        StudyCard {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Text("Choose a theme or follow Android.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChoice.entries.forEach { choice ->
                    FilterChip(selected = profile.theme == choice, onClick = { setTheme(choice) },
                        label = { Text(choice.label) })
                }
            }
        }
        StudyCard {
            Text("Practice preferences", style = MaterialTheme.typography.titleMedium)
            ProfileSwitch("Quiz sound", profile.quizSound, setQuizSound)
            ProfileSwitch("Auto-advance quiz questions", profile.autoAdvance, setAutoAdvance)
            Text("Offline pronunciation is available in supported country profiles.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StudyCard {
            Text("Daily focus", style = MaterialTheme.typography.titleMedium)
            var chooseFocus by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { chooseFocus = true }) { Text(profile.dailyFocus.label) }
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dailyGoals.forEach { goal ->
                    FilterChip(selected = profile.dailyGoal == goal, onClick = { setDailyGoal(goal) }, label = { Text(goal.toString()) })
                }
            }
        }
        ReminderSettings(profile.reminderMinute, setReminder)
        StudyCard {
            Text("Home-screen widget", style = MaterialTheme.typography.titleMedium)
            Text("Long-press your Android home screen, open Widgets, then choose AtlasCraft. Tap the widget once to start or resume.")
        }
        Text("Data and privacy", style = MaterialTheme.typography.titleLarge)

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
private fun Heading(title: String) = Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
