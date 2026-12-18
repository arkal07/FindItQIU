package com.qiu.findit.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.qiu.findit.R
import com.qiu.findit.data.Repo
import com.qiu.findit.databinding.ActivityAddEditBinding
import com.qiu.findit.model.Item
import com.qiu.findit.util.ImageUtil
import kotlinx.coroutines.launch
import java.util.Locale

/** Create a new item or edit an existing one. Uses the camera and GPS. */
class AddEditItemActivity : AppCompatActivity() {
    private lateinit var b: ActivityAddEditBinding
    private var editId: String? = null
    private var original: Item? = null
    private var photoBase64 = ""
    private var lat: Double? = null
    private var lng: Double? = null

    // Camera feature: take a picture and get it back as a Bitmap
    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) {
            b.photo.setImageBitmap(bmp)
            b.photo.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            photoBase64 = ImageUtil.toBase64(bmp)
        }
    }
    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) getLocation() else Toast.makeText(this, "Location permission denied", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityAddEditBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.toolbar.setNavigationOnClickListener { finish() }

        b.category.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, Item.CATEGORIES))
        b.photoBtn.setOnClickListener { openCamera() }
        b.locationBtn.setOnClickListener { getLocation() }
        b.saveBtn.setOnClickListener { save() }

        editId = intent.getStringExtra(EXTRA_ID)
        b.toolbar.title = if (editId == null) "Report an item" else "Edit item"
        editId?.let { loadForEdit(it) }
    }

    private fun loadForEdit(id: String) {
        lifecycleScope.launch {
            val item = try { Repo.getItem(id) } catch (e: Exception) { null } ?: return@launch
            original = item
            b.title.setText(item.title)
            b.description.setText(item.description)
            b.place.setText(item.place)
            b.category.setText(item.category, false)
            b.typeGroup.check(if (item.type == Item.TYPE_FOUND) R.id.btnFound else R.id.btnLost)
            photoBase64 = item.photo
            ImageUtil.fromBase64(item.photo)?.let {
                b.photo.setImageBitmap(it); b.photo.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            }
            lat = item.lat; lng = item.lng
            showLocation()
        }
    }

    /** Camera feature: opens the phone's camera app (no extra permission needed for this intent). */
    private fun openCamera() {
        try {
            takePhoto.launch(null)
        } catch (e: Exception) {
            Toast.makeText(this, "No camera app found on this phone", Toast.LENGTH_LONG).show()
        }
    }

    /** GPS feature: read the phone's current location. */
    @SuppressLint("MissingPermission")
    private fun getLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            askLocation.launch(Manifest.permission.ACCESS_FINE_LOCATION); return
        }
        b.locationText.text = "Getting location…"
        LocationServices.getFusedLocationProviderClient(this)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) { lat = loc.latitude; lng = loc.longitude; showLocation() }
                else LocationServices.getFusedLocationProviderClient(this).lastLocation.addOnSuccessListener { last ->
                    if (last != null) { lat = last.latitude; lng = last.longitude; showLocation() }
                    else b.locationText.text = "Could not get location. Turn on Location and try again."
                }
            }
            .addOnFailureListener { b.locationText.text = "Location error: ${it.localizedMessage}" }
    }

    private fun showLocation() {
        b.locationText.text = if (lat != null && lng != null)
            String.format(Locale.US, "Location saved: %.5f, %.5f", lat, lng) else "No location yet"
    }

    private fun save() {
        val title = b.title.text.toString().trim()
        val category = b.category.text.toString().trim()
        if (title.isEmpty()) { b.title.error = "Please add a title"; return }
        if (category.isEmpty()) { Toast.makeText(this, "Please choose a category", Toast.LENGTH_SHORT).show(); return }
        val user = Repo.auth.currentUser ?: return

        val item = Item(
            title = title,
            description = b.description.text.toString().trim(),
            category = category,
            type = if (b.typeGroup.checkedButtonId == R.id.btnFound) Item.TYPE_FOUND else Item.TYPE_LOST,
            photo = photoBase64,
            lat = lat, lng = lng,
            place = b.place.text.toString().trim(),
            ownerId = original?.ownerId ?: user.uid,
            ownerName = original?.ownerName ?: (user.displayName ?: ""),
            ownerEmail = original?.ownerEmail ?: (user.email ?: ""),
            resolved = original?.resolved ?: false,
            createdAt = original?.createdAt ?: System.currentTimeMillis()
        )
        b.saveBtn.isEnabled = false
        b.saveBtn.text = "Saving…"
        lifecycleScope.launch {
            try {
                val id = editId
                if (id == null) Repo.addItem(item) else Repo.updateItem(id, item)
                Toast.makeText(this@AddEditItemActivity, if (id == null) "Item posted" else "Item updated", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                b.saveBtn.isEnabled = true
                b.saveBtn.text = "Save"
                Toast.makeText(this@AddEditItemActivity, "Save failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object { const val EXTRA_ID = "item_id" }
}
