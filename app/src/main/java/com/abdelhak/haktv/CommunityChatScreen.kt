package com.abdelhak.haktv

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CommunityChatMessage(
    val id: String,
    val sender: String,
    val text: String,
    val timeLabel: String,
    val audioPath: String = "",
    val isMine: Boolean = true,
    val senderDeviceId: String = "",
    val isOwner: Boolean = false
)

private fun chatAvatarColor(key: String): Color {
    val palette = listOf(
        Color(0xFF00E5FF),
        Color(0xFF34D399),
        Color(0xFFFBBF24),
        Color(0xFFA78BFA),
        Color(0xFFF472B6),
        Color(0xFF38BDF8),
        Color(0xFFFB923C)
    )
    val idx = (key.hashCode().let { if (it < 0) -it else it }) % palette.size
    return palette[idx]
}

@Composable
fun CommunityChatDialog(
    accentPrimary: Color,
    chatEnabled: Boolean = true,
    isBanned: Boolean = false,
    isMuted: Boolean = false,
    isOwner: Boolean = false,
    isMod: Boolean = false,
    pinnedNotice: String = "",
    slowModeSeconds: Int = 0,
    onBanSender: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val bg = Color(0xFF060509)
    val card = Color(0xFF110E18)
    val emerald = Color(0xFF10D98D)
    val crimson = Color(0xFFFF2E5B)
    val sky = Color(0xFF38BDF8)
    val textMain = Color(0xFFF8F7FA)
    val textAsh = Color(0xFF9C98A8)
    val scope = rememberCoroutineScope()
    var cloudStatus by remember { mutableStateOf("جارٍ الاتصال بـ Firebase...") }

    val myDeviceId = remember { HakTvStore.getDeviceId(ctx) }
    var nickname by remember { mutableStateOf(HakTvStore.getChatNickname(ctx)) }
    var draft by remember { mutableStateOf("") }
    var editingMsgId by remember { mutableStateOf("") }
    var lastSentAtMs by remember { mutableStateOf(0L) }
    val canModerate = isOwner || isMod
    var messages by remember {
        mutableStateOf(
            HakTvStore.getLocalChatMessages(ctx).ifEmpty {
                listOf(
                    CommunityChatMessage(
                        id = "sys_welcome",
                        sender = "إدارة ABDELHAK TV",
                        text = "مرحباً بكم في دردشة المجتمع! يمكنك الكتابة أو تسجيل رسالة صوتية مباشرة. (وضع المعاينة المحلي — لربط الدردشة الحية بين كل الهواتف يُربط بخادم Firebase مستقبلاً).",
                        timeLabel = "الآن",
                        isMine = false
                    )
                )
            }
        )
    }

    var isRecording by remember { mutableStateOf(false) }
    var activeRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var currentAudioFile by remember { mutableStateOf<File?>(null) }
    var playingId by remember { mutableStateOf("") }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    val voiceDir = remember { File(ctx.filesDir, "voice_notes") }

    // Live Firebase Firestore sync every 3 seconds
    LaunchedEffect(nickname) {
        while (true) {
            val (ok, cloudMsgs) = FirebaseCloudBridge.fetchChatMessages(voiceDir, nickname.ifBlank { HakTvStore.defaultUniqueNickname(ctx) }, myDeviceId)
            if (ok) {
                cloudStatus = "🟢 متصل مباشرة بـ Firebase"
                if (cloudMsgs.isNotEmpty()) {
                    messages = cloudMsgs
                    HakTvStore.saveLocalChatMessages(ctx, cloudMsgs.takeLast(80))
                }
            } else {
                cloudStatus = "🟡 وضع محلي (تحقّق من تفعيل Firestore)"
            }
            delay(3_000L)
        }
    }

    val nowTime = {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    fun persist(list: List<CommunityChatMessage>) {
        messages = list
        HakTvStore.saveLocalChatMessages(ctx, list.takeLast(80))
    }

    fun stopRecordingAndSend() {
        val rec = activeRecorder
        val f = currentAudioFile
        activeRecorder = null
        isRecording = false
        try {
            rec?.stop()
        } catch (_: Exception) {}
        try {
            rec?.release()
        } catch (_: Exception) {}
        if (f != null && f.exists() && f.length() > 500) {
            val msg = CommunityChatMessage(
                id = "v_${System.currentTimeMillis()}",
                sender = run {
                                            val raw = nickname.trim().ifBlank { HakTvStore.defaultUniqueNickname(ctx) }
                                            if (!isOwner && (raw.contains("إدارة") || raw.contains("المالك") || raw.lowercase().contains("admin"))) HakTvStore.defaultUniqueNickname(ctx) else raw
                                        },
                text = "🎤 رسالة صوتية",
                timeLabel = nowTime(),
                audioPath = f.absolutePath,
                isMine = true,
                senderDeviceId = myDeviceId,
                isOwner = isOwner
            )
            persist(messages + msg)
            scope.launch {
                val ok = FirebaseCloudBridge.sendChatMessage(msg.sender, msg.text, msg.timeLabel, audioFile = f, senderDeviceId = myDeviceId, isOwner = isOwner)
                if (!ok) Toast.makeText(ctx, "تم الحفظ محلياً (لم يتم الرفع لـ Firebase).", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(ctx, "التسجيل قصير جداً — حاول مرة أخرى.", Toast.LENGTH_SHORT).show()
        }
    }

    fun startRecording() {
        try {
            val dir = File(ctx.filesDir, "voice_notes").apply { mkdirs() }
            val outFile = File(dir, "vn_${System.currentTimeMillis()}.m4a")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(ctx)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            currentAudioFile = outFile
            activeRecorder = rec
            isRecording = true
        } catch (_: Exception) {
            isRecording = false
            Toast.makeText(ctx, "تعذّر تشغيل الميكروفون.", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
        else Toast.makeText(ctx, "يرجى السماح بصلاحية الميكروفون للتسجيل الصوتي.", Toast.LENGTH_SHORT).show()
    }

    fun toggleAudioPlayback(msg: CommunityChatMessage) {
        if (msg.audioPath.isBlank()) return
        try {
            activePlayer?.stop()
            activePlayer?.release()
        } catch (_: Exception) {}
        activePlayer = null
        if (playingId == msg.id) {
            playingId = ""
            return
        }
        try {
            val mp = MediaPlayer().apply {
                setDataSource(msg.audioPath)
                prepare()
                setOnCompletionListener { playingId = "" }
                start()
            }
            activePlayer = mp
            playingId = msg.id
        } catch (_: Exception) {
            playingId = ""
            Toast.makeText(ctx, "تعذّر تشغيل الرسالة الصوتية.", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { activeRecorder?.release() } catch (_: Exception) {}
            try { activePlayer?.release() } catch (_: Exception) {}
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 460.dp, max = 600.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(bg)
                .border(1.dp, accentPrimary.copy(0.45f), RoundedCornerShape(24.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("💬 دردشة المجتمع (نص + صوت)", color = accentPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                    Text(cloudStatus, color = if (cloudStatus.startsWith("🟢")) emerald else sky, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    "إغلاق",
                    color = textAsh,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onDismiss() }.padding(6.dp)
                )
            }

            if (pinnedNotice.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentPrimary.copy(0.14f))
                        .border(0.7.dp, accentPrimary.copy(0.55f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("📌 $pinnedNotice", color = accentPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it; HakTvStore.setChatNickname(ctx, it) },
                label = { Text("اسمك المستعار في الدردشة", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentPrimary,
                    unfocusedBorderColor = Color.White.copy(0.15f),
                    focusedTextColor = textMain,
                    unfocusedTextColor = textMain
                )
            )

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { m ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (m.isMine) Arrangement.Start else Arrangement.End
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 260.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (m.isMine) emerald.copy(0.16f) else card)
                                .border(0.7.dp, if (m.isMine) emerald.copy(0.45f) else Color.White.copy(0.14f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    val avColor = if (m.isOwner) Color(0xFFFBBF24) else chatAvatarColor(m.senderDeviceId.ifBlank { m.sender })
                                    Box(
                                        modifier = Modifier.size(18.dp).clip(CircleShape).background(avColor.copy(0.24f)).border(0.8.dp, avColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(m.sender.trim().take(1).ifBlank { "م" }, color = avColor, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text(
                                        if (m.isOwner) "${m.sender} 👑" else m.sender,
                                        color = if (m.isOwner) Color(0xFFFBBF24) else avColor,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(m.timeLabel, color = textAsh, fontSize = 8.5.sp)
                                if (m.id != "sys_welcome" && (m.isMine || canModerate)) {
                                    if (m.isMine && m.audioPath.isBlank()) {
                                        Text(
                                            "✏️",
                                            fontSize = 10.sp,
                                            modifier = Modifier.clickable {
                                                editingMsgId = m.id
                                                draft = m.text.removeSuffix(" (مُعدّلة)")
                                            }
                                        )
                                    }
                                    Text(
                                        "🗑",
                                        fontSize = 11.sp,
                                        modifier = Modifier.clickable {
                                            persist(messages.filterNot { it.id == m.id })
                                            scope.launch { FirebaseCloudBridge.deleteChatMessage(m.id) }
                                        }
                                    )
                                }
                                if (canModerate && m.id != "sys_welcome" && !m.isMine && !m.isOwner) {
                                    Text(
                                        "🚫",
                                        fontSize = 11.sp,
                                        modifier = Modifier.clickable {
                                            onBanSender(m.senderDeviceId.ifBlank { m.sender })
                                            Toast.makeText(ctx, "تم حظر «${m.sender}» من الدردشة", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                            if (m.audioPath.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(if (playingId == m.id) crimson else sky.copy(0.22f))
                                        .clickable { toggleAudioPlayback(m) }
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(if (playingId == m.id) "⏹ إيقاف" else "▶ تشغيل الصوت", color = textMain, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text(m.text, color = textMain, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }

            if (!chatEnabled && !isOwner) {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(crimson.copy(0.18f)).border(0.7.dp, crimson.copy(0.55f), RoundedCornerShape(10.dp)).padding(8.dp)
                ) {
                    Text("⏸ الدردشة متوقفة مؤقتاً من إدارة ABDELHAK TV.", color = crimson, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            } else if (isBanned && !isOwner) {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(crimson.copy(0.2f)).border(0.7.dp, crimson.copy(0.6f), RoundedCornerShape(10.dp)).padding(8.dp)
                ) {
                    Text("🚫 تم حظر حسابك أو جهازك من إرسال الرسائل في الدردشة.", color = crimson, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            } else if (isMuted && !canModerate) {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(accentPrimary.copy(0.18f)).border(0.7.dp, accentPrimary.copy(0.55f), RoundedCornerShape(10.dp)).padding(8.dp)
                ) {
                    Text("🔇 تم كتم حسابك مؤقتاً من الإرسال في الدردشة.", color = accentPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(AbdelhakAiEngine.quickChatReplies.size) { idx ->
                    val qr = AbdelhakAiEngine.quickChatReplies[idx]
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(card)
                            .border(0.6.dp, accentPrimary.copy(0.4f), RoundedCornerShape(99.dp))
                            .clickable { draft = qr }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(qr, color = textMain, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) crimson else emerald.copy(0.2f))
                        .border(1.dp, if (isRecording) crimson else emerald, CircleShape)
                        .clickable {
                            if (!chatEnabled && !isOwner) {
                                Toast.makeText(ctx, "الدردشة متوقفة مؤقتاً من الإدارة.", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            if (isBanned && !isOwner) {
                                Toast.makeText(ctx, "تم حظرك من إرسال الرسائل في الدردشة.", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            if (isMuted && !canModerate) {
                                Toast.makeText(ctx, "🔇 حسابك مكتوم مؤقتاً في الدردشة.", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            if (isRecording) {
                                stopRecordingAndSend()
                            } else {
                                val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (ok) startRecording() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isRecording) "⏹" else "🎤", fontSize = 18.sp)
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(if (isRecording) "جارٍ التسجيل... اضغط ⏹ للإرسال" else "اكتب رسالتك...", color = textAsh, fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = sky,
                        unfocusedBorderColor = Color.White.copy(0.16f),
                        focusedTextColor = textMain,
                        unfocusedTextColor = textMain
                    )
                )

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (draft.isNotBlank()) sky else card)
                        .clickable {
                            if (!chatEnabled && !isOwner) {
                                Toast.makeText(ctx, "الدردشة متوقفة مؤقتاً من الإدارة.", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            if (isBanned && !isOwner) {
                                Toast.makeText(ctx, "تم حظرك من إرسال الرسائل في الدردشة.", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            if (isMuted && !canModerate) {
                                Toast.makeText(ctx, "🔇 حسابك مكتوم مؤقتاً في الدردشة.", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            if (slowModeSeconds > 0 && !canModerate && editingMsgId.isBlank()) {
                                val elapsed = (System.currentTimeMillis() - lastSentAtMs) / 1000L
                                if (elapsed < slowModeSeconds) {
                                    val wait = slowModeSeconds - elapsed
                                    Toast.makeText(ctx, "⏳ الوضع البطيء: انتظر $wait ثانية.", Toast.LENGTH_SHORT).show()
                                    return@clickable
                                }
                            }
                            val txt = draft.trim()
                            val (allowed, reason) = AbdelhakAiEngine.moderateChatMessage(txt)
                            if (!allowed && !isOwner) {
                                Toast.makeText(ctx, reason, Toast.LENGTH_LONG).show()
                                return@clickable
                            }
                            if (txt.isNotBlank()) {
                                if (editingMsgId.isNotBlank()) {
                                    val targetId = editingMsgId
                                    val editedTxt = "$txt (مُعدّلة)"
                                    persist(messages.map { if (it.id == targetId) it.copy(text = editedTxt) else it })
                                    editingMsgId = ""
                                    draft = ""
                                    scope.launch {
                                        FirebaseCloudBridge.updateChatMessageText(targetId, editedTxt)
                                    }
                                } else {
                                    val newMsg = CommunityChatMessage(
                                        id = "msg_${System.currentTimeMillis()}",
                                        sender = run {
                                            val raw = nickname.trim().ifBlank { HakTvStore.defaultUniqueNickname(ctx) }
                                            if (!isOwner && (raw.contains("إدارة") || raw.contains("المالك") || raw.lowercase().contains("admin"))) HakTvStore.defaultUniqueNickname(ctx) else raw
                                        },
                                        text = txt,
                                        timeLabel = nowTime(),
                                        isMine = true
                                    )
                                    persist(messages + newMsg)
                                    draft = ""
                                    lastSentAtMs = System.currentTimeMillis()
                                    scope.launch {
                                        FirebaseCloudBridge.sendChatMessage(newMsg.sender, newMsg.text, newMsg.timeLabel, senderDeviceId = myDeviceId, isOwner = isOwner)
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Send, "إرسال", tint = if (draft.isNotBlank()) bg else textAsh, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}
