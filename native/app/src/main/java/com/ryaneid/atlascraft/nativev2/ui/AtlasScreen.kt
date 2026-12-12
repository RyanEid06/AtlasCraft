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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.data.AttemptTotals
import com.ryaneid.atlascraft.nativev2.data.ProfilePreferences
import com.ryaneid.atlascraft.nativev2.data.ThemeChoice
import com.ryaneid.atlascraft.nativev2.domain.Country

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
fun AtlasScreen(model: AtlasViewModel) {
    val profile by model.profile.collectAsStateWithLifecycle()
    val catalog by model.catalog.collectAsStateWithLifecycle()
    val map by model.map.collectAsStateWithLifecycle()
    val studied by model.introductions.collectAsStateWithLifecycle()
    val totals by model.totals.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(error) {
        error?.let { snackbar.showSnackbar(it); model.dismissError() }
    }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val fullMap = route == "atlas-map"
    val active = if (route == "country/{code}" || fullMap) Destination.Atlas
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
                            val openCountry: (Country) -> Unit = { nav.navigate("country/${it.code}") }
                            if (wide) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) {
                                    AtlasMapPanel(
                                        map, catalog.countries, model.camera, model::loadMap, openCountry,
                                        toggleFullScreen = { nav.navigate("atlas-map") },
                                        modifier = Modifier.weight(1.3f).padding(vertical = 16.dp, horizontal = 12.dp),
                                    )
                                    AtlasDirectory(catalog, model::loadCatalog, openCountry, Modifier.weight(1f), model.camera.scope)
                                }
                            } else {
                                AtlasDirectory(catalog, model::loadCatalog, openCountry, scope = model.camera.scope) {
                                    AtlasMapPanel(
                                        map, catalog.countries, model.camera, model::loadMap, openCountry,
                                        toggleFullScreen = { nav.navigate("atlas-map") },
                                    )
                                }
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
                            val round by model.round.collectAsStateWithLifecycle()
                            Page {
                                Heading("Practice")
                                if (catalog.countries.isEmpty()) CatalogStatus(catalog, model::loadCatalog)
                                else CapitalPractice(round, model::answerCapital, model::nextCapital)
                            }
                        }
                        composable(Destination.Progress.name) { Progress(studied?.size, totals) }
                        composable(Destination.Profile.name) { Profile(profile, model::rename, model::setTheme) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AtlasDirectory(
    catalog: CatalogState,
    retry: () -> Unit,
    select: (Country) -> Unit,
    modifier: Modifier = Modifier,
    scope: String = "",
    map: (@Composable () -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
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
                    Text(country.name, style = MaterialTheme.typography.titleMedium)
                    Text(country.subregion, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
private fun Progress(studiedCount: Int?, totals: AttemptTotals?) {
    Page {
        Heading("Progress")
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
}

@Composable
private fun Profile(profile: ProfilePreferences, save: (String) -> Unit, setTheme: (ThemeChoice) -> Unit) {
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
