package com.ryaneid.atlascraft.nativev2.ui

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.SubjectPracticeMenu

internal const val ROOM_SCOPE = "learning-region"

internal fun regionKeys(region: String): Set<String> =
    if (region.isBlank()) emptySet() else setOf(region)

internal fun scopedPracticeConfig(mode: PracticeMode, region: String): PracticeConfig =
    PracticeConfig(mode, scopes = regionKeys(region))

/** Room-specific learning return stays with the caller; setup is shared. */
internal fun NavGraphBuilder.scopedSubjectPracticeRoute(
    route: String,
    room: PracticeRoomSpec,
    setupRoute: String,
    nav: NavHostController,
    practice: PracticeViewModel,
    isBusy: () -> Boolean,
    openLearning: (region: String) -> Unit,
) {
    composable(route) { entry ->
        val region by entry.savedStateHandle.getStateFlow(ROOM_SCOPE, "").collectAsStateWithLifecycle()
        SubjectPracticeMenu(room, open = { mode ->
            if (!isBusy()) {
                practice.configure(scopedPracticeConfig(mode, region))
                nav.navigate(setupRoute)
            }
        }, learn = { openLearning(region) })
    }
}
