package com.example.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val buildNumber: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String,
    val commitSha: String
)

object AppUpdateChecker {
    private const val LATEST_VERSION_URL =
        "https://github.com/${BuildConfig.GITHUB_REPO}/releases/download/latest/version.json"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun checkForUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val currentBuild = BuildConfig.BUILD_NUMBER
        if (currentBuild <= 0) return@withContext null

        try {
            val request = Request.Builder()
                .url("$LATEST_VERSION_URL?t=${System.currentTimeMillis()}")
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@withContext null
                val json = JSONObject(body)
                val remoteBuild = json.optInt("buildNumber", 0)
                val apkUrl = json.optString("apkUrl", "").trim()
                if (remoteBuild > currentBuild && apkUrl.startsWith("https://")) {
                    AppUpdateInfo(
                        buildNumber = remoteBuild,
                        versionName = json.optString("versionName", BuildConfig.VERSION_NAME),
                        apkUrl = apkUrl,
                        notes = json.optString("notes", "Naya SRPL update ready hai!"),
                        commitSha = json.optString("commit", "")
                    )
                } else {
                    null
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun getAppSigningFingerprint(context: Context, algorithm: String = "SHA-1"): String {
        return try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
            }

            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pkgInfo.signingInfo ?: return "Unavailable"
                if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures
            }

            val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return "Unavailable"
            val digest = MessageDigest.getInstance(algorithm).digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        } catch (_: Throwable) {
            "Unavailable"
        }
    }
}
