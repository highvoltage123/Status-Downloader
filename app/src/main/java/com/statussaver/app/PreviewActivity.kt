package com.statussaver.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.MediaController
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import coil.load
import com.statussaver.app.databinding.ActivityPreviewBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PreviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPreviewBinding
    private lateinit var uri: Uri
    private var isVideo = false
    private lateinit var name: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPreviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        uri = requireNotNull(IntentCompat.getParcelableExtra(intent, EXTRA_URI, Uri::class.java))
        isVideo = intent.getBooleanExtra(EXTRA_IS_VIDEO, false)
        name = intent.getStringExtra(EXTRA_NAME) ?: "status"

        if (isVideo) {
            binding.previewImage.visibility = android.view.View.GONE
            binding.previewVideo.visibility = android.view.View.VISIBLE
            val controller = MediaController(this)
            controller.setAnchorView(binding.previewVideo)
            binding.previewVideo.setMediaController(controller)
            binding.previewVideo.setVideoURI(uri)
            binding.previewVideo.setOnPreparedListener { it.isLooping = true }
            binding.previewVideo.setOnErrorListener { _, _, _ -> true }
            binding.previewVideo.start()
        } else {
            binding.previewImage.load(uri, ImageLoaderProvider.get(this))
        }

        binding.saveButton.setOnClickListener { save() }
        binding.shareButton.setOnClickListener { share() }
    }

    override fun onPause() {
        super.onPause()
        if (isVideo) binding.previewVideo.pause()
    }

    override fun onStop() {
        super.onStop()
        if (isVideo) binding.previewVideo.stopPlayback()
    }

    private fun save() {
        lifecycleScope.launch {
            val savedUri = withContext(Dispatchers.IO) {
                SaveUtils.saveStatus(applicationContext, uri, name, isVideo)
            }
            val message = if (savedUri != null) getString(R.string.saved_success) else getString(R.string.saved_failed)
            Toast.makeText(this@PreviewActivity, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun share() {
        val mime = if (isVideo) "video/*" else "image/*"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_via)))
    }

    companion object {
        const val EXTRA_URI = "extra_uri"
        const val EXTRA_IS_VIDEO = "extra_is_video"
        const val EXTRA_NAME = "extra_name"
    }
}
