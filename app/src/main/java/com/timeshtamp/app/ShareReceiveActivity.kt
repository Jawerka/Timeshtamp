package com.timeshtamp.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.timeshtamp.core.domain.PhotoSource
import com.timeshtamp.core.domain.toProcessingError
import com.timeshtamp.core.domain.userMessage
import com.timeshtamp.core.storage.PhotoProcessingService
import com.timeshtamp.core.storage.StampRequest
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ShareReceiveActivity : ComponentActivity() {
    @Inject lateinit var photoProcessingService: PhotoProcessingService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = ShareIntentParser.extractImageUri(intent)
        if (uri == null) {
            Toast.makeText(this, "Нет изображения", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        takePersistablePermissionIfPossible(uri)

        lifecycleScope.launch {
            try {
                val outcome = photoProcessingService.processSingle(
                    StampRequest(
                        sourceUri = uri,
                        dateTime = LocalDateTime.now(),
                        source = PhotoSource.SHARE,
                        displayName = "share_${System.currentTimeMillis()}.jpg",
                    ),
                )
                outcome.fold(
                    onSuccess = {
                        Toast.makeText(this@ShareReceiveActivity, "Фото проштамповано", Toast.LENGTH_LONG).show()
                        startActivity(Intent(this@ShareReceiveActivity, MainActivity::class.java))
                    },
                    onFailure = { ex ->
                        Toast.makeText(
                            this@ShareReceiveActivity,
                            ex.toProcessingError().userMessage(),
                            Toast.LENGTH_LONG,
                        ).show()
                    },
                )
            } catch (ex: Exception) {
                Toast.makeText(
                    this@ShareReceiveActivity,
                    ex.message ?: "Ошибка обработки",
                    Toast.LENGTH_LONG,
                ).show()
            } finally {
                finish()
            }
        }
    }

    private fun takePersistablePermissionIfPossible(uri: Uri) {
        if (intent?.flags?.and(Intent.FLAG_GRANT_READ_URI_PERMISSION) == 0) return
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }
}
