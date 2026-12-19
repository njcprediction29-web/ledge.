package com.ledge.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

// Apps that always keep their normal icon (characters, pictures, colored logos)
private val BhKeepList = listOf(
    "clash of clans", "mobile legends", "calces", "gear defenders", "fake gps",
    "nustar", "phfun", "phjoy", "super city", "vita mahjong", "vr player",
    "xp hero", "zuma", "casino plus", "oldroll", "aha games", "android",
    "app center", "bible chat", "camera", "capcut", "classroom", "clock",
    "dito", "drive", "file manager", "free qr", "mobile cloner", "music downl",
    "music player", "mymusic", "novel master", "phone master", "pure tuber",
    "recorder", "sim toolkit", "sweat wallet", "sweatcoin", "ticktock",
    "weather", "xarena", "xclub", "acewin", "bingo plus", "jbl"
)

// Approved simple apps that always get the outline tile
private val BhOutlineList = listOf(
    "ai gallery", "all pdf", "assistant", "bilibili", "bpi", "calculator",
    "calendar", "canva", "carlcare", "chatgpt", "chrome", "claude", "coding",
    "compass", "discord", "egovph", "facebook", "files", "find hub", "firefox",
    "fm", "gcash", "gmail", "google", "guitartuna", "hola", "home credit",
    "instagram", "knowunity", "lite", "maps", "meet", "messages", "messenger",
    "my health", "niagara", "notepad", "oneplayer", "phone", "photos",
    "play store", "safety", "send files", "settings", "shopee", "strava",
    "telegram", "threads", "tiktok", "tips", "visha", "wps", "xtheme",
    "youtube", "yt music"
)

// Apps whose logo is hand-drawn (the automatic outline looked wrong)
private val BhHandList = listOf(
    "ai gallery", "calculator",
    "messages", "compass", "tips", "hola", "egovph", "visha", "xtheme",
)

private fun bhHandKind(label: String): String? {
    val l = label.lowercase().trim()
    return BhHandList.firstOrNull { l.startsWith(it) }
}

// 0 = new app (automatic check), 1 = approved outline, 2 = keep normal icon
private fun bhTileMode(a: AppItem): Int {
    val l = a.label.lowercase().trim()
    return when {
        BhKeepList.any { l.startsWith(it) } -> 2
        BhOutlineList.any { l.startsWith(it) } -> 1
        else -> 0
    }
}

private val BhTileCache = ConcurrentHashMap<String, ImageBitmap>()
private val BhTileNone = ConcurrentHashMap.newKeySet<String>()

