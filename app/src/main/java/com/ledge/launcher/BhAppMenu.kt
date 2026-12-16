package com.ledge.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private val BhRed = Color(0xFFFF6B6B)

// Remembers where the finger last touched, so the wheel can grow from there
object BhTouch { var last = Offset.Unspecified }

fun Modifier.bhTrackTouch(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.firstOrNull { it.pressed && !it.previousPressed }
                ?.let { BhTouch.last = it.position }
        }
    }
}

// Which slice is under the finger: 0..4, -1 = middle, -2 = outside the wheel
private fun bhSlice(p: Offset, w: Float, h: Float, outer: Float, inner: Float): Int {
    val dx = p.x - w / 2f
    val dy = p.y - h / 2f
    val d = hypot(dx, dy)
    if (d > outer) return -2
    if (d < inner) return -1
    val deg = Math.toDegrees(atan2(dy, dx).toDouble())
    return (((deg + 126.0 + 360.0) % 360.0) / 72.0).toInt().coerceIn(0, 4)
}

@Composable
fun BhAppMenu(
    a: AppItem,
    style: Int,
    pal: Pal,
    isFav: Boolean,
    onFav: () -> Unit,
    onHide: () -> Unit,
    onUninstall: () -> Unit,
    onInfo: () -> Unit,
    onSettings: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    var hot by remember { mutableIntStateOf(-1) }
    val from = remember(a.pkg) { BhTouch.last }
    val grow = remember(a.pkg) { Animatable(0f) }
    LaunchedEffect(a.pkg) { grow.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
    val screen = LocalConfiguration.current.screenWidthDp
    val wheel = min(screen - 24, 340).toFloat()
    val outer = wheel / 2f
    val inner = outer * 0.45f
    val labels = listOf(
        if (isFav) "Remove\nfavorite" else "Add to\nfavorites",
        "Hide app", "Uninstall", "App info", "App\nsettings"
    )
    val actions = listOf(onFav, onHide, onUninstall, onInfo, onSettings)

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = 0.86f * grow.value) }
            .pointerInput(a.pkg) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    var at = bhSlice(down.position, size.width.toFloat(), size.height.toFloat(), outer.dp.toPx(), inner.dp.toPx())
                    hot = at
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                        at = bhSlice(change.position, size.width.toFloat(), size.height.toFloat(), outer.dp.toPx(), inner.dp.toPx())
                        hot = at
                    }
                    hot = -1
                    if (at >= 0) actions[at]() else onClose()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // The wheel starts small on the pressed app and grows into the middle
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = grow.value
                    scaleX = 0.15f + 0.85f * p
                    scaleY = scaleX
                    alpha = p
                    if (from != Offset.Unspecified) {
                        translationX = (from.x - size.width / 2f) * (1f - p)
                        translationY = (from.y - size.height / 2f) * (1f - p)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(wheel.dp)) {
                val ro = size.width / 2f - 2.dp.toPx()
                val ri = inner.dp.toPx()
                val outerBox = Rect(center.x - ro, center.y - ro, center.x + ro, center.y + ro)
                val innerBox = Rect(center.x - ri, center.y - ri, center.x + ri, center.y + ri)
                drawCircle(Color(0xFF0C0C0E), ro, center)
                for (i in 0..4) {
                    val start = -126f + i * 72f
                    val on = i == hot
                    if (on || i == 2) {
                        val slice = Path().apply {
                            arcTo(outerBox, start, 72f, true)
                            arcTo(innerBox, start + 72f, -72f, false)
                            close()
                        }
                        val tint = if (i == 2) BhRed else Color.White
                        drawPath(slice, tint.copy(alpha = if (on) 0.28f else 0.07f))
                        if (on) drawPath(slice, tint, style = Stroke(2.5.dp.toPx()))
                    }
                    val rad = Math.toRadians(start.toDouble())
                    val c = cos(rad).toFloat()
                    val s = sin(rad).toFloat()
                    drawLine(
                        Color.White.copy(alpha = 0.3f),
                        Offset(center.x + c * ri, center.y + s * ri),
                        Offset(center.x + c * ro, center.y + s * ro),
                        1.dp.toPx()
                    )
                }
                drawCircle(Color.White.copy(alpha = 0.12f), ro, center, style = Stroke(5.dp.toPx()))
                drawCircle(Color.White.copy(alpha = 0.85f), ro, center, style = Stroke(1.2.dp.toPx()))
                drawCircle(Color.Black, ri, center)
                drawCircle(Color.White.copy(alpha = 0.6f), ri, center, style = Stroke(1.dp.toPx()))
            }

            val mid = (outer + inner) / 2f
            for (i in 0..4) {
                val rad = Math.toRadians(-90.0 + i * 72.0)
                val color = if (i == 2) BhRed else Color.White
                Column(
                    Modifier
                        .offset((cos(rad).toFloat() * mid).dp, (sin(rad).toFloat() * mid).dp)
                        .width(80.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Canvas(Modifier.size(26.dp)) { bhMenuIcon(i, color) }
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        labels[i],
                        style = TextStyle(color = color, fontSize = 12.sp, textAlign = TextAlign.Center)
                    )
                }
            }

            Column(
                Modifier.width((inner * 1.6f).dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppIcon(a, style, pal, 56.dp)
                Spacer(Modifier.height(6.dp))
                BasicText(
                    a.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
                )
            }
        }
    }
}

// Thin line icons, drawn on a 24 x 24 grid
private fun DrawScope.bhMenuIcon(i: Int, color: Color) {
    val u = size.width / 24f
    val pen = Stroke(1.6f * u, cap = StrokeCap.Round)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(color, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), 1.6f * u, StrokeCap.Round)
    fun ring(x: Float, y: Float, r: Float) =
        drawCircle(color, r * u, Offset(x * u, y * u), style = pen)
    fun shape(vararg v: Float) {
        val p = Path()
        p.moveTo(v[0] * u, v[1] * u)
        for (k in 2 until v.size step 2) p.lineTo(v[k] * u, v[k + 1] * u)
        p.close()
        drawPath(p, color, style = pen)
    }
    when (i) {
        0 -> shape(12f, 2f, 15f, 9f, 22f, 9.5f, 16.5f, 14f, 18f, 21f, 12f, 17f, 6f, 21f, 7.5f, 14f, 2f, 9.5f, 9f, 9f)
        1 -> {
            drawArc(color, 215f, 110f, false, Offset(1f * u, 6f * u), Size(22f * u, 18f * u), style = pen)
            drawArc(color, 35f, 110f, false, Offset(1f * u, 0f), Size(22f * u, 18f * u), style = pen)
            ring(12f, 12f, 3f)
            line(4f, 3f, 20f, 21f)
        }
        2 -> {
            line(3f, 6f, 21f, 6f)
            line(9f, 3f, 15f, 3f)
            shape(5.5f, 6f, 18.5f, 6f, 17f, 21f, 7f, 21f)
            line(10f, 10f, 10f, 17f)
            line(14f, 10f, 14f, 17f)
        }
        3 -> {
            ring(12f, 12f, 10f)
            line(12f, 11f, 12f, 17f)
            line(12f, 7f, 12f, 7.2f)
        }
        else -> {
            ring(12f, 12f, 7f)
            ring(12f, 12f, 3f)
            for (k in 0..7) {
                val rad = Math.toRadians(k * 45.0)
                val c = cos(rad).toFloat()
                val s = sin(rad).toFloat()
                line(12f + c * 7f, 12f + s * 7f, 12f + c * 10f, 12f + s * 10f)
            }
        }
    }
}
