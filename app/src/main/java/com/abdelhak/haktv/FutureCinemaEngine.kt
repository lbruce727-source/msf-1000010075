package com.abdelhak.haktv

import android.content.Context
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Futuristic cinema & intelligence helpers for ABDELHAK TV v10.4.0-ultra:
 * - Haptic Match Pulse (goal / kickoff / whistle vibrations)
 * - Smart Night Whisper Audio (LoudnessEnhancer)
 * - Zero-Click Predictive Habit tracker per time-of-day
 * - Ambilight Edge Glow & HUD Glance Overlay
 */
object FutureCinemaEngine {

    private const val PREF_HABITS = "haktv_habits_v104"

    private fun vibrator(ctx: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    /** 3 celebratory strong pulses for a live goal */
    fun triggerGoalPulse(ctx: Context) {
        val v = vibrator(ctx) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 120, 90, 120, 90, 260)
                val amps = intArrayOf(0, 230, 0, 230, 0, 255)
                v.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(longArrayOf(0, 120, 90, 120, 90, 260), -1)
            }
        }
    }

    /** 2 quick pulses for kickoff / important alert */
    fun triggerKickoffPulse(ctx: Context) {
        val v = vibrator(ctx) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 70, 80, 90), -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(longArrayOf(0, 70, 80, 90), -1)
            }
        }
    }

    /** Soft long pulse for end of match or prayer reminder */
    fun triggerSoftPulse(ctx: Context) {
        val v = vibrator(ctx) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(180L, 140))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(180L)
            }
        }
    }

    fun currentTimeSlot(): String {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (h) {
            in 5..11 -> "morning"
            in 12..16 -> "afternoon"
            in 17..22 -> "evening"
            else -> "night"
        }
    }

    fun currentSlotLabelAr(): String = when (currentTimeSlot()) {
        "morning" -> "صباحك المعتاد"
        "afternoon" -> "ظهيرتك المعتادة"
        "evening" -> "سهرتك المعتادة"
        else -> "مشاهدتك الليلية"
    }

    /** Locally tracks which channel the user opens most in each time slot (Zero-Click Home) */
    fun recordChannelHabit(ctx: Context, channelId: String) {
        if (channelId.isBlank()) return
        val slot = currentTimeSlot()
        val sp = ctx.getSharedPreferences(PREF_HABITS, Context.MODE_PRIVATE)
        val key = "slot_${slot}_$channelId"
        sp.edit().putInt(key, sp.getInt(key, 0) + 1).apply()
    }

    fun predictedChannelIdForNow(ctx: Context): String? {
        val prefix = "slot_${currentTimeSlot()}_"
        val sp = ctx.getSharedPreferences(PREF_HABITS, Context.MODE_PRIVATE)
        val best = sp.all.entries
            .filter { it.key.startsWith(prefix) && (it.value as? Int ?: 0) >= 2 }
            .maxByOrNull { it.value as? Int ?: 0 }
        return best?.key?.removePrefix(prefix)
    }

    fun applyNightWhisperBoost(audioSessionId: Int, enabled: Boolean): LoudnessEnhancer? {
        if (!enabled || audioSessionId <= 0) return null
        return runCatching {
            LoudnessEnhancer(audioSessionId).apply {
                // Gentle dialogue clarity lift (+350 mB = +3.5 dB)
                setTargetGain(350)
                setEnabled(true)
            }
        }.getOrNull()
    }

    fun formatMb(mb: Double): String = String.format(Locale.US, "%.1f MB", mb)
}

/**
 * Subtle Ambilight cinema halo around player edges reacting to live mood / playback / prayer.
 */
@Composable
fun AmbilightEdgeGlow(
    glowColor: Color,
    intensity: Float = 0.28f,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "ambilight")
    val pulse by inf.animateFloat(
        initialValue = intensity * 0.55f,
        targetValue = intensity,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambilightPulse"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .border(
                width = 4.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        glowColor.copy(alpha = pulse),
                        Color.Transparent,
                        glowColor.copy(alpha = pulse * 0.85f)
                    )
                ),
                shape = RoundedCornerShape(0.dp)
            )
    )
}

/**
 * Translucent futuristic cockpit HUD card shown on long-press inside the player.
 */
@Composable
fun HudGlanceOverlay(
    channelName: String,
    speedText: String,
    dataUsedMb: Double,
    budgetMb: Int,
    nextPrayerLabel: String,
    liveMatchSummary: String,
    modifier: Modifier = Modifier
) {
    val nowTime = SimpleDateFormat("HH:mm", Locale.US).format(Date())
    val budgetTxt = if (budgetMb > 0) {
        "${FutureCinemaEngine.formatMb(dataUsedMb)} / ${budgetMb} MB"
    } else {
        FutureCinemaEngine.formatMb(dataUsedMb)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xD9050A14))
                .border(1.2.dp, Color(0xFF00E5FF).copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⚡ HUD · لوحة البث الحية", color = Color(0xFF00E5FF), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text(nowTime, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text(channelName, color = Color(0xFFE2E8F0), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HudStat("السرعة", speedText.ifBlank { "مستقرة" }, Color(0xFF34D399))
                HudStat("الاستهلاك", budgetTxt, if (budgetMb > 0 && dataUsedMb >= budgetMb * 0.75) Color(0xFFFBBF24) else Color(0xFF38BDF8))
            }
            if (nextPrayerLabel.isNotBlank()) {
                Text("🕌 الصلاة القادمة: $nextPrayerLabel", color = Color(0xFFFDE68A), fontSize = 11.5.sp)
            }
            if (liveMatchSummary.isNotBlank()) {
                Text("⚽ $liveMatchSummary", color = Color(0xFF6EE7B7), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(1.dp))
            Text("ارفع إصبعك لإخفاء اللوحة", color = Color(0xFF94A3B8), fontSize = 9.5.sp)
        }
    }
}

@Composable
private fun HudStat(label: String, value: String, color: Color) {
    Column {
        Text(label, color = Color(0xFF94A3B8), fontSize = 10.sp)
        Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}
