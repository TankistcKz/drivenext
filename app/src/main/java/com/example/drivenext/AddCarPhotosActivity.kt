package com.example.drivenext

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.FileProvider
import coil.load
import com.example.drivenext.data.AppPreferences
import com.example.drivenext.util.getSerializableCompat
import java.io.File

/**
 * Добавление автомобиля — фотографии.
 *
 * Можно добавить до 5 фотографий из галереи или с камеры.
 * После нажатия «Далее» фотографии загружаются в Firebase Storage,
 * а автомобиль — в Firestore.
 */
class AddCarPhotosActivity : AppCompatActivity() {

    private var draft: CarDraft = CarDraft()

    private val photos = mutableListOf<File>()

    private lateinit var slots: List<View>
    private lateinit var images: List<ImageView>
    private lateinit var emptyViews: List<View>
    private lateinit var btnNext: AppCompatButton

    private var cameraUri: Uri? = null
    private var cameraFile: File? = null

    private val pickPhotos = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS)
    ) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult
        val remaining = MAX_PHOTOS - photos.size
        if (remaining <= 0) return@registerForActivityResult
        for (uri in uris.take(remaining)) {
            val file = copyToCache(uri)
            if (file != null) photos.add(file)
        }
        renderPhotos()
    }

    private val takePicture = registerForActivityResult(
        object : ActivityResultContracts.TakePicture() {
            override fun createIntent(context: Context, input: Uri): Intent {
                return super.createIntent(context, input).apply {
                    addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
            }
        }
    ) { success ->
        val uri = cameraUri
        val file = cameraFile
        if (success && uri != null && (file?.length() ?: 0L) > 0L) {
            file?.let { photos.add(it) }
            renderPhotos()
        } else {
            file?.delete()
        }
        cameraUri = null
        cameraFile = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_car_photos)

        draft = intent.getSerializableCompat<CarDraft>(AddCarStep2Activity.EXTRA_DRAFT)
            ?: CarDraft()

        restoreState(savedInstanceState)
        bindViews()
        setupSlots()
        renderPhotos()

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnClose).setOnClickListener { closeFlow() }

        btnNext.setOnClickListener {
            uploadCar()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(
            KEY_PHOTOS,
            ArrayList(photos.map { it.absolutePath })
        )
        outState.putString(KEY_CAMERA_URI, cameraUri?.toString())
        outState.putString(KEY_CAMERA_FILE, cameraFile?.absolutePath)
    }

    private fun restoreState(state: Bundle?) {
        state?.getStringArrayList(KEY_PHOTOS)?.forEach { photos.add(File(it)) }
        cameraUri = state?.getString(KEY_CAMERA_URI)?.let(Uri::parse)
        cameraFile = state?.getString(KEY_CAMERA_FILE)?.let(::File)
    }

    private fun bindViews() {
        slots = listOf(
            findViewById(R.id.slotPhoto0),
            findViewById(R.id.slotPhoto1),
            findViewById(R.id.slotPhoto2),
            findViewById(R.id.slotPhoto3),
            findViewById(R.id.slotPhoto4)
        )
        images = listOf(
            findViewById(R.id.imgPhoto0),
            findViewById(R.id.imgPhoto1),
            findViewById(R.id.imgPhoto2),
            findViewById(R.id.imgPhoto3),
            findViewById(R.id.imgPhoto4)
        )
        emptyViews = listOf(
            findViewById(R.id.emptyPhoto0),
            findViewById(R.id.emptyPhoto1),
            findViewById(R.id.emptyPhoto2),
            findViewById(R.id.emptyPhoto3),
            findViewById(R.id.emptyPhoto4)
        )
        btnNext = findViewById(R.id.btnNext)
    }

    private fun setupSlots() {
        slots.forEachIndexed { index, slot ->
            slot.setOnClickListener {
                if (index >= photos.size && photos.size < MAX_PHOTOS) {
                    showPhotoSourceDialog()
                }
            }
        }
    }

    private fun renderPhotos() {
        slots.indices.forEach { index ->
            val file = photos.getOrNull(index)
            val image = images[index]
            val empty = emptyViews[index]
            val slot = slots[index]

            if (file != null) {
                image.visibility = View.VISIBLE
                image.load(file) { crossfade(true) }
                empty.visibility = View.GONE
                slot.setBackgroundResource(R.drawable.bg_photo_slot_filled)
            } else {
                image.setImageDrawable(null)
                image.visibility = View.GONE
                empty.visibility = View.VISIBLE
                slot.setBackgroundResource(R.drawable.bg_photo_slot)
            }
        }

        btnNext.isEnabled = photos.isNotEmpty()
    }

    private fun showPhotoSourceDialog() {
        if (photos.size >= MAX_PHOTOS) return

        val options = arrayOf(
            getString(R.string.add_car_photos_gallery),
            getString(R.string.add_car_photos_camera)
        )

        AlertDialog.Builder(this)
            .setTitle(R.string.add_car_photos_source_title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openGallery()
                    1 -> openCamera()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun openGallery() {
        pickPhotos.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    private fun openCamera() {
        if (photos.size >= MAX_PHOTOS) return

        val dir = File(cacheDir, "car_photos").apply { mkdirs() }
        val file = File.createTempFile("car_", ".jpg", dir)
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)

        cameraFile = file
        cameraUri = uri
        takePicture.launch(uri)
    }

    /** Копирует изображение из URI в локальный файл кэша для загрузки. */
    private fun copyToCache(uri: Uri): File? {
        return try {
            val dir = File(cacheDir, "car_photos").apply { mkdirs() }
            val file = File.createTempFile("car_", ".jpg", dir)
            contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy photo to cache", e)
            null
        }
    }

    /** Загружает автомобиль в Firebase Storage и Firestore. */
    private fun uploadCar() {
        val imagePaths = photos.map { it.absolutePath }
        val uploadDraft = draft.copy(imageUrls = imagePaths)
        val userId = AppPreferences(this).currentUserId ?: UserProfileRepository.FALLBACK_USER_ID

        CarUploadRepository.upload(
            draft = uploadDraft,
            userId = userId,
            onSuccess = { carId ->
                openSuccess()
            },
            onError = { error ->
                Log.e(TAG, "Car upload failed", error)
                showError(error)
            }
        )
    }

    private fun showError(error: Exception) {
        AlertDialog.Builder(this)
            .setTitle(R.string.add_car_photos_upload_error)
            .setMessage(error.message ?: getString(R.string.add_car_photos_upload_error))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun openSuccess() {
        val intent = CarAddedSuccessActivity.createIntent(this).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    /** Закрывает процесс добавления автомобиля и возвращает на экран арендодателя. */
    private fun closeFlow() {
        val intent = Intent(this, BecomeHostActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

    companion object {
        private const val MAX_PHOTOS = 5
        private const val TAG = "AddCarPhotosActivity"
        private const val KEY_PHOTOS = "key_photos"
        private const val KEY_CAMERA_URI = "key_camera_uri"
        private const val KEY_CAMERA_FILE = "key_camera_file"

        fun createIntent(context: Context, draft: CarDraft): Intent =
            Intent(context, AddCarPhotosActivity::class.java).apply {
                putExtra(AddCarStep2Activity.EXTRA_DRAFT, draft)
            }
    }
}
