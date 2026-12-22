package com.ryaneid.atlascraft.nativev2.ui

import android.net.Uri
import com.ryaneid.atlascraft.nativev2.ui.rooms.ROADMAP_DIRECTORY
import com.ryaneid.atlascraft.nativev2.ui.rooms.ROADMAP_ROUTE
import com.ryaneid.atlascraft.nativev2.ui.rooms.ROADMAP_ROUND_ROUTE
import com.ryaneid.atlascraft.nativev2.ui.rooms.StudyRoadmapDirectory
import com.ryaneid.atlascraft.nativev2.ui.rooms.StudyRoadmapScreen
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.DailyAssignment
import com.ryaneid.atlascraft.nativev2.data.isFeaturedPuzzleSnapshot
import com.ryaneid.atlascraft.nativev2.data.questionSnapshot
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.FeatureRegionCoverage
import com.ryaneid.atlascraft.nativev2.domain.LearningActionInputs
import com.ryaneid.atlascraft.nativev2.domain.NextLearningAction
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.RecallState
import com.ryaneid.atlascraft.nativev2.domain.StudiedFacts
import com.ryaneid.atlascraft.nativev2.domain.activityStreak
import com.ryaneid.atlascraft.nativev2.domain.canonicalFeatureId
import com.ryaneid.atlascraft.nativev2.domain.exposedSkills
import com.ryaneid.atlascraft.nativev2.domain.hasStudiedPeak
import com.ryaneid.atlascraft.nativev2.domain.highestWorldPeaks
import com.ryaneid.atlascraft.nativev2.domain.localReviewDay
import com.ryaneid.atlascraft.nativev2.domain.nextLearningAction
import com.ryaneid.atlascraft.nativev2.domain.reviewScheduleSummary
import com.ryaneid.atlascraft.nativev2.ui.rooms.CatalogRoomMenu
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomDirectory
import com.ryaneid.atlascraft.nativev2.ui.rooms.catalogRoomFor
import com.ryaneid.atlascraft.nativev2.ui.rooms.catalogRooms
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.CHALLENGE_LEARN
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.CHALLENGE_PRACTICE
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.CHALLENGE_SETUP
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.ChallengeMenu
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.ChallengeSurface
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.challengeRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.challenges.specialChallengeModes
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.COUNTRY_PRACTICE
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.COUNTRY_SETUP
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.CountryPracticeRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.CountryRoomSurface
import com.ryaneid.atlascraft.nativev2.ui.rooms.countries.countryRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.deckRooms
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.MOUNTAIN_LEARN
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.MOUNTAIN_PRACTICE
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.MOUNTAIN_SETUP
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.MountainLearningRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.MountainPracticeRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.MountainRoomSurface
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.mountainCategories
import com.ryaneid.atlascraft.nativev2.ui.rooms.mountains.mountainRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.roomDirectory
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.FACT_LEARN
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.FACT_PRACTICE
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.FACT_SETUP
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.WorldFactLearning
import com.ryaneid.atlascraft.nativev2.ui.rooms.worldfacts.worldFactRoom
import com.ryaneid.atlascraft.nativev2.widget.AtlasWidget
import com.ryaneid.atlascraft.nativev2.widget.WidgetRoute
import com.ryaneid.atlascraft.nativev2.widget.scheduleReminder
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val ATLAS_REFERENCE = "learn/reference"
private const val PRACTICE_TOOLS = "practice/tools"

private fun NavHostController.openScopedRoom(route: String, region: String) {
    navigate(route)
    currentBackStackEntry?.savedStateHandle?.set(ROOM_SCOPE, region)
}

private fun geographyRoute(category: String, region: String = "") =
    "geography?category=" + Uri.encode(category) + "&region=" + Uri.encode(region)

private fun featureRoute(
    id: String, subject: String = "", region: String = "", peakStudy: Boolean = false,
    visit: GeographyVisit = GeographyVisit.STUDY,
) = "geography/" + Uri.encode(id) + "?peakStudy=$peakStudy&subject=" + Uri.encode(subject) +
    "&region=" + Uri.encode(region) + "&visit=" + visit.name

private enum class Destination(val label: String, val icon: Int) {
    Home("Dashboard", R.drawable.ic_nav_home),
    Atlas("Learn", R.drawable.ic_nav_atlas),
    Practice("Practice", R.drawable.ic_nav_practice),
    Progress("Stats", R.drawable.ic_nav_progress),
}