// Dark tile with a hand-drawn white line logo
@Composable
private fun BhHandTile(kind: String) {
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF101010))
            .border(1.dp, Color(0x59FFFFFF), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(28.dp)) {
            val w = size.width
            val c = Color.White
            val st = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun p(x: Float, y: Float) = Offset(x * w, y * w)
            when (kind) {
                "messages" -> {
                    drawRoundRect(c, p(0.10f, 0.14f), Size(0.80f * w, 0.56f * w), CornerRadius(0.20f * w), style = st)
                    val tail = Path().apply {
                        moveTo(0.28f * w, 0.70f * w)
                        lineTo(0.20f * w, 0.88f * w)
                        lineTo(0.46f * w, 0.70f * w)
                    }
                    drawPath(tail, c, style = st)
                }
                "compass" -> {
                    drawCircle(color = c, radius = 0.42f * w, style = st)
                    val needle = Path().apply {
                        moveTo(0.68f * w, 0.32f * w)
                        lineTo(0.55f * w, 0.55f * w)
                        lineTo(0.32f * w, 0.68f * w)
                        lineTo(0.45f * w, 0.45f * w)
                        close()
                    }
                    drawPath(needle, c, style = st)
                }
                "tips" -> {
                    val bulb = Path().apply {
                        arcTo(Rect(0.23f * w, 0.13f * w, 0.77f * w, 0.67f * w), 135f, 270f, true)
                        lineTo(0.60f * w, 0.72f * w)
                        lineTo(0.40f * w, 0.72f * w)
                        close()
                    }
                    drawPath(bulb, c, style = st)
                    drawLine(c, p(0.40f, 0.80f), p(0.60f, 0.80f), st.width, StrokeCap.Round)
                    drawLine(c, p(0.44f, 0.88f), p(0.56f, 0.88f), st.width, StrokeCap.Round)
                }
                "hola" -> {
                    val wave = Path().apply {
                        moveTo(0.10f * w, 0.55f * w)
                        cubicTo(0.30f * w, 0.25f * w, 0.40f * w, 0.25f * w, 0.50f * w, 0.50f * w)
                        cubicTo(0.60f * w, 0.75f * w, 0.70f * w, 0.75f * w, 0.90f * w, 0.45f * w)
                    }
                    drawPath(wave, c, style = st)
                }
                "egovph" -> {
                    drawCircle(color = c, radius = 0.17f * w, style = st)
                    for (i in 0 until 8) {
                        val ang = Math.toRadians(i * 45.0)
                        val cx = Math.cos(ang).toFloat()
                        val cy = Math.sin(ang).toFloat()
                        drawLine(
                            c,
                            p(0.5f + cx * 0.27f, 0.5f + cy * 0.27f),
                            p(0.5f + cx * 0.42f, 0.5f + cy * 0.42f),
                            st.width, StrokeCap.Round
                        )
                    }
                }
                "visha" -> {
                    drawCircle(color = c, radius = 0.42f * w, style = st)
                    val play = Path().apply {
                        moveTo(0.42f * w, 0.33f * w)
                        lineTo(0.68f * w, 0.50f * w)
                        lineTo(0.42f * w, 0.67f * w)
                        close()
                    }
                    drawPath(play, c, style = st)
                }
                "xtheme" -> {
                    drawRoundRect(c, p(0.12f, 0.12f), Size(0.50f * w, 0.50f * w), CornerRadius(0.12f * w), style = st)
                    drawRoundRect(c, p(0.38f, 0.38f), Size(0.50f * w, 0.50f * w), CornerRadius(0.12f * w), style = st)
                }
                                "acewin" -> {
                    drawRoundRect(c, p(0.22f, 0.10f), Size(0.56f * w, 0.80f * w), CornerRadius(0.10f * w), style = st)
                    val gem = Path().apply {
                        moveTo(0.50f * w, 0.32f * w)
                        lineTo(0.64f * w, 0.50f * w)
                        lineTo(0.50f * w, 0.68f * w)
                        lineTo(0.36f * w, 0.50f * w)
                        close()
                    }
                    drawPath(gem, c, style = st)
                }
                                   "ai gallery" -> {
                    drawRoundRect(c, p(0.10f, 0.14f), Size(0.80f * w, 0.72f * w), CornerRadius(0.14f * w), style = st)
                    drawCircle(color = c, radius = 0.07f * w, center = p(0.34f, 0.36f), style = st)
                    val hills = Path().apply {
                        moveTo(0.12f * w, 0.76f * w)
                        lineTo(0.38f * w, 0.52f * w)
                        lineTo(0.56f * w, 0.68f * w)
                        lineTo(0.68f * w, 0.58f * w)
                        lineTo(0.88f * w, 0.76f * w)
                    }
                    drawPath(hills, c, style = st)
                }
                "calculator" -> {
                    drawRoundRect(c, p(0.20f, 0.08f), Size(0.60f * w, 0.84f * w), CornerRadius(0.10f * w), style = st)
                    drawRoundRect(c, p(0.30f, 0.18f), Size(0.40f * w, 0.16f * w), CornerRadius(0.03f * w), style = st)
                    for (yy in listOf(0.50f, 0.64f, 0.78f)) {
                        for (xx in listOf(0.36f, 0.50f, 0.64f)) {
                            drawCircle(color = c, radius = 0.028f * w, center = p(xx, yy))
                        }
                    }
                }             
                "bingo plus" -> {
                    drawCircle(color = c, radius = 0.42f * w, style = st)
                    drawCircle(color = c, radius = 0.20f * w, style = st)
                }
            }
        }
    }
}

// All apps icon: dark outline tile for simple apps, normal icon for the rest
@Composable
fun BhAllAppsIcon(a: AppItem, style: Int, pal: Pal) {
    val hand = remember(a.label) { bhHandKind(a.label) }
    if (hand != null) {
        BhHandTile(hand)
        return
    }
    val mode = remember(a.pkg, a.label) { bhTileMode(a) }
    if (mode == 2) {
        AppIcon(a, style, pal, 48.dp)
    } else {
        val ctx = LocalContext.current
        val state by produceState(
            initialValue = (BhTileCache.containsKey(a.pkg) || BhTileNone.contains(a.pkg)) to BhTileCache[a.pkg],
            a.pkg
        ) {
            if (!value.first) {
                val img = withContext(Dispatchers.Default) { bhMakeOutline(ctx, a, strict = mode == 0) }
                if (img != null) BhTileCache[a.pkg] = img else BhTileNone.add(a.pkg)
                value = true to img
            }
        }
        val (done, img) = state
        when {
            !done -> Box(Modifier.size(48.dp))
            img != null -> Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF101010))
                    .border(1.dp, Color(0x59FFFFFF), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(img, contentDescription = a.label, modifier = Modifier.size(28.dp))
            }
            else -> AppIcon(a, style, pal, 48.dp)
        }
    }
}
