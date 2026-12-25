package com.abdelhak.haktv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ChatMsg(val id: String, val text: String, val fromUser: Boolean)

private object LocalAiBrain {
    fun reply(query: String, totalChannels: Int, fridayOpen: Boolean, hasGeminiKey: Boolean = false): String {
        val q = query.lowercase()
        return when {
            listOf("تقطيع", "لا تعمل", "متوقف", "ثقيل", "بطء", "buffering", "اتصال").any { it in q } ->
                "إذا كانت قناة تتوقف أو تبطئ: افتح المشغّل ثم اضغط «🎛 الجودة» واختر 480p أو 360p، أو اضغط على «⚡ سيرفر 2» للتبديل لسيرفر بديل أسرع. التطبيق يفحص القنوات كل 15 دقيقة ويحذف المعطّلة تلقائياً."
            listOf("جودة", "hd", "4k", "1080", "720", "480", "360").any { it in q } ->
                "يمكنك التحكم في الجودة يدوياً بحرية كاملة من داخل المشغّل عبر زر «🎛 الجودة» والتبديل بين تلقائي و4K و1080p و720p و480p و360p و240p و144p."
            listOf("جمعة", "الكهف", "كهف", "قرآن").any { it in q } ->
                if (fridayOpen) "اليوم هو يوم الجمعة! قسم «يوم الجمعة — سورة الكهف كاملة» مفتوح الآن في تبويب الترفيه لتشغيلها بصوت كامل ومباشر."
                else "قسم «يوم الجمعة» يفتح تلقائياً كل يوم جمعة (بتوقيت الجزائر) لتلاوة سورة الكهف كاملة، ويُغلق تلقائياً باقي أيام الأسبوع."
            listOf("bein", "بين", "رياضة", "مباريات", "مباراة").any { it in q } ->
                "ستجد «🏆 باقة beIN» مرتبة تصاعدياً بالأرقام في الواجهة الرئيسية، وجدول «⚽ مباريات اليوم» مع تذكير قبل 15 دقيقة في تبويب الترفيه."
            listOf("عرب", "جزائر", "قنوات", "عدد").any { it in q } ->
                "يوجد حالياً $totalChannels قناة آمنة ومتاحة داخل التطبيق. ستجد «🇩🇿 قنوات الجزائر» و«🌍 القنوات العربية» في الواجهة الرئيسية وفي تبويب الدول."
            listOf("ألعاب", "لعبة", "ترفيه").any { it in q } ->
                "داخل تبويب «الترفيه» ستجد 3 ألعاب تعمل بدون إنترنت: إكس أو ضد الذكاء الاصطناعي، تحدي الذاكرة، ومسابقة كرة القدم والثقافة."
            listOf("بلد", "دولة", "مدينة", "جزائر", "من أين", "من اين", "وطن").any { it in q } ->
                "مصمم تطبيق ABDELHAK TV السيد عبد الحق بلهاشمي من الجزائر 🇩🇿."
            listOf("مفتاح", "gemini", "key", "ذكاء").any { it in q } ->
                if (hasGeminiKey) "مفتاح Gemini محفوظ داخل التطبيق بالفعل. إذا ظهر خطأ في الاتصال فتأكد من صحة المفتاح أو اتصال الإنترنت."
                else "لم يتم إضافة مفتاح Gemini بعد. يمكنك إضافته من لوحة المالك لتوسيع إجابات الذكاء الاصطناعي."
            listOf("مطور", "تصميم", "مصمم", "تواصل", "تلغرام", "telegram").any { it in q } ->
                "تطبيق ABDELHAK TV v9.0 ULTRA من تصميم وإشراف السيد عبد الحق بلهاشمي. للتواصل الرسمي عبر تلغرام: @kasim335."
            listOf("سلام", "مرحبا", "أهلا", "هلا", "صباح", "مساء").any { it in q } ->
                "أهلاً وسهلاً بك في ABDELHAK TV! أنا مساعدك الذكي المتاح على مدار الساعة. اسألني عن القنوات، الجودة، المباريات، يوم الجمعة، الألعاب، أو أي مشكلة تشغيل."
            else ->
                if (hasGeminiKey) "حالياً لديك $totalChannels قناة محمّلة وجاهزة. يمكنك أيضاً تجربة الأسئلة السريعة أعلاه."
                else "شكراً لسؤالك! يمكنك تجربة أزرار الأسئلة السريعة أعلاه، أو إضافة مفتاح Gemini في لوحة المالك للحصول على إجابات ذكاء اصطناعي أوسع في كل المواضيع. حالياً لديك $totalChannels قناة محمّلة وجاهزة."
        }
    }

