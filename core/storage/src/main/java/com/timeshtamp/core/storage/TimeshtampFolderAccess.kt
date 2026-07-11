package com.timeshtamp.core.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.timeshtamp.core.storage.prefs.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class TimeshtampFolderAccess @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
) {
    suspend fun listImages(): List<CatalogFileRef> {
        val treeUriString = settingsRepository.folderTreeUri.first() ?: return emptyList()
        val treeUri = Uri.parse(treeUriString)
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
        val results = mutableListOf<CatalogFileRef>()
        collectImages(root, results)
        return results
    }

    suspend fun saveTreeAccess(uri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        settingsRepository.setFolderTreeUri(uri.toString())
    }

    private fun collectImages(dir: DocumentFile, out: MutableList<CatalogFileRef>) {
        for (child in dir.listFiles()) {
            if (child.isDirectory) {
                collectImages(child, out)
            } else if (child.isFile && isImageName(child.name)) {
                val relativePath = documentIdToRelativePath(child.uri) ?: continue
                if (!relativePath.startsWith("${StoragePaths.ROOT}/")) continue
                out += CatalogFileRef(
                    relativePath = relativePath,
                    displayName = child.name ?: continue,
                    contentUri = child.uri.toString(),
                    dateModifiedSec = child.lastModified() / 1000L,
                )
            }
        }
    }

    private fun documentIdToRelativePath(uri: Uri): String? {
        val documentId = DocumentsContract.getDocumentId(uri)
        val colon = documentId.indexOf(':')
        if (colon < 0) return null
        return documentId.substring(colon + 1)
    }

    private fun isImageName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        if (name.equals(StoragePaths.NOMEDIA, ignoreCase = true)) return false
        val lower = name.lowercase()
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")
    }
}
