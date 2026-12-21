package com.daymark.app.update

object ReleaseNotesParser {

    /**
     * Extracts ONLY clean user-facing "New Features" bullet points from GitHub Release markdown.
     * Strips URLs, Full Changelog lines, commit hashes, PR references, and contributor noise.
     */
    fun extractCleanFeatureBullets(rawBody: String?): List<String> {
        if (rawBody.isNullOrBlank()) return emptyList()

        val lines = rawBody.lines()
        val featureSectionBullets = mutableListOf<String>()
        val generalBullets = mutableListOf<String>()
        var inFeatureSection = false

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            if (trimmed.startsWith("#")) {
                val heading = trimmed.trimStart('#').trim().lowercase()
                inFeatureSection = heading.contains("new feature") ||
                    heading.contains("what's new") ||
                    heading.contains("highlights") ||
                    heading.contains("features") ||
                    heading.contains("what's changed")
                continue
            }

            if (trimmed.startsWith("**Full Changelog**", ignoreCase = true) ||
                trimmed.contains("github.com/", ignoreCase = true) && trimmed.startsWith("http")
            ) {
                continue
            }

            if (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ")) {
                val cleaned = cleanBulletLine(trimmed.substring(2))
                if (cleaned.isNotBlank() && !isInternalOrAdminBullet(cleaned)) {
                    if (inFeatureSection) {
                        featureSectionBullets += cleaned
                    } else {
                        generalBullets += cleaned
                    }
                }
            }
        }

        val chosen = if (featureSectionBullets.isNotEmpty()) featureSectionBullets else generalBullets
        return chosen.distinct().take(8)
    }

    private fun isInternalOrAdminBullet(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("admin") ||
            lower.contains("admindashboard") ||
            lower.contains("admin dashboard") ||
            lower.contains("admin console") ||
            lower.contains("moderation") ||
            lower.contains("telemetry") ||
            lower.contains("analytics") ||
            lower.contains("broadcast") ||
            lower.contains("backend") ||
            lower.contains("endpoint") ||
            lower.contains("database migration") ||
            lower.contains("sql migration")
    }

    private fun cleanBulletLine(text: String): String {
        var result = text.trim()
        // Remove "by @user in https://..." GitHub auto-generated suffixes
        result = result.replace(Regex("""\s+by\s+@[\w-]+\s+in\s+https?://\S+""", RegexOption.IGNORE_CASE), "")
        // Remove standalone URLs and markdown links [text](url) -> text
        result = result.replace(Regex("""\[([^]]+)]\(https?://[^)]+\)"""), "$1")
        result = result.replace(Regex("""https?://\S+"""), "")
        // Remove trailing PR/commit markers like (#12) or [abc1234]
        result = result.replace(Regex("""\s*\(#\d+\)"""), "")
        result = result.replace(Regex("""\s*\([0-9a-f]{7,40}\)"""), "")
        // Strip markdown bold/code syntax
        result = result.replace("**", "").replace("__", "").replace("`", "")
        return result.trim().trimEnd('.', ',', ';').trim()
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseSemVer(remoteTag)
        val currentParts = parseSemVer(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseSemVer(version: String): List<Int> {
        val clean = version.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        return clean.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    }
}
