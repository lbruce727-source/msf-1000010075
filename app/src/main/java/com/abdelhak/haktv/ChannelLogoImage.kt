package com.abdelhak.haktv

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object LogoCache {
    private val cache = object : LruCache<String, Bitmap>(160) {}

    suspend fun load(url: String): Bitmap? {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return null
        cache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0 AbdelhakTV/5.0")
                }
                if (conn.responseCode in 200..299) {
                    val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
                    conn.disconnect()
                    if (bmp != null) {
                        cache.put(url, bmp)
                        bmp
                    } else null
                } else {
                    conn.disconnect()
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}

@Composable
fun ChannelLogoBadge(name: String, logoUrl: String) {
    val gold = Color(0xFFF5B942)
    val crimson = Color(0xFFFF2E5B)
    var bitmap by remember(logoUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(logoUrl) {
        if (logoUrl.isNotBlank()) {
            bitmap = LogoCache.load(logoUrl)
        }
    }

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (bitmap != null) Color(0xFF1D1928) else Color.Transparent)
            .then(
                if (bitmap == null) Modifier.background(Brush.linearGradient(listOf(crimson.copy(0.28f), gold.copy(0.22f))))
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(4.dp)
            )
        } else {
            Text(name.take(2).uppercase(), color = gold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun MoviePosterImage(title: String, posterUrl: String, modifier: Modifier = Modifier) {
    val gold = Color(0xFFF5B942)
    val crimson = Color(0xFFFF2E5B)
    var bitmap by remember(posterUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(posterUrl) {
        if (posterUrl.isNotBlank()) {
            bitmap = LogoCache.load(posterUrl)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF23172B), crimson.copy(0.18f), Color(0xFF0E0B14))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                title.take(18),
                color = gold.copy(0.9f),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}
