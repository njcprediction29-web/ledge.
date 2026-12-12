package com.ledge.launcher

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

// Row of favorite app icons at the bottom of the home screen (max 5, no names).
// Tap opens the app, long-press opens the options menu.
// Icons are thin white outlines like the Black Hole reference.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BhDock(
    apps: List<AppItem>,
    pal: Pal,
    icon: Int,
    modifier: Modifier = Modifier,
    onOpen: (AppItem) -> Unit,
    onMenu: (AppItem) -> Unit
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        apps.take(5).forEach { a ->
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .combinedClickable(onClick = { onOpen(a) }, onLongClick = { onMenu(a) }),
                contentAlignment = Alignment.Center
            ) {
                BhDockIcon(a, icon, pal)
            }
        }
    }
}

@Composable
private fun BhDockIcon(a: AppItem, icon: Int, pal: Pal) {
    val kind = remember(a.pkg, a.label) { bhLineKind(a) }
    if (kind > 0) BhLineIcon(kind) else BhAutoOutline(a, icon, pal)
}

// Which hand-drawn icon an app gets (0 = none, use automatic outline)
private fun bhLineKind(a: AppItem): Int {
    val p = a.pkg
    val l = a.label.lowercase()
    return when {
        p == "com.facebook.orca" || p == "com.facebook.mlite" -> 1
        p == "com.instagram.android" -> 2
        p == "com.facebook.katana" || p == "com.facebook.lite" -> 3
        p == "com.zhiliaoapp.musically" || p == "com.ss.android.ugc.trill" -> 4
        l.contains("tuber") -> 5
        else -> 0
    }
}

// Hand-drawn thin white outline icons
@Composable
private fun BhLineIcon(kind: Int) {
    Canvas(Modifier.size(38.dp)) {
        val w = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = w * 0.42f
        val c = Color.White
        val st = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            1 -> { // Messenger: bubble with tail + zigzag
                drawArc(c, 150f, 330f, false, Offset(cx - r, cy - r), Size(r * 2, r * 2), style = st)
                val tail = Path().apply {
                    moveTo(cx - 0.5f * r, cy + 0.866f * r)
                    lineTo(cx - 0.95f * r, cy + 0.98f * r)
                    lineTo(cx - 0.866f * r, cy + 0.5f * r)
                }
                drawPath(tail, c, style = st)
                val zig = Path().apply {
                    moveTo(cx - 0.5f * r, cy + 0.22f * r)
                    lineTo(cx - 0.15f * r, cy - 0.18f * r)
                    lineTo(cx + 0.12f * r, cy + 0.08f * r)
                    lineTo(cx + 0.5f * r, cy - 0.25f * r)
                }
                drawPath(zig, c, style = st)
            }
            2 -> { // Instagram: rounded square, lens, dot
                drawRoundRect(c, Offset(cx - 0.9f * r, cy - 0.9f * r), Size(1.8f * r, 1.8f * r), CornerRadius(0.5f * r), style = st)
                drawCircle(c, 0.42f * r, Offset(cx, cy), style = st)
                drawCircle(c, w * 0.04f, Offset(cx + 0.5f * r, cy - 0.5f * r))
            }
            3 -> { // Facebook: circle with f
                drawCircle(c, r, Offset(cx, cy), style = st)
                val f = Path().apply {
                    moveTo(cx + 0.08f * r, cy + r)
                    lineTo(cx + 0.08f * r, cy - 0.3f * r)
                    quadraticBezierTo(cx + 0.08f * r, cy - 0.68f * r, cx + 0.45f * r, cy - 0.68f * r)
                    moveTo(cx - 0.25f * r, cy + 0.02f * r)
                    lineTo(cx + 0.42f * r, cy + 0.02f * r)
                }
                drawPath(f, c, style = st)
            }
            4 -> { // TikTok: music note
                drawCircle(c, 0.32f * r, Offset(cx - 0.22f * r, cy + 0.4f * r), style = st)
                val note = Path().apply {
                    moveTo(cx + 0.1f * r, cy + 0.4f * r)
                    lineTo(cx + 0.1f * r, cy - 0.85f * r)
                    quadraticBezierTo(cx + 0.2f * r, cy - 0.4f * r, cx + 0.65f * r, cy - 0.4f * r)
                }
                drawPath(note, c, style = st)
            }
            5 -> { // Pure Tuber: tilted rounded box with play triangle
                rotate(-10f, Offset(cx, cy)) {
                    drawRoundRect(c, Offset(cx - 0.9f * r, cy - 0.68f * r), Size(1.8f * r, 1.36f * r), CornerRadius(0.3f * r), style = st)
                    val tri = Path().apply {
                        moveTo(cx - 0.18f * r, cy - 0.36f * r)
                        lineTo(cx + 0.4f * r, cy)
                        lineTo(cx - 0.18f * r, cy + 0.36f * r)
                        close()
                    }
                    drawPath(tri, c, style = st)
                }
            }
        }
    }
}

