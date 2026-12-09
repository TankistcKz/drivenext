package com.example.drivenext

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.example.drivenext.data.AppPreferences

class SettingsActivity : AppCompatActivity() {

    private val preferences by lazy { AppPreferences(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        findViewById<View>(R.id.rowProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        findViewById<View>(R.id.rowBookings).setOnClickListener {
            startActivity(Intent(this, BookingsActivity::class.java))
        }

        setupRow(R.id.rowTheme, R.drawable.ic_menu_theme, R.string.settings_theme)
        setupRow(R.id.rowNotifications, R.drawable.ic_menu_notifications, R.string.settings_notifications)
        setupRow(R.id.rowConnectCar, R.drawable.ic_menu_connect_car, R.string.settings_connect_car)
        findViewById<View>(R.id.rowConnectCar).setOnClickListener {
            startActivity(BecomeHostActivity.createIntent(this))
        }
        setupRow(R.id.rowHelp, R.drawable.ic_menu_help, R.string.settings_help)
        setupRow(R.id.rowInvite, R.drawable.ic_menu_invite, R.string.settings_invite_friend)

        findViewById<View>(R.id.tabHome).setOnClickListener {
            startActivity(Intent(this, HomepageActivity::class.java))
            finish()
        }
        findViewById<View>(R.id.tabBookmark).setOnClickListener {
            startActivity(Intent(this, FavouritesActivity::class.java))
        }
        // tabSettings is current screen
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    private fun loadProfile() {
        val userId = preferences.currentUserId.orEmpty()
        setText(R.id.tvSettingsEmail, userId)

        val localAvatar = preferences.avatarUri
        if (localAvatar != null) {
            showLocalAvatar(Uri.parse(localAvatar))
        } else {
            showDefaultAvatar()
        }

        UserProfileRepository.loadProfile(
            userId = userId,
            onSuccess = { profile ->
                setText(R.id.tvSettingsName, profile.fullName)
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

    private fun setupRow(rowId: Int, iconRes: Int, textRes: Int) {
        val row = findViewById<View>(rowId)
        row.findViewById<ImageView>(R.id.rowIcon).setImageResource(iconRes)
        row.findViewById<TextView>(R.id.rowText).setText(textRes)
        row.setOnClickListener { showStub(getString(textRes)) }
    }

    private fun showDefaultAvatar() {
        findViewById<ImageView>(R.id.imgSettingsAvatar).setImageDrawable(null)
        findViewById<View>(R.id.imgSettingsAvatarPlaceholder).visibility = View.VISIBLE
    }

    private fun showRemoteAvatar(url: String) {
        val default = R.drawable.ic_avatar_default
        findViewById<ImageView>(R.id.imgSettingsAvatar).load(url) {
            placeholder(default)
            error(default)
            fallback(default)
            crossfade(true)
        }
        findViewById<View>(R.id.imgSettingsAvatarPlaceholder).visibility = View.GONE
    }

    private fun showLocalAvatar(uri: Uri) {
        val image = findViewById<ImageView>(R.id.imgSettingsAvatar)
        image.setImageURI(uri)
        findViewById<View>(R.id.imgSettingsAvatarPlaceholder).visibility =
            if (image.drawable != null) View.GONE else View.VISIBLE
    }

    private fun showStub(name: String) {
        Toast.makeText(this, name, Toast.LENGTH_SHORT).show()
    }
}