private fun NavHostController.visit(destination: Destination, restore: Boolean = true) {
    if (destination == Destination.Home) {
        popBackStack(Destination.Home.name, inclusive = false, saveState = restore)
        return
    }
    navigate(destination.name) {
        popUpTo(Destination.Home.name) { saveState = restore }
        launchSingleTop = true
        restoreState = restore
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
    val completedRoadmap by practice.completedRoadmapLevels.collectAsStateWithLifecycle()
    val geographyBadges by practice.geographyBadges.collectAsStateWithLifecycle()
    val run by practice.run.collectAsStateWithLifecycle()
    val practiceBusy by practice.busy.collectAsStateWithLifecycle()
    val pendingRoomSetup by practice.preset.collectAsStateWithLifecycle()
    val practiceRecovery by practice.blockedRound.collectAsStateWithLifecycle()
    val practiceMessage by practice.message.collectAsStateWithLifecycle()
    val savedRounds by practice.pausedRounds.collectAsStateWithLifecycle()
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
    LaunchedEffect(assignmentDay, assignments, rewards, studied) { AtlasWidget().updateAll(context) }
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
    val destinationRoom = roomDirectory.values.firstOrNull { route in setOf(it.learn, it.practice, it.setup) }
    val roadmapRound = route == ROADMAP_ROUND_ROUTE
    val onPractice = roadmapRound || route in setOf(Destination.Practice.name, PRACTICE_TOOLS) ||
        (destinationRoom != null && route == destinationRoom.setup)
    val showPlaying = onPractice && run != null && (destinationRoom == null || pendingRoomSetup == null)
    val geographyDetailId = entry?.arguments?.getString("id").takeIf { route?.startsWith("geography/") == true }
    val inlineGeographyBack = geographyDetailId?.startsWith("mountain-") == true
    var atlasLayer by rememberSaveable { mutableStateOf<String?>(null) }
    var atlasReferenceQuery by rememberSaveable { mutableStateOf("") }
    var widgetAnimation by remember { mutableStateOf(0) }
    var practiceRestored by remember(practice) { mutableStateOf(false) }
    LaunchedEffect(route, target, run?.row?.id, practiceBusy, practiceRestored, todayAssignments) {
        if (route != null && target != null) {
            val dailyKind = when (target) {
                WidgetRoute.LESSON -> DailyKind.LESSON
                WidgetRoute.PUZZLE -> DailyKind.PUZZLE
                else -> null
            }
            val daily = dailyKind != null
            // A repeated puzzle widget tap should not stack a second Daily page while
            // its focused lesson is already open. Its origin and day remain frozen.
            if (target == WidgetRoute.PUZZLE && route.startsWith("focused-study/") &&
                (entry?.arguments?.getLong("day") ?: -1L) >= 0L) {
                consumeTarget()
                return@LaunchedEffect
            }
            if ((daily || target == WidgetRoute.PRACTICE) && (practiceBusy || !practiceRestored)) return@LaunchedEffect
            val activeRun = practice.run.value?.takeUnless { it.done }
            val requestedSession = dailyKind?.let { kind -> todayAssignments.firstOrNull { it.kind == kind }?.sessionId }
            // A Daily shortcut must not resume an unrelated quiz. A duplicate tap on its
            // own paused round bypasses the Daily page so its navigation cannot pause it again.
            if (activeRun != null && (target == WidgetRoute.PRACTICE || activeRun.row.id == requestedSession)) {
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
                WidgetRoute.PRACTICE -> nav.visit(Destination.Practice)
                WidgetRoute.COUNTRY_STUDY -> if (route != "country-study") {
                    nav.navigate("country-study") { launchSingleTop = true }
                }
                WidgetRoute.REVIEW -> nav.navigate("skill-progress") { launchSingleTop = true }
                WidgetRoute.HOME -> nav.visit(Destination.Home)
                WidgetRoute.ATLAS -> nav.navigate(ATLAS_REFERENCE) { launchSingleTop = true }
            }
        }
    }
    LaunchedEffect(catalog.countries) {
        if (catalog.countries.isNotEmpty()) {
            practice.restore(catalog.countries)
            practiceRestored = true
        }
    }
    LaunchedEffect(route) { if (!onPractice) practice.pause() }
    LaunchedEffect(route, reviewDay) {
        if (!onPractice) practice.shelvePastDaily(reviewDay)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { practice.pause() }
    val fullMap = route == "atlas-map"
    val active = when {
        (destinationRoom != null && route == destinationRoom.learn) || route == "country/{code}" ||
            route == "flashcards" || route == "country-compare" || fullMap ||
            route?.startsWith("geography") == true || route == "featured/{code}" ||
            route == "landmark/{id}" || route == ATLAS_REFERENCE ||
            route == ROADMAP_DIRECTORY || route == ROADMAP_ROUTE -> Destination.Atlas
        (destinationRoom != null && route == destinationRoom.practice) || onPractice -> Destination.Practice
        route in setOf("skill-progress", "Profile", "learning/{page}") -> Destination.Progress
        else -> Destination.entries.firstOrNull { it.name == route } ?: Destination.Home
    }
    val openReview = {
        practice.startReview(catalog.countries)
        nav.visit(Destination.Practice)
    }

    val practiceIme = onPractice && WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val showNavigation = !fullMap && route?.startsWith("geography/") != true && route?.startsWith("daily/") != true &&
        route?.startsWith("focused-study/") != true && !practiceIme && !showPlaying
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
            NextLearningAction.START_PATH -> nav.navigate(ROADMAP_DIRECTORY) { launchSingleTop = true }
            NextLearningAction.DAILY_PUZZLE -> nav.navigate("daily/${DailyKind.PUZZLE.name}") { launchSingleTop = true }
            NextLearningAction.PRACTICE -> nav.visit(Destination.Practice)
        }
    }
    AtlasTheme(profile.theme) {
        BoxWithConstraints {
            val wide = maxWidth >= 720.dp
            val compactText = maxWidth < 420.dp && LocalDensity.current.fontScale >= 1.5f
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
                        showPlaying ->
                            run?.row?.mode?.let(PracticeMode::valueOf)?.let { mode ->
                                destinationRoom?.room?.modeLabel(mode) ?: mode.title
                            } ?: "Practice"
                        route?.startsWith("focused-study/") == true -> "Focused study"
                        route == ROADMAP_DIRECTORY || route == ROADMAP_ROUTE -> if (compactText) "Roadmaps" else "Study roadmaps"
                        roadmapRound -> "Level practice"
                        route == "country-study" -> "Learn countries"
                        route?.startsWith("geography") == true ||
                            (destinationRoom != null && route == destinationRoom.learn) -> "Learn"
                        destinationRoom != null || route == PRACTICE_TOOLS -> "Practice"
                        route == ATLAS_REFERENCE -> "Map reference"
                        route == "country/{code}" -> "Country profile"
                        route == "featured/{code}" -> "Featured places"
                        route == "landmark/{id}" -> "Landmark"
                        route == "Profile" -> "Preferences"
                        fullMap -> "Atlas map"
                        else -> Destination.entries.firstOrNull { it.name == route }?.label
                            ?.takeUnless { route == Destination.Home.name } ?: "AtlasCraft"
                    }
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).statusBarsPadding()
                            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (route != null && !inlineGeographyBack && !(fullMap && mapActionInTopBar) && (Destination.entries.none { it.name == route } ||
                                showPlaying)) {
                            TextButton(onClick = { nav.popBackStack() },
                                modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Back" }) {
                                Text("‹", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        if (widgetAnimation != 0) WidgetArrival(widgetAnimation) { widgetAnimation = 0 }
                        else if (route == Destination.Home.name) Image(painterResource(R.drawable.ic_atlas), null, Modifier.size(28.dp))
                        Text(title, Modifier.weight(1f).padding(vertical = 8.dp),
                            style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                        if (route == ATLAS_REFERENCE && mapActionInTopBar && map.geometry != null) {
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
                            if (route != destination.name) nav.visit(destination, restore = false)
                        }
                        if (shortLandscapeTabs || navColumns < Destination.entries.size) {
                            TextTabNavigation(active, visit, columns = if (shortLandscapeTabs) navColumns else 2,
                                compactLabels = compactText)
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
                                onClick = { if (route != destination.name) nav.visit(destination, restore = false) },
                                icon = { Icon(painterResource(destination.icon), null) },
                                label = { Text(destination.label) },
                            )
                        }
                    }
                    NavHost(
                        nav, startDestination = Destination.Home.name, modifier = Modifier.weight(1f),
                        enterTransition = { fadeIn(tween(durationMillis = 150, delayMillis = 85)) },
                        exitTransition = { fadeOut(tween(durationMillis = 85)) },
                    ) {
                        composable(Destination.Home.name) {
                            var showTopics by rememberSaveable { mutableStateOf(false) }
                            Page {
                                if (catalog.countries.isNotEmpty()) {
                                    val lesson = todayAssignments.firstOrNull { it.kind == DailyKind.LESSON }
                                    val puzzle = todayAssignments.firstOrNull { it.kind == DailyKind.PUZZLE }
                                    val streak = activityStreak(rewards.map { it.day }, assignmentDay).current
                                    Button(onClick = { nav.navigate("country-study") { launchSingleTop = true } },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Learn countries") }
                                    if (recommendation == NextLearningAction.RESUME) {
                                        OutlinedButton(onClick = followRecommendation, enabled = !practiceBusy,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(recommendation.action) }
                                    }
                                    Text("Today", style = MaterialTheme.typography.titleMedium)
                                    HomeShortcut("Daily puzzle", when {
                                        puzzle?.endedAt != null && puzzle.correct == puzzle.total -> "Solved today"
                                        puzzle?.endedAt != null -> "Finished today"
                                        puzzle?.sessionId != null -> "Resume your guesses"
                                        featuredPuzzleStreak > 0 -> "$featuredPuzzleStreak-day puzzle streak"
                                        else -> "Find a country in 5 guesses"
                                    }, Modifier.fillMaxWidth(), featured = true) {
                                        nav.navigate("daily/${DailyKind.PUZZLE.name}")
                                    }
                                    HomeShortcut("Daily challenge", when {
                                        lesson?.endedAt != null -> "${lesson.correct} of ${lesson.total} correct"
                                        lesson?.sessionId != null || (lesson?.guidedCount ?: 0) > 0 -> "Resume today"
                                        else -> "Short study and recall"
                                    }, Modifier.fillMaxWidth()) { nav.navigate("daily/${DailyKind.LESSON.name}") }
                                    if (streak > 0) Text("$streak-day learning streak", style = MaterialTheme.typography.labelMedium)
                                    HomeShortcut("Study roadmaps", "Guided levels by subject", Modifier.fillMaxWidth()) {
                                        nav.navigate(ROADMAP_DIRECTORY) { launchSingleTop = true }
                                    }
                                    if (!studied.isNullOrEmpty()) HomeShortcut("Review what I've learned",
                                        if (dueCount > 0) "$dueCount due to review" else "Practice studied topics",
                                        Modifier.fillMaxWidth(),
                                    ) { openReview() }
                                    TextButton(onClick = { showTopics = !showTopics }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(if (showTopics) "Hide other topics" else "Other topics")
                                    }
                                    if (showTopics) {
                                        val topics = listOf("Flags", "Capitals", "Rivers", "Seven highest peaks",
                                            "Mountain peaks", "Mountain ranges", "Wonders")
                                        HybridGrid(topics, limit = 2) { topic, tile ->
                                            HomeShortcut(topic, if (topic == "Flags" || topic == "Capitals") "Review" else "Explore",
                                                tile) {
                                                if (topic == "Flags" || topic == "Capitals") {
                                                    val mode = if (topic == "Flags") PracticeMode.FLAG_TO_COUNTRY else PracticeMode.CAPITAL_TO_COUNTRY
                                                    practice.configure(PracticeConfig(mode))
                                                    nav.visit(Destination.Practice)
                                                } else if (topic == "Mountain peaks") nav.navigate(MOUNTAIN_LEARN)
                                                else nav.navigate("geography?category=${Uri.encode(topic)}")
                                            }
                                        }
                                        TextButton(onClick = { nav.visit(Destination.Atlas) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Text("See all subjects")
                                        }
                                    }
                                } else CatalogStatus(catalog, model::loadCatalog)
                            }
                        }
                        composable("country-study") {
                            CountryRoomSurface {
                                CountryStudy(catalog.countries, map, studied, model::loadMap, model::markStudied,
                                    openRoom = { nav.navigate(COUNTRY_PRACTICE) },
                                    openCountryProfile = { code -> nav.navigate("country/$code") },
                                ) { region ->
                                    practice.configure(PracticeConfig(PracticeMode.FIND_COUNTRY, scopes = region))
                                    nav.navigate(COUNTRY_SETUP)
                                }
                            }
                        }
                        composable(COUNTRY_PRACTICE) {
                            CountryPracticeRoom(openMode = { mode ->
                                if (!practiceBusy) {
                                    practice.configure(PracticeConfig(mode))
                                    nav.navigate(COUNTRY_SETUP)
                                }
                            }, openLearning = {
                                if (nav.previousBackStackEntry?.destination?.route == "country-study") nav.popBackStack()
                                else nav.navigate("country-study") { launchSingleTop = true }
                            })
                        }
                        composable(Destination.Atlas.name) {
                            RoomDirectory(practice = false, open = { nav.navigate(it) },
                                tool = { nav.navigate(ROADMAP_DIRECTORY) })
                        }
                        composable(ROADMAP_DIRECTORY) {
                            StudyRoadmapDirectory(open = { nav.navigate("roadmap/$it") },
                                openCustom = { nav.navigate("learning/" + StudyPage.PATHS.name) })
                        }
                        composable(ROADMAP_ROUTE) { destination ->
                            val subject = roomDirectory[destination.arguments?.getString("room")] ?: return@composable
                            StudyRoadmapScreen(subject, catalog.countries, geography.data, geography.failed, map,
                                studied, completedRoadmap, practiceBusy, run?.done == false, model::loadGeography,
                                model::loadMap, model::markStudied,
                                openCustom = { nav.navigate(subject.learn) },
                                resumeRound = { if (practice.resumePlaying()) nav.navigate(Destination.Practice.name) },
                                start = { level, done ->
                                    practice.startRoadmap(catalog.countries, level) { problem ->
                                        done(problem)
                                        if (problem == null && nav.currentBackStackEntry?.id == destination.id) {
                                            nav.navigate("roadmap-round/${subject.room.key}")
                                        }
                                    }
                                })
                        }
                        composable(ROADMAP_ROUND_ROUTE) { destination ->
                            val subject = roomDirectory[destination.arguments?.getString("room")] ?: return@composable
                            if (run == null) {
                                Box(Modifier.fillMaxSize().padding(16.dp)) {
                                    Text(if (practiceBusy || !practiceRestored) "Restoring your level." else "Return to the roadmap to resume.")
                                }
                            } else {
                                LegacyPracticeScreen(catalog.countries, map, model::loadMap, practice, profile, studied,
                                    nextAction = "Back to roadmap", onNext = { nav.popBackStack() },
                                    openStudy = {}, openResumeStudy = { _, _ -> },
                                    room = subject.room, roomForMode = { subject.room },
                                    openSubject = { false }, openNotebook = {},
                                    returnToRoadmap = { nav.popBackStack() })
                            }
                        }
                        fun NavGraphBuilder.challengePage(path: String, learning: Boolean) {
                            composable(path) {
                                val replayId = assignments.firstOrNull { it.endedAt != null && it.sessionId != null }?.sessionId
                                val replay: (() -> Unit)? = if (replayId != null && run?.done != false && !practiceBusy) {
                                    {
                                        practice.replay(catalog.countries, replayId)
                                        nav.visit(Destination.Practice)
                                    }
                                } else null
                                ChallengeMenu(lessons = learning, countries = catalog.countries,
                                    daily = { kind -> nav.navigate("daily/" + kind.name) },
                                    mode = { mode, region ->
                                        if (!practiceBusy) {
                                            practice.configure(PracticeConfig(mode, scopes = regionKeys(region)))
                                            nav.navigate(CHALLENGE_SETUP)
                                        }
                                    },
                                    review = openReview,
                                    dailyReview = replay,
                                    hasFinishedDaily = replayId != null,
                                    changeTab = { nav.navigate(CHALLENGE_PRACTICE) },
                                )
                            }
                        }
                        challengePage(CHALLENGE_LEARN, learning = true)
                        challengePage(CHALLENGE_PRACTICE, learning = false)
                        composable(FACT_LEARN) {
                            LaunchedEffect(Unit) { model.loadGeography() }
                            WorldFactLearning(catalog.countries, geography.data, geography.failed, model::loadGeography,
                                studied, model::markStudied) { region -> nav.openScopedRoom(FACT_PRACTICE, region) }
                        }
                        scopedSubjectPracticeRoute(FACT_PRACTICE, worldFactRoom, FACT_SETUP, nav, practice, { practiceBusy }) {
                            nav.navigate(FACT_LEARN) { launchSingleTop = true }
                        }
                        deckRooms.forEach { subject ->
                            composable(subject.learnRoute) { roomEntry ->
                                val region by roomEntry.savedStateHandle.getStateFlow(ROOM_SCOPE, "").collectAsStateWithLifecycle()
                                subject.practice.surface {
                                    Flashcards(catalog.countries, region, studied.orEmpty(), model::introduce,
                                        focusedDeck = subject.deck, banner = subject.banner,
                                        openPractice = { nav.openScopedRoom(subject.practiceRoute, it) },
                                        close = { nav.popBackStack() })
                                }
                            }
                            scopedSubjectPracticeRoute(subject.practiceRoute, subject.practice, subject.setupRoute, nav, practice, { practiceBusy }) { region ->
                                if (nav.previousBackStackEntry?.destination?.route == subject.learnRoute) nav.popBackStack()
                                else nav.openScopedRoom(subject.learnRoute, region)
                            }
                        }
                        catalogRooms.forEach { subject ->
                            composable(subject.learnRoute) {
                                LaunchedEffect(Unit) { model.loadGeography(); model.loadMap() }
                                CatalogRoomMenu(subject, catalog.countries,
                                    availableInRegion = { id, region ->
                                        geography.data?.features?.firstOrNull { it.id == id }?.let { feature ->
                                            FeatureRegionCoverage(catalog.countries, regionKeys(region), map.geometry).contains(feature)
                                        } ?: false
                                    },
                                    category = { category, region -> nav.navigate(geographyRoute(category, region)) },
                                    feature = { id, region -> nav.navigate(featureRoute(id, subject.practice.key, region)) },
                                    practice = { region -> nav.openScopedRoom(subject.practiceRoute, region) })
                            }
                            scopedSubjectPracticeRoute(subject.practiceRoute, subject.practice, subject.setupRoute, nav, practice, { practiceBusy }) {
                                nav.navigate(subject.learnRoute) { launchSingleTop = true }
                            }
                        }
                        composable(MOUNTAIN_LEARN) {
                            MountainLearningRoom(catalog.countries, openCategory = { category, region ->
                                nav.navigate(geographyRoute(category, region))
                            }, openPractice = { region -> nav.openScopedRoom(MOUNTAIN_PRACTICE, region) })
                        }
                        composable(MOUNTAIN_PRACTICE) { roomEntry ->
                            val region by roomEntry.savedStateHandle.getStateFlow(ROOM_SCOPE, "").collectAsStateWithLifecycle()
                            val resume: (() -> Unit)? = if (run?.done == false &&
                                run?.questions?.all { it.mode in mountainRoomSpec.modes } == true) {
                                { if (practice.resumePlaying()) nav.visit(Destination.Practice) }
                            } else null
                            MountainPracticeRoom(openMode = { mode ->
                                if (!practiceBusy) {
                                    practice.configure(PracticeConfig(mode, scopes = regionKeys(region)))
                                    nav.navigate(MOUNTAIN_SETUP)
                                }
                            }, resume = resume, openLearning = {
                                if (nav.previousBackStackEntry?.destination?.route == MOUNTAIN_LEARN) nav.popBackStack()
                                else nav.navigate(MOUNTAIN_LEARN) { launchSingleTop = true }
                            })
                        }
                        composable(ATLAS_REFERENCE) {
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
                            val openListedFeature: (String) -> Unit = { id ->
                                val visit = if (atlasReferenceQuery.isNotBlank()) GeographyVisit.LOOKUP else GeographyVisit.REFERENCE
                                nav.navigate(featureRoute(id, visit = visit))
                            }
                            if (wide) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) {
                                    mapContent(Modifier.weight(1.2f).padding(12.dp))
                                    AtlasDirectory(catalog, studiedCountries, model::loadCatalog, openCountry,
                                        features, map.geometry, atlasLayer, { atlasLayer = it }, openListedFeature,
                                        atlasReferenceQuery, { atlasReferenceQuery = it },
                                        Modifier.weight(1f), model.camera.scope,
                                        onFlashcards = { nav.navigate("flashcards") },
                                        onGeography = openGeography, onCompare = { nav.navigate("country-compare") })
                                }
                            } else {
                                AtlasDirectory(catalog, studiedCountries, model::loadCatalog, openCountry,
                                    features, map.geometry, atlasLayer, { atlasLayer = it }, openListedFeature,
                                        atlasReferenceQuery, { atlasReferenceQuery = it },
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
                        composable("geography?category={category}&region={region}", arguments = listOf(
                            navArgument("category") { defaultValue = "" }, navArgument("region") { defaultValue = "" },
                        )) { page ->
                            LaunchedEffect(Unit) { model.loadGeography() }
                            val studiedPeakIds = remember(geography.data, studied) {
                                val facts = StudiedFacts(studied.orEmpty())
                                highestWorldPeaks(geography.data?.features.orEmpty()).filter { hasStudiedPeak(it.id, facts) }
                                    .mapTo(hashSetOf()) { it.id }
                            }
                            val category = page.arguments?.getString("category").orEmpty()
                            val region = page.arguments?.getString("region").orEmpty()
                            val subject = catalogRoomFor(category)
                            val mountain = category in mountainCategories
                            val launchRegionalPractice: (() -> Unit)? = if (region.isNotBlank() && (subject != null || mountain)) {
                                {
                                    if (!practiceBusy) {
                                        val mode = when (category) {
                                            "Mountain ranges" -> PracticeMode.FIND_RANGE
                                            "Major rivers with reference lengths" -> PracticeMode.ESTIMATE_RIVER_LENGTH
                                            else -> subject?.practice?.modes?.firstOrNull() ?: PracticeMode.FIND_PEAK
                                        }
                                        practice.configure(PracticeConfig(mode, scopes = regionKeys(region)))
                                        nav.navigate(subject?.setupRoute ?: MOUNTAIN_SETUP)
                                    }
                                }
                            } else null
                            val directory: @Composable () -> Unit = {
                                GeographyDirectory(geography, model::loadGeography, back = { nav.popBackStack() },
                                    initialCategory = category, map = map, loadMap = model::loadMap,
                                    studiedPeakIds = studiedPeakIds,
                                    categoryLimit = subject?.allCategories ?: mountainCategories.takeIf { category in it }.orEmpty(),
                                    roomLabel = subject?.label, studyScope = region, countries = catalog.countries,
                                    practiceRegion = launchRegionalPractice,
                                ) { id, inPeakStudy, searched ->
                                    val roomKey = subject?.practice?.key ?: mountainRoomSpec.key.takeIf { mountain }.orEmpty()
                                    val visit = if (inPeakStudy || !searched) GeographyVisit.STUDY else GeographyVisit.LOOKUP
                                    nav.navigate(featureRoute(id, roomKey, region, inPeakStudy, visit))
                                }
                            }
                            when {
                                category in mountainCategories -> MountainRoomSurface(directory)
                                subject != null -> subject.practice.surface(directory)
                                else -> directory()
                            }
                        }
                        composable("geography/{id}?peakStudy={peakStudy}&subject={subject}&region={region}&visit={visit}", arguments = listOf(
                            navArgument("peakStudy") { type = NavType.BoolType; defaultValue = false },
                            navArgument("subject") { defaultValue = "" },
                            navArgument("region") { defaultValue = "" },
                            navArgument("visit") { defaultValue = GeographyVisit.REFERENCE.name },
                        )) { detail ->
                            LaunchedEffect(Unit) {
                                model.loadGeography()
                                model.loadMap()
                            }
                            val id = canonicalFeatureId(detail.arguments?.getString("id").orEmpty())
                            val region = detail.arguments?.getString("region").orEmpty()
                            val feature = geography.data?.features?.firstOrNull { it.id == id }
                            val subjectKey = detail.arguments?.getString("subject")
                            val subject = catalogRooms.firstOrNull {
                                it.practice.key == subjectKey && (id in it.practice.featureIds ||
                                    feature?.category in it.allCategories || id == it.featured?.first || it.related.any { spot -> spot.first == id })
                            } ?: catalogRoomFor(feature?.category)
                            val skill = "feature.$id.${when (feature?.category) {
                                "Wonders" -> "place"
                                "Mountain ranges" -> "location"
                                else -> "identity"
                            }}"
                            val destination = geographicExpedition(id)
                            val localOnly = destination?.localFieldOnly == true || feature.hasMeasuredGridField()
                            val expedition = context.expeditionAction(destination) ?: context.summitDetailAction(id)
                                ?: context.measuredGridAction(feature)
                            val landmark by produceState<CountryLandmark?>(null, id) {
                                value = withContext(Dispatchers.IO) { context.curatedLandmarkById(id) }
                            }
                            val ranked = remember(geography.data, detail, region, catalog.countries, map.geometry) {
                                if (detail.arguments?.getBoolean("peakStudy") != true) emptyList()
                                else {
                                    val peaks = highestWorldPeaks(geography.data?.features.orEmpty()).takeIf { it.size == 7 }.orEmpty()
                                    if (region.isBlank()) peaks else map.geometry?.let { geometry ->
                                        val selected = FeatureRegionCoverage(catalog.countries, regionKeys(region), geometry)
                                        peaks.filter(selected::contains)
                                    }.orEmpty()
                                }
                            }
                            val rank = ranked.indexOfFirst { it.id == id }
                            val step = rank.takeIf { it >= 0 }?.let { index ->
                                PeakStudyStep(index + 1, total = ranked.size, last = index == ranked.lastIndex) {
                                    ranked.getOrNull(index + 1)?.let { next ->
                                        nav.navigate(featureRoute(next.id, subjectKey.orEmpty(), region, peakStudy = true)) {
                                            popUpTo(detail.destination.id) { inclusive = true }
                                        }
                                    } ?: nav.popBackStack()
                                }
                            }
                            val studiedHere = if (step == null) skill in exposed
                                else hasStudiedPeak(id, StudiedFacts(studied.orEmpty()))
                            val detailBody: @Composable () -> Unit = {
                            GeographyDetails(feature, map, catalog.countries, model::loadMap, back = { nav.popBackStack() },
                                studied = studiedHere,
                                visit = GeographyVisit.entries.firstOrNull { it.name == detail.arguments?.getString("visit") }
                                    ?: GeographyVisit.REFERENCE,
                                peakStep = step,
                                focusedExplore = expedition.takeIf { localOnly },
                                explore = expedition.takeUnless { localOnly } ?: feature?.takeIf { it.hasRegionalRelief }?.let {
                                    context.regionalReliefAction(it.id)
                                },
                                exploreLabel = if (expedition != null && !localOnly) "Explore in 3D" else "Explore regional terrain",
                                landmark = landmark,
                                roomLabel = subject?.label,
                                studyScope = region,
                                allowReferenceStudy = id in subject?.practice?.featureIds.orEmpty(),
                                roomOffersPractice = subject == null || feature?.category in subject.allCategories || id in subject.practice.featureIds,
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
                                })
                            }
                            when {
                                feature?.category in mountainCategories -> MountainRoomSurface(detailBody)
                                subject != null -> subject.practice.surface(detailBody)
                                else -> detailBody()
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
                                showHeader = !mapActionInTopBar,
                                selectedLayer = atlasLayer,
                                geographicFeatures = geography.data?.features.orEmpty(),
                                openFeature = { nav.navigate("geography/$it") },
                            )
                        }
                        composable("featured/{code}") { featured ->
                            val code = featured.arguments?.getString("code").orEmpty()
                            val nation = catalog.countries.firstOrNull { it.code == code }
                            LaunchedEffect(code) { model.loadGeography() }
                            val heritage = geography.data?.heritageByCountry?.get(code).orEmpty()
                            val shortlist by produceState<LandmarkShortlist?>(null, code, heritage, geography.data != null, geography.failed) {
                                value = withContext(Dispatchers.IO) {
                                    val result = context.countryLandmarkShortlist(code, heritage)
                                    result.takeIf { it.curated || geography.data != null || geography.failed }
                                }
                            }
                            FeaturedPlacesScreen(nation?.name.orEmpty(), shortlist, heritage, open = { place ->
                                when (place.presentation) {
                                    LandmarkPresentation.REFERENCE -> nav.navigate("landmark/${place.id}")
                                    else -> nav.navigate("geography/${place.id}")
                                }
                            }, openHeritage = { nav.navigate("geography/$it") },
                                retry = if (geography.failed) model::loadGeography else null)
                        }
                        composable("landmark/{id}") { destination ->
                            val id = destination.arguments?.getString("id").orEmpty()
                            val landmark by produceState<CountryLandmark?>(null, id) {
                                value = withContext(Dispatchers.IO) { context.curatedLandmarkById(id) }
                            }
                            Page {
                                val place = landmark
                                if (place == null) Text("Opening the offline place.") else {
                                    Text(place.name, style = MaterialTheme.typography.titleLarge)
                                    LandmarkStory(place, showLocation = true)
                                }
                            }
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
                                    OutlinedButton(onClick = { nav.navigate("featured/${country.code}") },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Featured places") }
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
                        fun NavGraphBuilder.practiceRoute(path: String, room: PracticeRoomSpec? = null) {
                            composable(path) {
                                if (path == Destination.Practice.name && run == null &&
                                    pendingRoomSetup == null && practiceRecovery == null) {
                                    val resume: (() -> Unit)? = savedRounds.firstOrNull()?.takeIf { !practiceBusy }?.let { row ->
                                        { practice.resumeStored(catalog.countries, row.id) }
                                    }
                                    RoomDirectory(practice = true, open = { nav.navigate(it) },
                                        tool = { nav.navigate(PRACTICE_TOOLS) }, status = practiceMessage, resumeRound = resume)
                                } else {
                                    LegacyPracticeScreen(catalog.countries, map, model::loadMap, practice, profile, studied,
                                        nextAction = recommendation.action, onNext = followRecommendation,
                                        openStudy = { facts ->
                                            nav.navigate("focused-study/" + Uri.encode(facts.joinToString("|")) + "?day=-1") {
                                                launchSingleTop = true
                                            }
                                        },
                                        openResumeStudy = { roundId, facts ->
                                            nav.navigate("focused-study/" + Uri.encode(facts.joinToString("|")) + "?round=" + Uri.encode(roundId)) {
                                                launchSingleTop = true
                                            }
                                        }, room = room,
                                        roomForMode = { mode ->
                                            if (mode in specialChallengeModes || mode in challengeRoom.modes) challengeRoom
                                            else roomDirectory.values.firstOrNull { mode in it.room.modes && !it.room.hasFixedCatalog }?.room
                                        },
                                        openSubject = { subject ->
                                            val key = subject.name.lowercase().replace('_', '-')
                                            val subjectRoute = roomDirectory[key]?.practice
                                            if (subjectRoute != null) nav.navigate(subjectRoute)
                                            subjectRoute != null
                                        },
                                        openNotebook = { nav.navigate("learning/" + StudyPage.NOTEBOOK.name) },
                                        returnToRoadmap = run?.row?.setId
                                            ?.takeIf { it.startsWith(com.ryaneid.atlascraft.nativev2.domain.ROADMAP_SESSION_PREFIX) }
                                            ?.removePrefix(com.ryaneid.atlascraft.nativev2.domain.ROADMAP_SESSION_PREFIX)
                                            ?.substringBefore(':')?.takeIf(roomDirectory::containsKey)?.let { key ->
                                                { nav.navigate("roadmap/$key") { launchSingleTop = true } }
                                            })
                                }
                            }
                        }
                        practiceRoute(Destination.Practice.name)
                        practiceRoute(PRACTICE_TOOLS)
                        roomDirectory.values.forEach { practiceRoute(it.setup, room = it.room) }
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
                            LaunchedEffect(Unit) { model.loadGeography() }
                            val studyTotals = remember(studied, catalog.countries, geography.data) {
                                studied?.let { recorded ->
                                    val facts = StudiedFacts(recorded)
                                    val roster = highestWorldPeaks(geography.data?.features.orEmpty())
                                    RoomStudyTotals(
                                        countries = catalog.countries.count { "country." + it.code + ".location" in facts },
                                        capitals = catalog.countries.count { it.capitalSkill in facts },
                                        highestPeaks = roster.takeIf { it.size == 7 }
                                            ?.count { hasStudiedPeak(it.id, facts) },
                                    )
                                }
                            }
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
                            Progress(studyTotals, merged, history, badges, reviewSchedule,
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
                            val body: @Composable () -> Unit = {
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
                            val setup = nav.previousBackStackEntry?.destination?.route
                            val theme = when (setup) {
                                MOUNTAIN_SETUP -> mountainRoomSpec
                                COUNTRY_SETUP -> countryRoomSpec
                                FACT_SETUP -> worldFactRoom
                                CHALLENGE_SETUP -> challengeRoom
                                else -> deckRooms.firstOrNull { it.setupRoute == setup }?.practice
                                    ?: catalogRooms.firstOrNull { it.setupRoute == setup }?.practice
                            }
                            when {
                                theme != null -> theme.surface(body)
                                ids.isNotEmpty() && ids.all { it.startsWith("feature.mountain-") } -> MountainRoomSurface(body)
                                else -> body()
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
                            ChallengeSurface {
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
                        }
                        composable("skill-progress") {
                            val hasPhysicalSkills = exposed.any { it.startsWith("feature.") }
                            LaunchedEffect(hasPhysicalSkills) { if (hasPhysicalSkills) model.loadGeography() }
                            SkillProgressPage(catalog.countries, geography.data?.features.orEmpty(), skillProgress, exposed, StudiedFacts(studied.orEmpty()), reviews, reviewDay,
                                reviewReady, openReview, back = { nav.popBackStack() })
                        }
                        composable("Profile") {
                            Preferences(profile, model::rename, model::setTheme, model::setQuizSound, model::setAutoAdvance,
                                model::setDailyGoal, model::setDailyFocus, model::setReminder, model.backup,
                                openAtlasReference = { nav.navigate(ATLAS_REFERENCE) },
                            ) {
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
private fun TextTabNavigation(active: Destination, visit: (Destination) -> Unit, columns: Int, compactLabels: Boolean) {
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
                            if (compactLabels && destination == Destination.Home) contentDescription = destination.label
                        },
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = if (isCurrent) colors.secondaryContainer else Color.Transparent,
                            contentColor = if (isCurrent) colors.onSecondaryContainer else colors.onSurface,
                        ),
                    ) {
                        val showIcon = columns < Destination.entries.size
                        if (showIcon) Icon(painterResource(destination.icon), null, Modifier.size(18.dp))
                        val label = if (compactLabels && destination == Destination.Home) "Home" else destination.label
                        Text(label, Modifier.padding(start = if (showIcon) 6.dp else 0.dp),
                            style = MaterialTheme.typography.labelMedium)
                    }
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
private fun HomeShortcut(title: String, summary: String, modifier: Modifier, featured: Boolean = false, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(onClick = open, modifier = modifier.heightIn(min = 56.dp),
        colors = CardDefaults.cardColors(containerColor = if (featured) colors.primaryContainer else colors.surface)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(summary, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Text("›", color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics {})
        }
    }
}