private val BhOutlineCache = ConcurrentHashMap<String, ImageBitmap>()
private val BhNoOutline = ConcurrentHashMap.newKeySet<String>()

// Automatic outline for any other app (edge of its white Lumen logo)
@Composable
private fun BhAutoOutline(a: AppItem, icon: Int, pal: Pal) {
    val ctx = LocalContext.current
    val state by produceState(
        initialValue = (BhOutlineCache.containsKey(a.pkg) || BhNoOutline.contains(a.pkg)) to BhOutlineCache[a.pkg],
        a.pkg
    ) {
        if (!value.first) {
            val img = withContext(Dispatchers.Default) { bhMakeOutline(ctx, a) }
            if (img != null) BhOutlineCache[a.pkg] = img else BhNoOutline.add(a.pkg)
            value = true to img
        }
    }
    val (done, img) = state
    when {
        !done -> Box(Modifier.size(38.dp))
        img != null -> Image(img, contentDescription = a.label, modifier = Modifier.size(38.dp))
        else -> AppIcon(a, icon, pal, 38.dp)
    }
}

fun bhMakeOutline(ctx: Context, a: AppItem, strict: Boolean = true): ImageBitmap? {
    val r: Any? = try {
        IconEngine.render(ctx, a, IconEngine.colorOf(4, 0))
    } catch (e: Throwable) { null }
    val src: Bitmap = when (r) {
        is ImageBitmap -> r.asAndroidBitmap()
        is Bitmap -> r
        else -> return null
    }
    val b = src.copy(Bitmap.Config.ARGB_8888, false) ?: return null
    val w = b.width
    val h = b.height
    val px = IntArray(w * h)
    b.getPixels(px, 0, w, 0, 0, w, h)
    val inside = BooleanArray(w * h)
    var count = 0
    var colored = 0
    for (i in px.indices) {
        val p = px[i]
        if ((p ushr 24) > 128) {
            inside[i] = true
            count++
            val rr = (p shr 16) and 255
            val gg = (p shr 8) and 255
            val bb = p and 255
            if (minOf(rr, gg, bb) < 200) colored++
        }
    }
    // Busy picture icons (games etc.) keep their normal icon
    if (count == 0 || count > w * h * 6 / 10 || (strict && colored > count / 10)) return null
        // Line thickness: bigger number = bolder lines
    val t = maxOf(2, (w * 0.045f).toInt())
    // Distance of each logo pixel from the logo's edge (3 = one pixel)
    val d = IntArray(w * h) { if (inside[it]) 1000000 else 0 }
    fun at(x: Int, y: Int): Int =
        if (x < 0 || y < 0 || x >= w || y >= h) 0 else d[y * w + x]
    for (y in 0 until h) for (x in 0 until w) {
        val i = y * w + x
        if (d[i] == 0) continue
        val side = minOf(at(x - 1, y), at(x, y - 1)) + 3
        val corner = minOf(at(x - 1, y - 1), at(x + 1, y - 1)) + 4
        d[i] = minOf(d[i], side, corner)
    }
    for (y in h - 1 downTo 0) for (x in w - 1 downTo 0) {
        val i = y * w + x
        if (d[i] == 0) continue
        val side = minOf(at(x + 1, y), at(x, y + 1)) + 3
        val corner = minOf(at(x + 1, y + 1), at(x - 1, y + 1)) + 4
        d[i] = minOf(d[i], side, corner)
    }
    val out = IntArray(w * h) { if (d[it] in 1..t * 3) 0xFFFFFFFF.toInt() else 0 }
    return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}
