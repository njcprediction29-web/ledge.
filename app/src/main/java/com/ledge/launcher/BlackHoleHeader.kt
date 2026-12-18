package com.ledge.launcher

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val IMG_W = 1918f
private const val DISK_Y = 471f
private const val HOLE_CY = 467f
private const val COMPASS_R = 190f
private const val COMPASS_CUT = 457f

// Slow "breathing" of the black hole picture (set the two strengths to 0f to switch it off)
private const val BREATH_SECONDS = 8f   // time for one full in-and-out
private const val BREATH_SIZE = 0.02f   // grows and shrinks by this much (0.02 = 2%)
private const val BREATH_LIGHT = 0.12f  // dims by this much at its quietest (0.12 = 12%)

// Reads the phone's direction (0 = north) and smooths it so the compass moves gently
@Composable
private fun rememberBhAzimuth(): MutableState<Float> {
    val ctx = LocalContext.current
    val az = remember { mutableStateOf(0f) }
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val rot = FloatArray(9)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rot, e.values)
                // Heading that works held upright, tilted or flat, and ignores sideways tilting:
                // upright -> uses the direction the back of the phone faces
                // flat    -> uses the direction the top edge of the phone points
                val flat = rot[8] * rot[8]
                val east = -rot[2] + rot[1] * flat
                val north = -rot[5] + rot[4] * flat
                val target = Math.toDegrees(Math.atan2(east.toDouble(), north.toDouble())).toFloat()
                var d = target - az.value
                while (d > 180f) d -= 360f
                while (d < -180f) d += 360f
                az.value = az.value + d * 0.12f
            }

            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm.unregisterListener(listener) }
    }
    return az
}

// The whole background of the home screen: pitch black + the black hole picture + live compass
@Composable
fun BlackHoleBackground() {
    val ctx = LocalContext.current
    val az = rememberBhAzimuth()
    val img = remember {
        try {
            ctx.assets.open("fonts/Luminous Black Hole in Deep Space.png").use { BitmapFactory.decodeStream(it) }
                ?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
    val paint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
    }

    // goes slowly 0 -> 1 -> 0 -> 1 ... forever (only while this background is on screen)
    val breathing = rememberInfiniteTransition(label = "bhBreath")
    val breath by breathing.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (BREATH_SECONDS * 500f).roundToInt(),
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bhBreathValue"
    )

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.46f           // where the bright flat line sits (bigger number = lower)
            val s = w / IMG_W * 1.4f     // the picture is stretched to the screen width
            val thin = 1.dp.toPx()

            if (img == null) {
                paint.textSize = 14.dp.toPx()
                drawIntoCanvas { c ->
                    c.nativeCanvas.drawText("fonts/blackhole.png not found", cx, cy + 60.dp.toPx(), paint)
                }
            }
            if (img != null) {
                // the picture breathes around the bright flat line, so the hole stays in place
                val sb = s * (1f + BREATH_SIZE * breath)
                val top = cy - DISK_Y * sb
                drawImage(
                    image = img,
                    dstOffset = IntOffset(((w - IMG_W * sb) / 2f).roundToInt(), top.roundToInt()),
                    dstSize = IntSize((IMG_W * sb).roundToInt(), (img.height * sb).roundToInt()),
                    alpha = 1f - BREATH_LIGHT * (1f - breath)
                )
            }

            // compass inside the black ball (only the top part shows, cut flat at the bottom)
            val hy = cy - (DISK_Y - HOLE_CY) * s
            val hc = Offset(cx, hy)
            val pr = COMPASS_R * s
            clipRect(left = 0f, top = 0f, right = w, bottom = cy - (DISK_Y - COMPASS_CUT) * s) {
                paint.textSize = pr * 0.18f
                // turns the opposite way of the phone so N always points north
                rotate(degrees = -az.value, pivot = hc) {
                    for (k in 0 until 24) {
                        val big = k % 6 == 0
                        rotate(degrees = k * 15f, pivot = hc) {
                            drawLine(
                                color = Color.White.copy(alpha = if (big) 0.95f else 0.55f),
                                start = Offset(cx, hy - pr * 0.96f),
                                end = Offset(cx, hy - pr * (if (big) 0.82f else 0.88f)),
                                strokeWidth = thin * 1.5f
                            )
                        }
                    }
                    val letters = listOf("N" to 0f, "E" to 90f, "S" to 180f, "W" to 270f)
                    for (pair in letters) {
                        rotate(degrees = pair.second, pivot = hc) {
                            drawIntoCanvas { c ->
                                c.nativeCanvas.drawText(pair.first, cx, hy - pr * 0.62f, paint)
                            }
                        }
                    }
                }
                // fixed marker at the top: shows which way you are facing
                drawLine(
                    color = Color.White,
                    start = Offset(cx, hy - pr * 1.00f),
                    end = Offset(cx, hy - pr * 0.80f),
                    strokeWidth = 3.dp.toPx()
                )
            }
        }
    }
}
