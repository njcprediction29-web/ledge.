BlackHoleHeader
 · KT
package com.ledge.launcher
 
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
 
private const val IMG_W = 1918f
private const val DISK_Y = 471f
private const val HOLE_CY = 467f
private const val COMPASS_R = 190f
private const val COMPASS_CUT = 457f
 
// false = home looks exactly like before (pure black behind the black hole)
// true  = the black around the picture becomes see-through, so the wallpaper shows behind it
private const val SHOW_WALLPAPER = false
 
private var bhPicture: ImageBitmap? = null
 
// Loads the picture and turns "black" into "see-through": the brighter a pixel, the more solid it is.
// Over pure black it looks the same as the original; over a wallpaper the black part disappears.
private fun bhLoadPicture(ctx: Context): ImageBitmap? {
    bhPicture?.let { return it }
    return try {
        val src = ctx.assets.open("fonts/Luminous Black Hole in Deep Space.png")
            .use { BitmapFactory.decodeStream(it) } ?: return null
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val a = maxOf(r, maxOf(g, b))
            px[i] = if (a == 0) 0 else
                (a shl 24) or ((r * 255 / a) shl 16) or ((g * 255 / a) shl 8) or (b * 255 / a)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        src.recycle()
        out.asImageBitmap().also { bhPicture = it }
    } catch (e: Exception) {
        null
    }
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
    val failed = remember { mutableStateOf(false) }
    val imgState = produceState<ImageBitmap?>(null) {
        val loaded = withContext(Dispatchers.Default) { bhLoadPicture(ctx) }
        if (loaded == null) failed.value = true
        value = loaded
    }
    val img = imgState.value
 
    val paint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
    }
 
    Box(Modifier.fillMaxSize().then(if (SHOW_WALLPAPER) Modifier else Modifier.background(Color.Black))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.46f           // where the bright flat line sits (bigger number = lower)
            val s = w / IMG_W * 1.4f     // the picture is stretched to the screen width
            val thin = 1.dp.toPx()
 
            if (img == null && failed.value) {
                paint.textSize = 14.dp.toPx()
                drawIntoCanvas { c ->
                    c.nativeCanvas.drawText("black hole picture not found", cx, cy + 60.dp.toPx(), paint)
                }
            }
            if (img != null) {
                val left = (w - IMG_W * s) / 2f
                val top = cy - DISK_Y * s
                drawImage(
                    image = img,
                    dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                    dstSize = IntSize((IMG_W * s).roundToInt(), (img.height * s).roundToInt())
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
 
