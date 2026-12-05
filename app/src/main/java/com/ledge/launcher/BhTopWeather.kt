package com.ledge.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Small top-right weather like the reference: thin cloud icon + "75°" + "BROKEN CLOUDS".
@Composable
fun BhTopWeather(s: Store) {
    val temp = s.weatherTemp() ?: return
    val word = s.weatherWord()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(width = 20.dp, height = 13.dp)) {
            val w = size.width
            val h = size.height
            val p = Path()
            p.moveTo(w * 0.2f, h * 0.95f)
            p.arcTo(Rect(0f, h * 0.45f, w * 0.4f, h * 0.95f), 90f, 180f, false)
            p.arcTo(Rect(w * 0.2f, h * 0.05f, w * 0.65f, h * 0.8f), 180f, 180f, false)
            p.arcTo(Rect(w * 0.55f, h * 0.35f, w, h * 0.95f), 270f, 180f, false)
            p.lineTo(w * 0.2f, h * 0.95f)
            p.close()
            drawPath(
                p, Color.White,
                style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        Spacer(Modifier.width(7.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(temp, color = Color.White, fontSize = 13.sp)
            if (word.isNotEmpty()) {
                Text(
                    word.uppercase(),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 8.sp,
                    letterSpacing = 1.5.sp
                )
            }
        }
    }
}
