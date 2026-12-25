package com.abdelhak.haktv

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Plays a dignified Adhan audio stream when prayer time arrives for the user's Algerian wilaya,
 * displaying a clear reminder banner with manual Stop Adhan & Close controls.
 */
object AdhanAudioSources {
    val URLS = listOf(
        "https://www.islamcan.com/audio/adhan/azan1.mp3",
        "https://www.islamcan.com/audio/adhan/azan2.mp3"
    )
}

@Composable
fun AdhanAlertDialog(
    prayerName: String,
    wilayaName: String,
    quietMode: Boolean,
    accentPrimary: Color,
    onDismiss: () -> Unit
) {
    val bgCard = Color(0xFF100C18)
    val emerald = Color(0xFF10D98D)
    val crimson = Color(0xFFFF2E5B)
    val textMain = Color(0xFFF8F7FA)
    val textAsh = Color(0xFFB5B0C2)

    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var audioPlaying by remember { mutableStateOf(false) }

    fun stopAudio() {
        try {
            player?.stop()
        } catch (_: Exception) {}
        try {
            player?.release()
        } catch (_: Exception) {}
        player = null
        audioPlaying = false
    }

    LaunchedEffect(prayerName, quietMode) {
        if (quietMode) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            for (url in AdhanAudioSources.URLS) {
                try {
                    val mp = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        setDataSource(url)
                        prepare()
                        setOnCompletionListener {
                            audioPlaying = false
                        }
                        start()
                    }
                    player = mp
                    audioPlaying = true
                    break
                } catch (_: Exception) {
                    // try next fallback source
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopAudio() }
    }

    Dialog(onDismissRequest = { stopAudio(); onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1E1428), bgCard, Color(0xFF0A0810))
                    )
                )
                .border(1.5.dp, accentPrimary.copy(0.75f), RoundedCornerShape(24.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("🕌", fontSize = 38.sp)
            Text(
                "حان الآن وقت صلاة $prayerName",
                color = accentPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                textAlign = TextAlign.Center
            )
            Text(
                "حسب توقيت $wilayaName",
                color = emerald,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentPrimary.copy(0.12f))
                    .border(0.8.dp, accentPrimary.copy(0.4f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    "«لا تُلهِك المشاهدة عن الصلاة»\nالصلاة خير من الدنيا وما فيها — بادر بأدائها في وقتها.",
                    color = textMain,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (quietMode) {
                Text("🌙 وضع الفجر الهادئ مفعّل (بدون صوت)", color = textAsh, fontSize = 10.5.sp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (audioPlaying) {
                    Button(
                        onClick = { stopAudio() },
                        colors = ButtonDefaults.buttonColors(containerColor = crimson),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🔇 إيقاف الأذان", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
                Button(
                    onClick = { stopAudio(); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = accentPrimary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("إغلاق اللافتة", color = Color(0xFF060509), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        }
    }
}
