package com.timeshtamp.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.timeshtamp.core.domain.PhotoSource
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

        lifecycleScope.launch {
            try {
                photoProcessingService.processSingle(
                    StampRequest(
                        sourceUri = uri,
                        dateTime = LocalDateTime.now(),
                        source = PhotoSource.SHARE,
                        displayName = "share_${System.currentTimeMillis()}.jpg",
                    ),
                )
                Toast.makeText(this@ShareReceiveActivity, "Фото проштамповано", Toast.LENGTH_LONG).show()
                startActivity(Intent(this@ShareReceiveActivity, MainActivity::class.java))
            } catch (ex: Exception) {
                Toast.makeText(this@ShareReceiveActivity, ex.message ?: "Ошибка", Toast.LENGTH_LONG).show()
            } finally {
                finish()
            }
        }
    }
}
