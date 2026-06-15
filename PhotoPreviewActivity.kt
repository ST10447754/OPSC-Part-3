package com.example.budgetapp

import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.budgetapp.databinding.ActivityPhotoPreviewBinding

class PhotoPreviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPhotoPreviewBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPhotoPreviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvPhotoTitle.text = intent.getStringExtra(EXTRA_TITLE) ?: "Expense photo"
        intent.getStringExtra(EXTRA_PHOTO_URI)?.let { uri ->
            binding.ivPhoto.setImageURI(Uri.parse(uri))
        }
        binding.btnClosePhoto.setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_PHOTO_URI = "extra_photo_uri"
        const val EXTRA_TITLE = "extra_title"
    }
}