    suspend fun askGemini(apiKey: String, question: String, totalChannels: Int): Pair<String?, String> =
        withContext(Dispatchers.IO) {
            val key = apiKey.trim()
            if (key.isBlank()) return@withContext null to ""
            try {
                val sys = "أنت مساعد ذكي رسمي داخل تطبيق البث المباشر ABDELHAK TV v9.0 من تصميم عبد الحق بلهاشمي (من الجزائر). لديك حالياً $totalChannels قناة. أجب بالعربية بأسلوب لبق ومختصر ومفيد بدون رموز ماركداون أو نجوم."
                val payload = JSONObject().put(
                    "contents", JSONArray().put(
                        JSONObject().put(
                            "parts", JSONArray().put(JSONObject().put("text", "$sys\nسؤال المستخدم: $question"))
                        )
                    )
                )
                val models = listOf("gemini-3.8-flash", "gemini-3.6-flash", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite")
                var lastErr = ""
                for (model in models) {
                    val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$key").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 9000
                        readTimeout = 14000
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("x-goog-api-key", key)
                    }
                    conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    conn.disconnect()
                    if (code in 200..299) {
                        val txt = JSONObject(raw)
                            .optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                            ?.optJSONObject(0)
                            ?.optString("text")
                            .orEmpty()
                        if (txt.isNotBlank()) return@withContext SmartHealthEngine.cleanAiText(txt) to ""
                    } else {
                        val msg = try {
                            JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty()
                        } catch (_: Exception) { "" }
                        lastErr = "HTTP $code" + if (msg.isNotBlank()) ": ${msg.take(70)}" else ""
                    }
                    if (code == 400 && lastErr.contains("API key", ignoreCase = true)) break
                    if (code == 401 || code == 403) break
                }
                null to lastErr
            } catch (e: Exception) {
                null to (e.message ?: "خطأ في الاتصال بالإنترنت")
            }
        }
}

@Composable
fun AiAssistantDialog(
    geminiKey: String,
    totalChannels: Int,
    accentPrimary: Color,
    onDismiss: () -> Unit
) {
    val bg = Color(0xFF060509)
    val card = Color(0xFF110E18)
    val emerald = Color(0xFF10D98D)
    val sky = Color(0xFF38BDF8)
    val textMain = Color(0xFFF8F7FA)
    val textAsh = Color(0xFF9C98A8)
    val scope = rememberCoroutineScope()
    val fridayOpen = remember { FridayKahfHelper.isFridayNow() }

    var input by remember { mutableStateOf("") }
    var thinking by remember { mutableStateOf(false) }
    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMsg(
                    "welcome",
                    "أهلاً بك! أنا روبوت الذكاء الاصطناعي داخل ABDELHAK TV — متاح 24/7 لمساعدتك في القنوات، الجودة، حل مشاكل التقطيع، المباريات، يوم الجمعة، والألعاب. كيف أساعدك؟",
                    fromUser = false
                )
            )
        )
    }

    val quickPrompts = listOf(
        "حل تقطيع القناة",
        "كيف أغيّر الجودة؟",
        "يوم الجمعة وسورة الكهف",
        "كم عدد القنوات؟",
        "من مصمم التطبيق؟"
    )

    fun send(text: String) {
        val q = text.trim()
        if (q.isBlank() || thinking) return
        messages = messages + ChatMsg("u_${System.currentTimeMillis()}", q, fromUser = true)
        input = ""
        thinking = true
        scope.launch {
            val (remote, errDetail) = LocalAiBrain.askGemini(geminiKey, q, totalChannels)
            val answer = when {
                !remote.isNullOrBlank() -> remote
                geminiKey.isNotBlank() && errDetail.isNotBlank() ->
                    "تعذّر الاتصال بـ Gemini ($errDetail). إجابة محلية سريعة: ${LocalAiBrain.reply(q, totalChannels, fridayOpen, hasGeminiKey = true)}"
                else -> LocalAiBrain.reply(q, totalChannels, fridayOpen, hasGeminiKey = geminiKey.isNotBlank())
            }
            messages = messages + ChatMsg("a_${System.currentTimeMillis()}", answer, fromUser = false)
            thinking = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 580.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(bg)
                .border(1.dp, accentPrimary.copy(0.45f), RoundedCornerShape(24.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(sky.copy(0.18f)).border(1.dp, sky, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text("🤖", fontSize = 18.sp) }
                    Column {
                        Text("مساعد ABDELHAK الذكي", color = accentPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text(if (geminiKey.isNotBlank()) "متصل بـ Gemini + الوضع المحلي" else "يعمل محلياً 24/7 بدون إنترنت", color = emerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "إغلاق", tint = textAsh)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(quickPrompts) { p ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(card)
                            .border(0.7.dp, sky.copy(0.4f), RoundedCornerShape(99.dp))
                            .clickable { send(p) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) { Text(p, color = sky, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { m ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (m.fromUser) Arrangement.Start else Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 260.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (m.fromUser) accentPrimary.copy(0.22f) else card)
                                .border(0.7.dp, if (m.fromUser) accentPrimary.copy(0.45f) else sky.copy(0.32f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(m.text, color = textMain, fontSize = 11.5.sp, lineHeight = 16.sp)
                        }
                    }
                }
                if (thinking) {
                    item(key = "thinking") {
                        Text("جارٍ التفكير...", color = sky, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("اكتب سؤالك هنا...", color = textAsh, fontSize = 11.5.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = sky,
                        unfocusedBorderColor = Color.White.copy(0.18f),
                        focusedTextColor = textMain,
                        unfocusedTextColor = textMain
                    )
                )
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (input.isNotBlank()) sky else card)
                        .clickable { send(input) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Send, "إرسال", tint = if (input.isNotBlank()) bg else textAsh, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
