package com.ryaneid.atlascraft.nativev2.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.ActivityTime
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

private val compact = DpSize(110.dp, 110.dp)
private val wide = DpSize(225.dp, 110.dp)
private val tall = DpSize(225.dp, 165.dp)
private val ink = ColorProvider(day = Color(0xFFF5FAFF), night = Color(0xFFF5FAFF))
private val accent = ColorProvider(day = Color(0xFFADDCD6), night = Color(0xFFADDCD6))
private val surface = ColorProvider(day = Color(0xFF14364F), night = Color(0xFF14364F))

class AtlasWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AtlasWidget()
}

class AtlasWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(compact, wide, tall))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as AtlasApplication
        val prompts = combine(app.practice.assignments(), app.practice.rewards()) { assignments, rewards ->
            val now = ActivityTime.now()
            val today = maxOf(now.day, assignments.firstOrNull { it.endedAt != null }?.day ?: now.day,
                rewards.firstOrNull()?.day ?: now.day)
            val lesson = assignments.firstOrNull { it.day == today && it.kind == DailyKind.LESSON }
            val puzzle = assignments.firstOrNull { it.day == today && it.kind == DailyKind.PUZZLE }
            widgetPrompt(
                lessonDone = lesson?.endedAt != null,
                lessonStarted = lesson?.sessionId != null || (lesson?.guidedCount ?: 0) > 0,
                puzzleDone = puzzle?.endedAt != null,
                puzzleStarted = puzzle?.sessionId != null,
            )
        }
        val initial = prompts.first()
        provideContent {
            val prompt by prompts.collectAsState(initial)
            AtlasWidgetContent(prompt)
        }
    }
}

@Composable
private fun AtlasWidgetContent(prompt: WidgetPrompt) {
    val context = LocalContext.current
    val bounds = LocalSize.current
    val card = GlanceModifier.fillMaxSize().background(surface).cornerRadius(22.dp)
        .clickable(actionStartActivity(widgetIntent(context, prompt.route)))
        .padding(8.dp)
    if (bounds.width < wide.width) {
        Column(card, verticalAlignment = Alignment.Vertical.CenterVertically) {
            WidgetCompass(32)
            WidgetLabel(prompt, small = true)
        }
    } else {
        Row(card.padding(start = 8.dp), verticalAlignment = Alignment.Vertical.CenterVertically) {
            WidgetCompass(if (bounds.height >= tall.height) 80 else 60)
            Column(GlanceModifier.padding(start = 10.dp)) {
                WidgetLabel(prompt, small = false)
            }
        }
    }
}

@Composable
private fun WidgetCompass(dimension: Int) {
    Image(ImageProvider(R.drawable.atlas_widget_compass), contentDescription = null, modifier = GlanceModifier.size(dimension.dp))
}

@Composable
private fun WidgetLabel(prompt: WidgetPrompt, small: Boolean) {
    Text(prompt.context, maxLines = 1, style = TextStyle(color = accent, fontSize = if (small) 10.sp else 13.sp))
    Text(prompt.action, maxLines = 2, style = TextStyle(color = ink, fontSize = if (small) 14.sp else 23.sp, fontWeight = FontWeight.Bold))
}

internal fun widgetIntent(context: Context, route: WidgetRoute) = Intent(context, MainActivity::class.java)
    .setAction(Intent.ACTION_VIEW)
    .setData(Uri.parse("atlascraft://widget/${route.path}"))
    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
