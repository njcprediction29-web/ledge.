package com.ledge.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Thin line icon: moon at night, sun during the day
@Composable
private fun BhSkyIcon(night: Boolean) {
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val st = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (night) {
            val moon = Path.combine(
                PathOperation.Difference,
                Path().apply { addOval(Rect(Offset(w * 0.5f, w * 0.5f), w * 0.36f)) },
                Path().apply { addOval(Rect(Offset(w * 0.66f, w * 0.40f), w * 0.30f)) }
            )
            drawPath(moon, Color.White, style = st)
        } else {
            drawCircle(Color.White, radius = w * 0.20f, style = st)
            for (i in 0 until 8) {
                val ang = Math.toRadians(i * 45.0)
                val cx = Math.cos(ang).toFloat()
                val cy = Math.sin(ang).toFloat()
                drawLine(
                    Color.White,
                    Offset(w * (0.5f + cx * 0.32f), w * (0.5f + cy * 0.32f)),
                    Offset(w * (0.5f + cx * 0.45f), w * (0.5f + cy * 0.45f)),
                    st.width, StrokeCap.Round
                )
            }
        }
    }
}

// White weather panel like the reference: title, date, big temperature, small stats,
// a thin battery line with a small triangle at the end, and a greeting for the time of day.
@Composable
fun BhWeatherPanel(s: Store, date: String, battery: Int, onWeather: () -> Unit) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 5 -> "HAVE A GOOD NIGHT"
        hour < 12 -> "HAVE A GOOD MORNING"
        hour < 17 -> "HAVE A GOOD AFTERNOON"
        hour < 21 -> "HAVE A GOOD EVENING"
        else -> "HAVE A GOOD NIGHT"
    }
    val night = hour >= 18 || hour < 5
    val temp = s.weatherTemp()
    val hum = s.weatherHumidity()
    val wind = s.weatherWind()
    val word = s.weatherWord()
    val soft = Color.White.copy(alpha = 0.7f)

    // subtitle like the reference: day, time, weather word
    val ctx = LocalContext.current
    val is24 = android.text.format.DateFormat.is24HourFormat(ctx)
    val now = Date()
    val dayText = SimpleDateFormat("EEE", Locale.getDefault()).format(now)
    val timeText = SimpleDateFormat(if (is24) "HH:mm" else "h:mm a", Locale.getDefault()).format(now)
    val subtitle = listOf(dayText, timeText, word).filter { it.isNotEmpty() }.joinToString(", ")

    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Black Hole", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Light, letterSpacing = 1.sp)
                Text(subtitle.uppercase(), color = soft, fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Spacer(Modifier.weight(1f))
            BhSkyIcon(night)
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (temp != null) {
                Text(temp, color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 8.dp)) {
                    if (word.isNotEmpty()) Text(word, color = Color.White, fontSize = 12.sp)
                    if (hum != null) Text("Humidity : $hum", color = soft, fontSize = 11.sp)
                    if (wind != null) Text("Wind : $wind", color = soft, fontSize = 11.sp)
                    if (battery >= 0) Text("Battery : $battery%", color = soft, fontSize = 11.sp)
                }
            } else {
                Text(
                    "tap for weather",
                    color = soft,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { onWeather() }
                )
            }
        }

        // thin battery line with a small triangle at the end
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.weight(1f).height(2.dp)
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                if (battery > 0) {
                    Box(
                        Modifier.fillMaxWidth((battery / 100f).coerceIn(0f, 1f)).height(2.dp)
                            .background(Color.White)
                    )
                }
            }
            Canvas(Modifier.padding(start = 2.dp).size(7.dp, 10.dp)) {
                val tri = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, size.height / 2f)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(tri, Color.White)
            }
        }

        Text(
            greeting,
            color = Color.White,
            fontSize = 10.sp,
            letterSpacing = 3.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
