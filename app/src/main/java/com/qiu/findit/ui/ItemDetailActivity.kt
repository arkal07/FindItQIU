package com.qiu.findit.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.qiu.findit.data.Repo
import com.qiu.findit.databinding.ActivityDetailBinding
import com.qiu.findit.model.Item
import com.qiu.findit.util.ImageUtil
import com.qiu.findit.util.QrUtil
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Shows one item. Owner can edit, delete or mark it returned. Anyone can navigate there or contact the reporter. */
class ItemDetailActivity : AppCompatActivity() {
    private lateinit var b: ActivityDetailBinding
    private lateinit var id: String
    private var item: Item? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.toolbar.setNavigationOnClickListener { finish() }
        id = intent.getStringExtra(EXTRA_ID) ?: run { finish(); return }

        b.navigateBtn.setOnClickListener { navigate() }
        b.contactBtn.setOnClickListener { contact() }
        b.editBtn.setOnClickListener {
            startActivity(Intent(this, AddEditItemActivity::class.java).putExtra(AddEditItemActivity.EXTRA_ID, id))
        }
        b.deleteBtn.setOnClickListener { confirmDelete() }
        b.resolveBtn.setOnClickListener { toggleResolved() }
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        lifecycleScope.launch {
            val it = try { Repo.getItem(id) } catch (e: Exception) { null }
            if (it == null) {
                Toast.makeText(this@ItemDetailActivity, "Item not found", Toast.LENGTH_LONG).show()
                finish(); return@launch
            }
            item = it
            bind(it)
        }
    }

    private fun bind(it: Item) {
        b.progress.visibility = View.GONE
        b.content.visibility = View.VISIBLE
        b.title.text = it.title
        b.type.text = if (it.type == Item.TYPE_FOUND) "FOUND" else "LOST"
        b.type.setBackgroundResource(MainActivity.typeColor(it))
        val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it.createdAt))
        b.meta.text = listOf(it.category, it.place, "by ${it.ownerName}", date)
            .filter { s -> s.isNotBlank() }.joinToString("  •  ") + if (it.resolved) "\nThis item has been returned." else ""
        b.description.text = it.description.ifBlank { "No description." }
        ImageUtil.fromBase64(it.photo)?.let { bmp -> b.photo.setImageBitmap(bmp) }
        b.qr.setImageBitmap(QrUtil.make(QrUtil.contentFor(it.id)))
        b.navigateBtn.visibility = if (it.hasLocation) View.VISIBLE else View.GONE
        val mine = it.ownerId == Repo.auth.currentUser?.uid
        b.ownerActions.visibility = if (mine) View.VISIBLE else View.GONE
        b.contactBtn.visibility = if (mine) View.GONE else View.VISIBLE
        b.resolveBtn.text = if (it.resolved) "Mark as not returned" else "Mark as returned"
    }

    /** Map / navigation feature: open turn-by-turn directions in Google Maps. */
    private fun navigate() {
        val it = item ?: return
        val uri = Uri.parse("google.navigation:q=${it.lat},${it.lng}&mode=w")
        val nav = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps")
        try {
            startActivity(nav)
        } catch (e: Exception) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${it.lat},${it.lng}?q=${it.lat},${it.lng}(${Uri.encode(it.title)})")))
        }
    }

    private fun contact() {
        val it = item ?: return
        val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${it.ownerEmail}"))
            .putExtra(Intent.EXTRA_SUBJECT, "FindIt QIU: ${it.title}")
            .putExtra(Intent.EXTRA_TEXT, "Hi ${it.ownerName},\n\nI saw your post about \"${it.title}\" on FindIt QIU.\n")
        try { startActivity(mail) } catch (e: Exception) {
            Toast.makeText(this, "No email app found. Email: ${it.ownerEmail}", Toast.LENGTH_LONG).show()
        }
    }

    private fun toggleResolved() {
        val it = item ?: return
        lifecycleScope.launch {
            try {
                Repo.setResolved(it.id, !it.resolved)
                Toast.makeText(this@ItemDetailActivity, if (!it.resolved) "Marked as returned" else "Marked as not returned", Toast.LENGTH_SHORT).show()
                load()
            } catch (e: Exception) {
                Toast.makeText(this@ItemDetailActivity, e.localizedMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete this item?")
            .setMessage("This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        Repo.deleteItem(id)
                        Toast.makeText(this@ItemDetailActivity, "Item deleted", Toast.LENGTH_SHORT).show()
                        finish()
                    } catch (e: Exception) {
                        Toast.makeText(this@ItemDetailActivity, e.localizedMessage, Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null).show()
    }

    companion object { const val EXTRA_ID = "item_id" }
}
