package com.example.security

import android.content.Context
import java.io.File

/**
 * Automatic cache isolation and cleanup manager for temporary financial PDFs and share cards.
 * Ensures sensitive exported PDF reports never accumulate inside `context.cacheDir`.
 */
object CacheCleanupManager {

    private val REPORT_SUBDIRS = listOf(
        "reports",
        "share_cards",
        "shared_pdfs",
        "shared_cards",
        "shared_images"
    )

    /**
     * Purges all generated PDF reports and share cards inside [Context.getCacheDir].
     * Called on cold app startup (orphan recovery) and app exit ([android.app.Activity.onDestroy] when finishing).
     */
    fun purgeAllCachedReports(context: Context): Int {
        return purgeReportsOlderThan(context = context, maxAgeMs = 0L, nowMs = Long.MAX_VALUE)
    }

    /**
     * Purges generated PDF reports and share card images older than [maxAgeMs].
     * When backgrounding (`ON_STOP`), a short grace period avoids deleting a PDF while
     * the system Sharesheet target app is reading it; passing 0L purges immediately.
     */
    fun purgeReportsOlderThan(
        context: Context,
        maxAgeMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val cacheDir = context.applicationContext.cacheDir ?: return 0
        var deletedCount = 0

        for (dirName in REPORT_SUBDIRS) {
            val dir = File(cacheDir, dirName)
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.forEach { file ->
                    if (shouldDelete(file, maxAgeMs, nowMs)) {
                        if (file.deleteRecursively()) {
                            deletedCount++
                        }
                    }
                }
            }
        }

        cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.endsWith(".pdf", ignoreCase = true) || file.name.endsWith(".png", ignoreCase = true))) {
                if (shouldDelete(file, maxAgeMs, nowMs)) {
                    if (file.delete()) {
                        deletedCount++
                    }
                }
            }
        }

        return deletedCount
    }

    private fun shouldDelete(file: File, maxAgeMs: Long, nowMs: Long): Boolean {
        if (maxAgeMs <= 0L) return true
        val ageMs = nowMs - file.lastModified()
        return ageMs >= maxAgeMs
    }
}
