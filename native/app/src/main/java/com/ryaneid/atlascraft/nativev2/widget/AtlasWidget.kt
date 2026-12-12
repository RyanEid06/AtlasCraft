package com.ryaneid.atlascraft.nativev2.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.background
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.ryaneid.atlascraft.nativev2.AtlasApplication
import com.ryaneid.atlascraft.nativev2.MainActivity
import com.ryaneid.atlascraft.nativev2.domain.ActivityTime
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import com.ryaneid.atlascraft.nativev2.domain.DailyFocus
import com.ryaneid.atlascraft.nativev2.domain.canonicalSkillId
import com.ryaneid.atlascraft.nativev2.domain.activityStreak
import java.util.Calendar
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

private val small = DpSize(110.dp, 110.dp)
private val wide = DpSize(225.dp, 110.dp)
private val tall = DpSize(225.dp, 165.dp)
private val widgetInk = ColorProvider(day = Color(0xFF14364F), night = Color(0xFF14364F))
private val widgetSurface = ColorProvider(day = Color(0xFFE3F4FD), night = Color(0xFFE3F4FD))

private data class WidgetData(
    val status: WidgetStatus, val streak: Int, val lessonDone: Boolean, val puzzleDone: Boolean, val goal: String,
)

class AtlasWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AtlasWidget()
}

class AtlasWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(small, wide, tall))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as AtlasApplication
        val data = combine(app.preferences.profile, app.practice.assignments(), app.practice.rewards(), app.practice.skillProgress()) {
                profile, assignments, rewards, skills ->
            val time = ActivityTime.now()
            val today = maxOf(time.day, assignments.firstOrNull()?.day ?: time.day, rewards.firstOrNull()?.day ?: time.day)
            val lessonDone = assignments.any { it.day == today && it.kind == DailyKind.LESSON && it.endedAt != null }
            val puzzleDone = assignments.any { it.day == today && it.kind == DailyKind.PUZZLE && it.endedAt != null }
            val active = rewards.any { it.day == time.day }
            val streak = activityStreak(rewards.map { it.day }, time.day).current
            val due = skills.groupBy { canonicalSkillId(it.skillId) }.count { (id, entries) ->
                val current = entries.firstOrNull { it.skillId == id } ?: entries.minBy { it.recall.intervalStep }
                (current.recall.dueDay ?: Long.MAX_VALUE) <= time.day
            }
            val status = widgetStatus(profile.name, Calendar.getInstance().get(Calendar.HOUR_OF_DAY), streak, active,
                missedDay = streak == 0 && rewards.any { it.day < time.day }, lessonDone, puzzleDone, due)
            val unit = if (profile.dailyFocus == DailyFocus.COUNTRIES) "country" else "skill"
            WidgetData(status, streak, lessonDone, puzzleDone, "${profile.dailyGoal} $unit goal")
        }
        val initial = data.first()
        provideContent {
            val state by data.collectAsState(initial)
            AtlasWidgetContent(state)
        }
    }
}

@Composable
private fun AtlasWidgetContent(data: WidgetData) {
    val context = LocalContext.current
    val bounds = LocalSize.current
    val large = bounds.width >= wide.width
    val detailed = bounds.height >= tall.height
    val art = remember(data.status.mood) { earthMascot(data.status.mood) }
    val launch = actionStartActivity(widgetIntent(context, data.status.primary))
    if (!large) {
        Column(
            GlanceModifier.fillMaxSize().background(widgetSurface).cornerRadius(22.dp).padding(7.dp).clickable(launch),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        ) {
            Image(ImageProvider(art), null, GlanceModifier.size(33.dp))
            Text("${data.streak}-day streak", style = TextStyle(color = widgetInk, fontSize = 11.sp, fontWeight = FontWeight.Bold))
            Text(data.status.message, maxLines = 3, style = TextStyle(color = widgetInk, fontSize = 11.sp))
        }
        return
    }
    Column(
        GlanceModifier.fillMaxSize().background(widgetSurface).cornerRadius(22.dp).padding(if (large) 10.dp else 5.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = if (large) Alignment.Horizontal.Start else Alignment.Horizontal.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
            Image(ImageProvider(art), contentDescription = null, modifier = GlanceModifier.size(if (large) 51.dp else 36.dp))
            Column(GlanceModifier.padding(start = if (large) 6.dp else 0.dp)) {
                Text(data.status.message, maxLines = 2,
                    style = TextStyle(color = widgetInk, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                Text(
                    "${data.streak}-day streak · ${if (data.lessonDone) "Goal complete" else data.goal}",
                    maxLines = 1,
                    style = TextStyle(color = widgetInk, fontSize = 12.sp))
            }
        }
        if (detailed) {
            Text("Challenge ${if (data.lessonDone) "complete" else "available"}", style = TextStyle(color = widgetInk, fontSize = 12.sp))
            Text("Puzzle ${if (data.puzzleDone) "complete" else "available"}", style = TextStyle(color = widgetInk, fontSize = 12.sp))
            Row {
                for (route in listOf(WidgetRoute.LESSON, WidgetRoute.PUZZLE, WidgetRoute.REVIEW)) {
                    Button(route.compactLabel, actionStartActivity(widgetIntent(context, route)))
                }
            }
        } else {
            val route = data.status.primary
            Button(route.compactLabel, launch)
        }
    }
}

internal fun widgetIntent(context: Context, route: WidgetRoute) = Intent(context, MainActivity::class.java)
    .setAction(Intent.ACTION_VIEW)
    .setData(Uri.parse("atlascraft://widget/${route.path}"))
    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
