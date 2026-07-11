package com.timeshtamp.core.storage

/**
 * Pairs stamped files with originals under DCIM/Timeshtamp (ported from device-rebuild-room.py).
 */
object StampedOriginalMatcher {
    private val sequenceKeyPattern = Regex("""(?:orig_)?(\d+)""")

    fun stampedToOriginalName(stampedName: String): String = "orig_$stampedName"

    fun extractAlbumSlug(stampedRelativePath: String): String {
        val prefix = "${StoragePaths.STAMPED}/"
        if (!stampedRelativePath.startsWith(prefix)) return ""
        val remainder = stampedRelativePath.removePrefix(prefix)
        val slash = remainder.indexOf('/')
        return if (slash < 0) "" else remainder.substring(0, slash)
    }

    fun originalCandidatePaths(stampedRelativePath: String, stampedName: String, albumSlug: String): List<String> {
        val stampedDir = stampedRelativePath.substringBeforeLast('/')
        val originalsBase = if (albumSlug.isBlank()) {
            listOf(StoragePaths.ORIGINALS, StoragePaths.IMPORTED_ORIGINALS)
        } else {
            listOf(StoragePaths.originalsDirForAlbum(albumSlug))
        }
        val originalName = stampedToOriginalName(stampedName)
        return originalsBase.map { "$it/$originalName" }
    }

    fun findOriginal(
        stamped: CatalogFileRef,
        allByRelativePath: Map<String, CatalogFileRef>,
        usedOriginalPaths: Set<String>,
        defaultTimestampSec: Long = 0,
    ): CatalogFileRef? {
        val albumSlug = extractAlbumSlug(stamped.relativePath)
        val candidates = originalCandidatePaths(stamped.relativePath, stamped.displayName, albumSlug)
        for (path in candidates) {
            val match = allByRelativePath[path]
            if (match != null && path !in usedOriginalPaths) return match
        }
        return findOriginalBySequenceKey(stamped, allByRelativePath, usedOriginalPaths, albumSlug, defaultTimestampSec)
    }

    private fun findOriginalBySequenceKey(
        stamped: CatalogFileRef,
        allByRelativePath: Map<String, CatalogFileRef>,
        usedOriginalPaths: Set<String>,
        albumSlug: String,
        defaultTimestampSec: Long,
    ): CatalogFileRef? {
        val stampedSeq = sequenceKey(stamped.displayName) ?: return null
        val stampedTs = stamped.dateModifiedSec.takeIf { it > 0 } ?: defaultTimestampSec
        val originalsPrefix = if (albumSlug.isBlank()) {
            "${StoragePaths.ORIGINALS}/"
        } else {
            "${StoragePaths.originalsDirForAlbum(albumSlug)}/"
        }
        return allByRelativePath.entries
            .asSequence()
            .filter { (path, _) -> path.startsWith(originalsPrefix) && path !in usedOriginalPaths }
            .filter { (_, entry) -> sequenceKey(entry.displayName) == stampedSeq }
            .map { (path, entry) ->
                val delta = kotlin.math.abs(
                    (entry.dateModifiedSec.takeIf { it > 0 } ?: defaultTimestampSec) - stampedTs,
                )
                Triple(delta, path, entry)
            }
            .minByOrNull { it.first }
            ?.third
    }

    fun sequenceKey(filename: String): String? =
        sequenceKeyPattern.find(filename)?.groupValues?.getOrNull(1)
}
