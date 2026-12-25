package com.abdelhak.haktv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AutoIptvCloudStatus(
    val ok: Boolean,
    val updatedAt: String = "",
    val totalChecked: Int = 0,
    val onlineCount: Int = 0,
    val error: String = ""
)

object CloudAutoSyncManager {
    private val GEMINI_MODELS = listOf(
        "gemini-3.8-flash",
        "gemini-3.6-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite"
    )

    suspend fun verifyGitHubToken(token: String): Result<String> = withContext(Dispatchers.IO) {
        val clean = token.trim()
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("أدخل مفتاح GitHub أولاً"))
        try {
            val conn = (URL("https://api.github.com/user").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("Authorization", "Bearer $clean")
            }
            try {
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    return@withContext Result.failure(RuntimeException("المفتاح غير صالح أو منتهي (HTTP $code)"))
                }
                val login = JSONObject(body).optString("login", "")
                if (login.isBlank()) Result.failure(RuntimeException("تعذّر قراءة اسم حساب GitHub"))
                else Result.success(login)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("تعذّر الاتصال بـ GitHub: ${e.message ?: "تحقق من الإنترنت"}"))
        }
    }

    suspend fun fetchIptvStatus(ownerRepo: String, branch: String = "main"): AutoIptvCloudStatus =
        withContext(Dispatchers.IO) {
            val clean = ownerRepo.trim().trim('/')
            if (!clean.contains("/")) return@withContext AutoIptvCloudStatus(false, error = "اكتب اسم المستودع بصيغة owner/repo")
            val url = "https://raw.githubusercontent.com/$clean/$branch/status.json?t=${System.currentTimeMillis()}"
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 12000
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        return@withContext AutoIptvCloudStatus(false, error = "ملف status.json غير جاهز بعد")
                    }
                    val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val o = JSONObject(text)
                    AutoIptvCloudStatus(
                        ok = true,
                        updatedAt = o.optString("updated_at", ""),
                        totalChecked = o.optInt("total_checked", 0),
                        onlineCount = o.optInt("online_count", 0)
                    )
                } finally {
                    conn.disconnect()
                }
            } catch (_: Exception) {
                AutoIptvCloudStatus(false, error = "تعذّر جلب حالة القنوات الآن")
            }
        }

    suspend fun triggerIptvWorkflow(token: String, ownerRepo: String, branch: String = "main"): Pair<Boolean, String> =
        withContext(Dispatchers.IO) {
            val clean = ownerRepo.trim().trim('/')
            if (token.isBlank() || !clean.contains("/")) {
                return@withContext false to "تأكد من تسجيل الدخول إلى GitHub وكتابة owner/repo"
            }
            try {
                val url = "https://api.github.com/repos/$clean/actions/workflows/update_iptv.yml/dispatches"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15000
                    readTimeout = 20000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("Authorization", "Bearer ${token.trim()}")
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                try {
                    val body = JSONObject().put("ref", branch.ifBlank { "main" }).toString()
                    conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    if (code in 200..299) true to "🚀 تم تشغيل فحص القنوات التلقائي في GitHub!"
                    else false to "تعذّر التشغيل (HTTP $code) — تأكد أن ملف update_iptv.yml موجود."
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                false to (e.message ?: "خطأ في الاتصال")
            }
        }

    suspend fun generateReleaseNotes(
        geminiKey: String,
        versionName: String,
        shortHint: String
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val hint = shortHint.trim().ifBlank { "تحسينات عامة في السرعة والاستقرار وإضافة قنوات جديدة" }
        val localNotes = "• تحديث شامل للنسخة v$versionName\n• $hint\n• تحسين سرعة فتح القنوات واستقرار البث"
        val localAnn = "🚀 يتوفر الآن تحديث جديد ABDELHAK TV v$versionName: $hint"
        if (geminiKey.isBlank()) return@withContext localNotes to localAnn

        val prompt = """
اكتب بالعربية الفصيحة السهلة ملاحظات تحديث قصيرة وجذابة لتطبيق تلفاز أندرويد اسمه ABDELHAK TV للإصدار v$versionName.
الملاحظة من المالك: $hint
أعد فقط 3 إلى 4 أسطر مختصرة تبدأ برمز • بدون مقدمات أو عناوين زائدة.
        """.trim()

        for (model in GEMINI_MODELS) {
            try {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${geminiKey.trim()}"
                val payload = JSONObject()
                    .put(
                        "contents",
                        JSONArray().put(
                            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                        )
                    )
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 12000
                    readTimeout = 20000
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                try {
                    conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                    if (conn.responseCode in 200..299) {
                        val txt = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val ans = JSONObject(txt)
                            .optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                            ?.optJSONObject(0)
                            ?.optString("text", "")
                            ?.trim()
                            .orEmpty()
                        if (ans.isNotBlank()) {
                            return@withContext ans to "🚀 تحديث جديد v$versionName متوفر الآن! ${hint.take(90)}"
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (_: Exception) {
                continue
            }
        }
        localNotes to localAnn
    }
}
