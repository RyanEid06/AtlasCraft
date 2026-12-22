package com.ryaneid.atlascraft.nativev2.ui.rooms.challenges

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.ui.rooms.StudyRegionControls
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomBanner
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomRow
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone

internal const val CHALLENGE_LEARN = "learn/challenges"
internal const val CHALLENGE_PRACTICE = "practice/challenges"
internal const val CHALLENGE_SETUP = "practice/challenges/setup"

internal val challengeRoom = PracticeRoomSpec(
    "challenges", "Practice challenges", "Challenge modes", "Choose a mixed exam, speed or survival round",
    listOf(PracticeMode.MIXED_EXAM, PracticeMode.TIMED, PracticeMode.SURVIVAL),
    R.drawable.art_challenge_room, { content -> ChallengeSurface(content) }, compactScope = true, previewMap = false,
)

internal val specialChallengeModes = DailyKind.entries.mapTo(mutableSetOf(), DailyKind::mode) +
    setOf(PracticeMode.REVIEW, PracticeMode.DAILY_REPLAY)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFFFB597, 0xFF4C2019),
        primaryContainer = tone(0xFF57392E, 0xFFFFE6D7),
        secondary = tone(0xFFC7C7F2, 0xFF29294B),
        secondaryContainer = tone(0xFF403E63, 0xFFEEECFF),
        background = tone(0xFF201E2D, 0xFFF5EEFF),
        surface = tone(0xFF2C293B, 0xFFF5EEFF),
        surfaceVariant = tone(0xFF3E394F, 0xFFDDD6E7),
        outline = 0xFFAEA1BD, outlineVariant = 0xFF736980,
    ),
    light = RoomColors(
        primary = tone(0xFF813F32, 0xFFFFFFFF),
        primaryContainer = tone(0xFFF8E0D5, 0xFF461F1B),
        secondary = tone(0xFF56547C, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFEEEAF9, 0xFF383052),
        background = tone(0xFFFAF7FC, 0xFF362C40),
        surface = tone(0xFFFFFCFC, 0xFF362C40),
        surfaceVariant = tone(0xFFF1E9F5, 0xFF504356),
        outline = 0xFF816D8B, outlineVariant = 0xFFA795B0,
    ),
)

@Composable
internal fun ChallengeSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)

@Composable
internal fun ChallengeMenu(
    lessons: Boolean, countries: List<Country>, daily: (DailyKind) -> Unit,
    mode: (PracticeMode, String) -> Unit, review: () -> Unit,
    dailyReview: (() -> Unit)?, hasFinishedDaily: Boolean, changeTab: () -> Unit,
) {
    var scope by rememberSaveable { mutableStateOf("") }
    ChallengeSurface {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RoomBanner(R.drawable.art_challenge_room, if (lessons) "Challenge workshop" else "Challenge arcade",
                if (lessons) "Learn a little, then test yourself" else "One daily puzzle. Up to three practice extras.")
            if (lessons) {
                RoomRow("Daily challenge") { daily(DailyKind.LESSON) }
                RoomRow("Skill review", review)
                RoomRow("Open the challenge arcade", changeTab)
            } else {
                RoomRow("Daily puzzle") { daily(DailyKind.PUZZLE) }
                RoomRow("Practice challenges") { daily(DailyKind.EXTRAS) }
                Text("Anytime rounds", style = MaterialTheme.typography.titleMedium)
                StudyRegionControls(countries, scope, choose = { scope = it })
                challengeRoom.modes.forEach { RoomRow(it.title) { mode(it, scope) } }
                RoomRow("Skill review", review)
                if (dailyReview != null) RoomRow("Daily review", dailyReview)
                else {
                    OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Daily review")
                    }
                    Text(if (hasFinishedDaily) "Save your current round to review a daily."
                        else "Finish a daily activity to unlock its review.", style = MaterialTheme.typography.bodySmall)
                }
                RoomRow("Daily challenge") { daily(DailyKind.LESSON) }
            }
        }
    }
}
