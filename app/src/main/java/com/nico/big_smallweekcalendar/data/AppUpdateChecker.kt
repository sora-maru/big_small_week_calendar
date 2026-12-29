package com.nico.big_smallweekcalendar.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppRelease(val tag: String, val body: String, val downloadUrl: String)

internal class VersionFormatException : IllegalArgumentException("版本信息格式异常")

object AppUpdateChecker {
    private const val ENDPOINT = "https://api.github.com/repos/sora-maru/big_small_week_calendar/releases/latest"

    fun latestRelease(): AppRelease? {
        val connection = URL(ENDPOINT).openConnection() as HttpURLConnection
        val release = try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "BigSmallWeekCalendar (Android)")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) error("HTTP ${connection.responseCode}")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
        if (release.optBoolean("prerelease", false)) return null
        val tag = release.opt("tag_name") as? String ?: throw VersionFormatException()
        if ('-' in tag) return null
        parseVersionParts(tag)
        val assets = release.optJSONArray("assets")
        val apk = (0 until (assets?.length() ?: 0)).asSequence()
            .mapNotNull { assets?.optJSONObject(it) }
            .filter { it.optString("name").endsWith(".apk", ignoreCase = true) }
            .map { it.optString("browser_download_url") }
            .firstOrNull { it.startsWith("https://") }
        val url = apk ?: release.getString("html_url")
        require(url.startsWith("https://"))
        return AppRelease(
            tag = tag,
            body = if (release.isNull("body")) "" else release.optString("body").trim(),
            downloadUrl = url,
        )
    }
}

private val versionPattern = Regex("""[vV]?[0-9]+(\.[0-9]+)*""")

private fun parseVersionParts(version: String): List<Int> {
    if (!versionPattern.matches(version)) throw VersionFormatException()
    return version.removePrefix("v").removePrefix("V").split('.').map { it.toIntOrNull() ?: throw VersionFormatException() }
}

fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
    if ('-' in latestTag) return false
    val latest = parseVersionParts(latestTag)
    val current = parseVersionParts(currentVersion)
    for (index in 0 until maxOf(latest.size, current.size)) {
        val newPart = latest.getOrElse(index) { 0 }
        val oldPart = current.getOrElse(index) { 0 }
        if (newPart != oldPart) return newPart > oldPart
    }
    return false
}
