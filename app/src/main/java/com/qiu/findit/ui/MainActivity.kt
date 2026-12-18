package com.qiu.findit.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.firebase.firestore.ListenerRegistration
import com.qiu.findit.R
import com.qiu.findit.data.Repo
import com.qiu.findit.databinding.ActivityMainBinding
import com.qiu.findit.model.Item
import com.qiu.findit.util.Notifier

/** Hosts the 4 tabs (bottom navigation) and watches the database for new items to notify about. */
class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding
    private var watcher: ListenerRegistration? = null
    private val startedAt = System.currentTimeMillis()
    private val seen = HashSet<String>()

    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Repo.auth.currentUser == null) { finish(); return }
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.bottomNav.setOnItemSelectedListener { menu ->
            val (frag, title) = when (menu.itemId) {
                R.id.nav_map -> MapFragment() to "Map"
                R.id.nav_scan -> ScanFragment() to "Scan QR tag"
                R.id.nav_profile -> ProfileFragment() to "My profile"
                else -> HomeFragment() to getString(R.string.app_name)
            }
            show(frag); b.toolbar.title = title
            true
        }
        if (savedInstanceState == null) show(HomeFragment())

        if (Build.VERSION.SDK_INT >= 33) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        watchNewItems()
    }

    private fun show(f: Fragment) {
        supportFragmentManager.beginTransaction().replace(R.id.container, f).commit()
    }

    /** Notification feature: alert the user when someone else posts a new item. */
    private fun watchNewItems() {
        val myId = Repo.auth.currentUser?.uid
        watcher = Repo.listenItems(onChange = { list ->
            list.forEach { item ->
                if (seen.add(item.id) && item.createdAt > startedAt && item.ownerId != myId) {
                    Notifier.newItem(this, item)
                }
            }
        }, onError = { })
    }

    override fun onDestroy() {
        watcher?.remove()
        super.onDestroy()
    }

    fun openTab(id: Int) { b.bottomNav.selectedItemId = id }

    companion object {
        fun typeColor(item: Item) = if (item.type == Item.TYPE_FOUND) R.drawable.bg_chip_found else R.drawable.bg_chip_lost
    }
}
