package com.ledge.launcher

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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

// All apps icon: dark outline tile for simple apps, normal icon for the rest
@Composable
fun BhAllAppsIcon(a: AppItem, style: Int, pal: Pal) {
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
