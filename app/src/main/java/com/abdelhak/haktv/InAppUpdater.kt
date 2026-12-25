package com.abdelhak.haktv

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class GitHubUploadResult(
    val ok: Boolean,
    val downloadUrl: String = "",
    val message: String = ""
)

object InAppUpdater {

    suspend fun downloadApk(
        ctx: Context,
        urlStr: String,
        onProgress: (Float, String) -> Unit
    ): Pair<File?, String> = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(ctx.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "abdelhak_tv_update.apk")
            if (outFile.exists()) outFile.delete()

            var currentUrl = urlStr.trim()
            var conn: HttpURLConnection? = null
            var redirects = 0
            while (redirects < 6) {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 45_000
                    setRequestProperty("User-Agent", "AbdelhakTV-Updater/10.4")
                }
                val code = conn.responseCode
                if (code in 301..308) {
                    val loc = conn.getHeaderField("Location").orEmpty()
                    conn.disconnect()
                    if (loc.isBlank()) return@withContext null to "رابط إعادة التوجيه فارغ"
                    currentUrl = if (loc.startsWith("http")) loc else URL(URL(currentUrl), loc).toString()
                    redirects++
                } else break
            }
            val activeConn = conn ?: return@withContext null to "فشل الاتصال بالسيرفر"
            val code = activeConn.responseCode
            if (code !in 200..299) {
                activeConn.disconnect()
                return@withContext null to "فشل التحميل (HTTP $code)"
            }
            val total = activeConn.contentLengthLong.coerceAtLeast(1L)
            var readTotal = 0L
            val buf = ByteArray(16 * 1024)
            activeConn.inputStream.use { inp ->
                FileOutputStream(outFile).use { out ->
                    while (true) {
                        val n = inp.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        readTotal += n
                        val p = (readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        val mb = readTotal / (1024f * 1024f)
                        val tMb = total / (1024f * 1024f)
                        val lbl = if (total > 1000L) {
                            String.format(Locale.US, "%.1f / %.1f MB", mb, tMb)
                        } else {
                            String.format(Locale.US, "%.1f MB", mb)
                        }
                        withContext(Dispatchers.Main) { onProgress(p, lbl) }
                    }
                    out.flush()
                }
            }
            activeConn.disconnect()

            if (!isValidApkFile(outFile)) {
                outFile.delete()
                return@withContext null to "الملف المحمّل غير مكتمل أو ليس ملف APK صالحاً"
            }
            outFile to ""
        } catch (e: Exception) {
            null to (e.localizedMessage ?: "تعذّر تحميل التحديث")
        }
    }

    private fun isValidApkFile(f: File): Boolean {
        if (!f.exists() || f.length() < 150_000L) return false
        return try {
            f.inputStream().use { inp ->
                val h = ByteArray(4)
                val r = inp.read(h)
                r == 4 && h[0] == 0x50.toByte() && h[1] == 0x4B.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun canInstallPackages(ctx: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.packageManager.canRequestPackageInstalls()
        } else true
    }

    fun openInstallPermissionSettings(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${ctx.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                ctx.startActivity(i)
            }
        }
    }

    fun launchInstaller(ctx: Context, apkFile: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Direct APK upload from Owner's phone to GitHub Releases.
     * Token is supplied dynamically by Owner and stored locally only — never hardcoded.
     */
    suspend fun uploadApkToGitHubRelease(
        ctx: Context,
        apkUri: Uri,
        ownerRepo: String,
        githubToken: String,
        tagName: String,
        releaseNotes: String,
        onStatus: (String) -> Unit
    ): GitHubUploadResult = withContext(Dispatchers.IO) {
        val repo = ownerRepo.trim().removePrefix("https://github.com/").trim('/')
        val token = githubToken.trim()
        val tag = tagName.trim().ifBlank { "v-update" }
        if (!repo.contains("/")) return@withContext GitHubUploadResult(false, message = "أدخل المستودع بصيغة: owner/repo")
        if (token.isBlank()) return@withContext GitHubUploadResult(false, message = "أدخل رمز GitHub Token الخاص بك أولاً")

        try {
            withContext(Dispatchers.Main) { onStatus("جارٍ تجهيز الإصدار $tag على GitHub...") }
            // 1. Create release (or fetch existing if tag exists)
            val createBody = JSONObject()
                .put("tag_name", tag)
                .put("name", "Abdelhak TV $tag")
                .put("body", releaseNotes.ifBlank { "تحديث جديد لتطبيق Abdelhak TV" })
                .put("draft", false)
                .put("prerelease", false)
                .toString()

            var uploadUrl = ""
            val createConn = (URL("https://api.github.com/repos/$repo/releases").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("User-Agent", "AbdelhakTV-OwnerUploader")
                outputStream.use { it.write(createBody.toByteArray(Charsets.UTF_8)) }
            }
            val cCode = createConn.responseCode
            val cRaw = (if (cCode in 200..299) createConn.inputStream else createConn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            createConn.disconnect()

            if (cCode in 200..299) {
                uploadUrl = JSONObject(cRaw).optString("upload_url").substringBefore("{")
            } else if (cCode == 422) {
                // Tag already exists — fetch it
                val getConn = (URL("https://api.github.com/repos/$repo/releases/tags/$tag").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "AbdelhakTV-OwnerUploader")
                }
                val gCode = getConn.responseCode
                val gRaw = (if (gCode in 200..299) getConn.inputStream else getConn.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                getConn.disconnect()
                if (gCode in 200..299) {
                    uploadUrl = JSONObject(gRaw).optString("upload_url").substringBefore("{")
                }
            }
            if (uploadUrl.isBlank()) {
                return@withContext GitHubUploadResult(false, message = "تعذّر إنشاء الإصدار (HTTP $cCode)")
            }

            // 2. Copy picked APK to temp file to know exact length
            val tempApk = File(ctx.cacheDir, "owner_upload.apk")
            ctx.contentResolver.openInputStream(apkUri)?.use { inp ->
                FileOutputStream(tempApk).use { out -> inp.copyTo(out) }
            } ?: return@withContext GitHubUploadResult(false, message = "تعذّر قراءة ملف الـ APK المختار")

            if (!isValidApkFile(tempApk)) {
                tempApk.delete()
                return@withContext GitHubUploadResult(false, message = "الملف المختار ليس ملف APK صالحاً")
            }

            val assetName = "AbdelhakTV_${tag.replace(Regex("[^A-Za-z0-9._-]"), "_")}_${System.currentTimeMillis() % 10000}.apk"
            val sizeMb = String.format(Locale.US, "%.1f MB", tempApk.length() / (1024f * 1024f))
            withContext(Dispatchers.Main) { onStatus("جارٍ رفع $sizeMb إلى GitHub Releases...") }

            val upConn = (URL("$uploadUrl?name=$assetName").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20_000
                readTimeout = 120_000
                setFixedLengthStreamingMode(tempApk.length())
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("Content-Type", "application/vnd.android.package-archive")
                setRequestProperty("User-Agent", "AbdelhakTV-OwnerUploader")
            }
            tempApk.inputStream().use { inp ->
                upConn.outputStream.use { out -> inp.copyTo(out) }
            }
            val uCode = upConn.responseCode
            val uRaw = (if (uCode in 200..299) upConn.inputStream else upConn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            upConn.disconnect()
            tempApk.delete()

            if (uCode !in 200..299) {
                return@withContext GitHubUploadResult(false, message = "فشل رفع الـ APK (HTTP $uCode)")
            }
            val dlUrl = JSONObject(uRaw).optString("browser_download_url")
            if (dlUrl.isBlank()) {
                GitHubUploadResult(false, message = "تم الرفع لكن تعذّر استخراج رابط التحميل")
            } else {
                GitHubUploadResult(true, downloadUrl = dlUrl, message = "تم رفع ونشر $tag بنجاح ✅")
            }
        } catch (e: Exception) {
            GitHubUploadResult(false, message = e.localizedMessage ?: "خطأ أثناء الرفع")
        }
    }
}

@Composable
fun AppUpdateDialog(
    cfg: AppCloudConfig,
    currentVersionCode: Int,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var downloadedApk by remember { mutableStateOf<File?>(null) }

    val mandatory = cfg.updateMandatory || (cfg.minVersionCode > currentVersionCode)
    val verLabel = cfg.latestVersionName.ifBlank { "Build ${cfg.latestVersionCode}" }

    Dialog(
        onDismissRequest = { if (!mandatory && !downloading) onDismiss() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0E131F))
                .border(1.2.dp, Color(0xFF00E5FF).copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "🚀 تحديث جديد متوفر ($verLabel)",
                color = Color(0xFF00E5FF),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = cfg.releaseNotes.ifBlank { "تحسينات جديدة في سرعة البث والاستقرار والمزايا الذكية." },
                color = Color(0xFFE2E8F0),
                fontSize = 12.5.sp,
                lineHeight = 19.sp
            )

            if (downloading || progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp)),
                    color = Color(0xFF00E5FF),
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
            }
            if (statusText.isNotBlank()) {
                Text(statusText, color = Color(0xFFFDE68A), fontSize = 11.5.sp)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!mandatory && !downloading) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("لاحقاً", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    }
                }
                Button(
                    enabled = !downloading,
                    onClick = {
                        val ready = downloadedApk
                        if (ready != null && ready.exists()) {
                            if (!InAppUpdater.canInstallPackages(ctx)) {
                                statusText = "فعّل إذن تثبيت التطبيقات من هذا المصدر ثم اضغط تثبيت"
                                InAppUpdater.openInstallPermissionSettings(ctx)
                            } else {
                                InAppUpdater.launchInstaller(ctx, ready)
                            }
                            return@Button
                        }
                        if (cfg.updateUrl.isBlank()) {
                            statusText = "رابط التحديث غير متوفر حالياً."
                            return@Button
                        }
                        downloading = true
                        statusText = "جارٍ تحميل التحديث داخل التطبيق..."
                        scope.launch {
                            val (file, err) = InAppUpdater.downloadApk(ctx, cfg.updateUrl) { p, lbl ->
                                progress = p
                                statusText = "جارٍ التحميل ${(p * 100).toInt()}% ($lbl)"
                            }
                            downloading = false
                            if (file != null) {
                                downloadedApk = file
                                progress = 1f
                                if (!InAppUpdater.canInstallPackages(ctx)) {
                                    statusText = "اكتمل التحميل! فعّل إذن التثبيت ثم اضغط «تثبيت الآن»"
                                    InAppUpdater.openInstallPermissionSettings(ctx)
                                } else {
                                    statusText = "اكتمل التحميل — جارٍ فتح المثبّت..."
                                    InAppUpdater.launchInstaller(ctx, file)
                                }
                            } else {
                                statusText = err
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00E5FF),
                        contentColor = Color(0xFF040710)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text(
                        text = when {
                            downloading -> "جارٍ التحميل..."
                            downloadedApk != null -> "تثبيت الآن"
                            else -> "تحديث تلقائي الآن"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }

            if (cfg.updateUrl.isNotBlank() && !downloading) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cfg.updateUrl)))
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("فتح الرابط في المتصفح (احتياطي)", color = Color(0xFF94A3B8), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}
