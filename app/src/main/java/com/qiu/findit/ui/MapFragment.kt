package com.qiu.findit.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.firestore.ListenerRegistration
import com.qiu.findit.R
import com.qiu.findit.data.Repo
import com.qiu.findit.databinding.FragmentMapBinding
import com.qiu.findit.model.Item

/** Google Maps feature: every item with a GPS location is a marker. */
class MapFragment : Fragment() {
    private var _b: FragmentMapBinding? = null
    private var map: GoogleMap? = null
    private var listener: ListenerRegistration? = null

    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) enableMyLocation()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _b = FragmentMapBinding.inflate(inflater, container, false)
        return _b!!.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val mapFragment = childFragmentManager.findFragmentById(R.id.mapHolder) as SupportMapFragment
        mapFragment.getMapAsync { gm ->
            map = gm
            gm.uiSettings.isZoomControlsEnabled = true
            // Start the camera over Sulaymaniyah
            gm.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(35.5613, 45.4373), 13f))
            gm.setOnInfoWindowClickListener { marker ->
                (marker.tag as? String)?.let { id ->
                    startActivity(Intent(requireContext(), ItemDetailActivity::class.java).putExtra(ItemDetailActivity.EXTRA_ID, id))
                }
            }
            enableMyLocation()
            listener = Repo.listenItems(onChange = { showMarkers(it) }, onError = { })
        }
    }

    private fun showMarkers(items: List<Item>) {
        val gm = map ?: return
        gm.clear()
        items.filter { it.hasLocation && !it.resolved }.forEach { item ->
            val hue = if (item.type == Item.TYPE_FOUND) BitmapDescriptorFactory.HUE_GREEN else BitmapDescriptorFactory.HUE_RED
            gm.addMarker(
                MarkerOptions()
                    .position(LatLng(item.lat!!, item.lng!!))
                    .title(item.title)
                    .snippet("${item.type.lowercase().replaceFirstChar { it.uppercase() }} • tap for details")
                    .icon(BitmapDescriptorFactory.defaultMarker(hue))
            )?.tag = item.id
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableMyLocation() {
        val ctx = context ?: return
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            map?.isMyLocationEnabled = true
        } else {
            askLocation.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    override fun onDestroyView() {
        listener?.remove()
        map = null
        _b = null
        super.onDestroyView()
    }
}
