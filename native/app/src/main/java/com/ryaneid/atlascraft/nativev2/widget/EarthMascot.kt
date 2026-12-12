package com.ryaneid.atlascraft.nativev2.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

internal fun earthMascot(mood: MascotMood): Bitmap {
    val art = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(art)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    fun tint(value: String) { paint.color = Color.parseColor(value) }
    fun stroke(color: String, width: Float, draw: () -> Unit) {
        tint(color)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width
        draw()
        paint.style = Paint.Style.FILL
    }
    tint("#332F698A")
    canvas.drawOval(36f, 124f, 110f, 136f, paint)
    tint("#6AB6F0")
    canvas.drawCircle(72f, 69f, 53f, paint)
    val globe = Path().apply { addCircle(72f, 69f, 53f, Path.Direction.CW) }
    canvas.save()
    canvas.clipPath(globe)
    tint("#4A9ED8")
    canvas.drawOval(37f, 99f, 137f, 130f, paint)
    tint("#43AD81")
    canvas.drawPath(Path().apply {
        moveTo(22f, 43f); lineTo(34f, 26f); lineTo(55f, 18f); lineTo(66f, 26f)
        lineTo(61f, 37f); lineTo(47f, 42f); lineTo(48f, 53f); lineTo(37f, 59f)
        lineTo(42f, 72f); lineTo(34f, 76f); lineTo(23f, 63f); close()
    }, paint)
    canvas.drawPath(Path().apply {
        moveTo(85f, 24f); lineTo(112f, 27f); lineTo(133f, 46f); lineTo(138f, 61f)
        lineTo(123f, 65f); lineTo(112f, 56f); lineTo(103f, 59f); lineTo(95f, 45f)
        lineTo(81f, 39f); close()
    }, paint)
    canvas.drawPath(Path().apply {
        moveTo(54f, 100f); lineTo(67f, 104f); lineTo(71f, 113f); lineTo(62f, 127f)
        lineTo(50f, 126f); lineTo(48f, 115f); close()
    }, paint)
    canvas.restore()
    stroke("#22648B", 3.5f) { canvas.drawCircle(72f, 69f, 53f, paint) }
    val excited = mood in setOf(MascotMood.EXCITED, MascotMood.CELEBRATING, MascotMood.MILESTONE)
    val unhappy = mood in setOf(MascotMood.SAD, MascotMood.WORRIED, MascotMood.IMPATIENT, MascotMood.ANGRY)
    val worried = mood == MascotMood.WORRIED || mood == MascotMood.PANICKING
    val closed = mood == MascotMood.SLEEPING || mood == MascotMood.CELEBRATING
    val dark = "#14364F"
    tint("#F2929C")
    canvas.drawOval(38f, 78f, 51f, 86f, paint)
    canvas.drawOval(94f, 78f, 107f, 86f, paint)
    for (eye in listOf(56f, 88f)) {
        if (closed) {
            stroke(dark, 3.8f) {
                canvas.drawArc(RectF(eye - 6, 67f, eye + 6, 76f), if (excited) 180f else 0f, 180f, false, paint)
            }
        } else {
            tint(dark)
            val open = if (excited || worried || (mood == MascotMood.CURIOUS && eye == 88f)) 8f else 6f
            canvas.drawOval(eye - 4.5f, 70f - open, eye + 4.5f, 70f + open, paint)
            tint("#F8FEFF")
            canvas.drawCircle(eye - 1f, 67f, 1.5f, paint)
        }
        if (mood == MascotMood.ANGRY || worried || mood == MascotMood.IMPATIENT) {
            val tilt = if ((eye == 56f) == (mood == MascotMood.ANGRY)) 4f else -4f
            stroke(dark, 3.2f) { canvas.drawLine(eye - 6, 58f - tilt, eye + 6, 58f + tilt, paint) }
        }
    }
    tint(dark)
    when {
        mood == MascotMood.PANICKING || mood == MascotMood.SLEEPING -> canvas.drawOval(67f, 83f, 77f, 94f, paint)
        excited -> canvas.drawArc(RectF(59f, 73f, 85f, 101f), 0f, 180f, true, paint)
        unhappy -> stroke(dark, 3.5f) { canvas.drawArc(RectF(64f, 84f, 80f, 101f), 203f, 134f, false, paint) }
        else -> stroke(dark, 3.5f) { canvas.drawArc(RectF(61f, 76f, 83f, 94f), 17f, 146f, false, paint) }
    }
    if (excited) {
        stroke("#FFBB5D", 3.5f) {
            canvas.drawLine(16f, 11f, 23f, 18f, paint)
            canvas.drawLine(11f, 29f, 18f, 28f, paint)
            canvas.drawLine(120f, 17f, 129f, 9f, paint)
            canvas.drawLine(127f, 31f, 136f, 31f, paint)
        }
    }
    return art
}
