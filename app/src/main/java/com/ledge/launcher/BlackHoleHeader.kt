package com.ledge.launcher

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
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

// Light flowing around and into the hole (the picture itself never moves or bends)
private const val SWIRL_SECONDS = 14f      // time for one full cycle (bigger = slower)
private const val SWIRL_STRENGTH = 0.45f   // how dark the passing bands get (0f = effect off)
private const val SWIRL_BANDS = 3f         // how many light bands go around (whole number)
private const val SWIRL_SPIRAL = 0.6f      // how tightly the bands wind inward
private const val SWIRL_CLOCKWISE = true   // true = clockwise, false = counter-clockwise
private const val HALO_START = 160f        // effect starts this far from the hole centre (picture pixels)
private const val HALO_END = 640f          // effect has faded out completely by here

// The small graphics program that makes the light flow (runs on Android 13 and newer)
private const val SWIRL_AGSL = """
uniform shader img;
uniform float2 center;
uniform float2 offset;
uniform float scale;
uniform float2 imgSize;
uniform float phase;
uniform float strength;
uniform float bands;
uniform float spiral;
uniform float sgn;
uniform float rIn;
uniform float rOut;
uniform float diskY;

half4 main(float2 frag) {
    float2 q = (frag - offset) / scale;
    if (q.x < 0.0 || q.y < 0.0 || q.x >= imgSize.x || q.y >= imgSize.y) {
        return half4(0.0, 0.0, 0.0, 1.0);
    }
    half4 c = img.eval(q);
    float2 d = q - center;
    float r = length(d);
    float m = smoothstep(rIn, rIn + 80.0, r) * (1.0 - smoothstep(rOut * 0.6, rOut, r));
    m = m * smoothstep(0.0, 40.0, diskY - q.y);
    float th = atan(d.y, d.x);
    float t = clamp((r - rIn) / (rOut - rIn), 0.0, 1.0);
    float arg = sgn * bands * th + 6.2831853 * spiral * t + 6.2831853 * phase;
    float b = 0.5 + 0.5 * sin(arg);
    float gain = 1.0 - strength * (1.0 - b) * m;
    return half4(c.rgb * half(gain), c.a);
}
"""

@RequiresApi(33)
private fun makeSwirlShader(bmp: android.graphics.Bitmap): RuntimeShader {
    val shader = RuntimeShader(SWIRL_AGSL)
    val bs = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    bs.setFilterMode(BitmapShader.FILTER_MODE_LINEAR)
    shader.setInputShader("img", bs)
    return shader
}

@RequiresApi(33)
private fun DrawScope.drawSwirlPicture(
    shader: RuntimeShader,
    left: Float,
    top: Float,
    scale: Float,
    imgH: Float,
    phase: Float
) {
    shader.setFloatUniform("center", IMG_W / 2f, HOLE_CY)
    shader.setFloatUniform("offset", left, top)
    shader.setFloatUniform("scale", scale)
    shader.setFloatUniform("imgSize", IMG_W, imgH)
    shader.setFloatUniform("phase", phase)
    shader.setFloatUniform("strength", SWIRL_STRENGTH)
    shader.setFloatUniform("bands", SWIRL_BANDS)
    shader.setFloatUniform("spiral", SWIRL_SPIRAL)
    shader.setFloatUniform("sgn", if (SWIRL_CLOCKWISE) -1f else 1f)
    shader.setFloatUniform("rIn", HALO_START)
    shader.setFloatUniform("rOut", HALO_END)
    shader.setFloatUniform("diskY", DISK_Y)
    drawRect(
        brush = ShaderBrush(shader),
        topLeft = Offset(left, top),
        size = Size(IMG_W * scale, imgH * scale)
    )
}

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
    val bmp = remember {
        try {
            ctx.assets.open("fonts/Luminous Black Hole in Deep Space.png").use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            null
        }
    }
    val img = remember(bmp) { bmp?.asImageBitmap() }

    // the light-flow program; stays null (plain picture) on older phones or if it cannot start
    val swirl: Any? = remember(bmp) {
        if (bmp != null && Build.VERSION.SDK_INT >= 33) {
            try {
                makeSwirlShader(bmp)
            } catch (e: Throwable) {
                null
            }
        } else {
            null
        }
    }
    val swirlFailed = remember { BooleanArray(1) }

    val paint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
    }

    // goes steadily 0 -> 1, then starts again (the flow is built to join up seamlessly)
    val swirlClock = rememberInfiniteTransition()
    val phase by swirlClock.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (SWIRL_SECONDS * 1000f).roundToInt(),
                easing = LinearEasing
            )
        )
    )

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.46f           // where the bright flat line sits (bigger number = lower)
            val s = w / IMG_W * 1.4f     // the picture is stretched to the screen width
            val thin = 1.dp.toPx()
            paint.textSize = 14.dp.toPx()
            drawIntoCanvas { c ->
                c.nativeCanvas.drawText(
                    "sdk=${Build.VERSION.SDK_INT} swirl=${if (swirl != null) "ok" else "null"} failed=${swirlFailed[0]} phase=${"%.2f".format(phase)}",
                    cx, 90.dp.toPx(), paint
                )
            }
            if (img == null) {
                paint.textSize = 14.dp.toPx()
                drawIntoCanvas { c ->
                    c.nativeCanvas.drawText("fonts/blackhole.png not found", cx, cy + 60.dp.toPx(), paint)
                }
            }
            if (img != null) {
                val left = (w - IMG_W * s) / 2f
                val top = cy - DISK_Y * s
                var done = false
                if (Build.VERSION.SDK_INT >= 33 && swirl != null && !swirlFailed[0]) {
                    try {
                        drawSwirlPicture(swirl as RuntimeShader, left, top, s, img.height.toFloat(), phase)
                        done = true
                    } catch (e: Throwable) {
                        swirlFailed[0] = true
                    }
                }
                if (!done) {
                    drawImage(
                        image = img,
                        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                        dstSize = IntSize((IMG_W * s).roundToInt(), (img.height * s).roundToInt())
                    )
                }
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
