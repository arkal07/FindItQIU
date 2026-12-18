package com.qiu.findit.ui

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.ListenerRegistration
import com.qiu.findit.R
import com.qiu.findit.data.Repo
import com.qiu.findit.databinding.FragmentHomeBinding
import com.qiu.findit.model.Item
import com.qiu.findit.util.ShakeDetector

/** Home: live list of items with search, filter chips and shake-to-refresh (accelerometer). */
class HomeFragment : Fragment() {
    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!
    private val adapter = ItemAdapter { openDetail(it) }
    private var all: List<Item> = emptyList()
    private var listener: ListenerRegistration? = null

    private var sensorManager: SensorManager? = null
    private val shake = ShakeDetector {
        Toast.makeText(requireContext(), "Refreshing…", Toast.LENGTH_SHORT).show()
        startListening()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _b = FragmentHomeBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.list.layoutManager = LinearLayoutManager(requireContext())
        b.list.adapter = adapter
        b.search.doAfterTextChanged { applyFilter() }
        b.filter.setOnCheckedStateChangeListener { _, _ -> applyFilter() }
        b.addBtn.setOnClickListener { startActivity(Intent(requireContext(), AddEditItemActivity::class.java)) }
        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        startListening()
    }

    private fun startListening() {
        listener?.remove()
        listener = Repo.listenItems(
            onChange = { all = it; applyFilter() },
            onError = { e -> context?.let { Toast.makeText(it, "Could not load: ${e.localizedMessage}", Toast.LENGTH_LONG).show() } }
        )
    }

    /** Search (title, description, place, category) + filter by Lost / Found / My posts. */
    private fun applyFilter() {
        if (_b == null) return
        val q = b.search.text.toString().trim().lowercase()
        val me = Repo.auth.currentUser?.uid
        val chip = b.filter.checkedChipId
        val shown = all.filter { item ->
            val typeOk = when (chip) {
                R.id.chipLost -> item.type == Item.TYPE_LOST
                R.id.chipFound -> item.type == Item.TYPE_FOUND
                R.id.chipMine -> item.ownerId == me
                else -> true
            }
            val textOk = q.isEmpty() || listOf(item.title, item.description, item.place, item.category)
                .any { it.lowercase().contains(q) }
            typeOk && textOk
        }
        adapter.submitList(shown)
        b.empty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openDetail(item: Item) {
        startActivity(Intent(requireContext(), ItemDetailActivity::class.java).putExtra(ItemDetailActivity.EXTRA_ID, item.id))
    }

    override fun onResume() {
        super.onResume()
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensorManager?.registerListener(shake, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        sensorManager?.unregisterListener(shake)
        super.onPause()
    }

    override fun onDestroyView() {
        listener?.remove()
        _b = null
        super.onDestroyView()
    }
}
