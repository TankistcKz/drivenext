package com.example.drivenext

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.example.drivenext.data.AppPreferences

class ProfileActivity : AppCompatActivity() {

    private val preferences by lazy { AppPreferences(this) }

    private lateinit var imgAvatar: ImageView
    private lateinit var avatarPlaceholder: View

    private val pickAvatar = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            preferences.avatarUri = uri.toString()
            applyAvatar(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        imgAvatar = findViewById(R.id.imgAvatar)
        avatarPlaceholder = findViewById(R.id.imgAvatarPlaceholder)

        val openPicker = View.OnClickListener {
            pickAvatar.launch(arrayOf("image/*"))
        }
        findViewById<View>(R.id.btnAvatar).setOnClickListener(openPicker)
        findViewById<View>(R.id.btnAvatarAdd).setOnClickListener(openPicker)

        findViewById<View>(R.id.rowChangePassword).setOnClickListener {
            Toast.makeText(this, getString(R.string.profile_password_value), Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.rowLogout).setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }

        findViewById<View>(R.id.tabHome).setOnClickListener {
            startActivity(Intent(this, HomepageActivity::class.java))
            finish()
        }
        findViewById<View>(R.id.tabBookmark).setOnClickListener {
            startActivity(Intent(this, FavouritesActivity::class.java))
        }
        findViewById<View>(R.id.tabSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    /** Локально выбранное фото имеет приоритет над аватаркой из Users. */
    private fun loadProfile() {
        val userId = preferences.currentUserId.orEmpty()
        setText(R.id.tvProfileEmail, userId)

        val localAvatar = preferences.avatarUri
        if (localAvatar != null) applyAvatar(Uri.parse(localAvatar)) else showDefaultAvatar()

        UserProfileRepository.loadProfile(
            userId = userId,
            onSuccess = { profile ->
                setText(R.id.tvProfileName, profile.fullName)
                setText(R.id.tvProfileGender, profile.gender)
                if (localAvatar == null) {
                    val url = profile.avatarUrl
                    if (url.isNullOrBlank()) showDefaultAvatar() else showRemoteAvatar(url)
                }
            },
            onError = {
                if (localAvatar == null) showDefaultAvatar()
            }
        )
    }

    private fun setText(id: Int, value: String?) {
        findViewById<TextView>(id).text =
            value?.takeIf { it.isNotBlank() } ?: getString(R.string.common_empty)
    }

    private fun showDefaultAvatar() {
        imgAvatar.setImageDrawable(null)
        avatarPlaceholder.visibility = View.VISIBLE
    }

    private fun showRemoteAvatar(url: String) {
        val default = R.drawable.ic_avatar_default
        imgAvatar.load(url) {
            placeholder(default)
            error(default)
            fallback(default)
            crossfade(true)
        }
        avatarPlaceholder.visibility = View.GONE
    }

    private fun applyAvatar(uri: Uri) {
        imgAvatar.setImageURI(uri)
        if (imgAvatar.drawable != null) {
            avatarPlaceholder.visibility = View.GONE
        }
    }
}
