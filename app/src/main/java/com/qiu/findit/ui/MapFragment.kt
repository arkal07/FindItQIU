package com.qiu.findit.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.annotation.SuppressLint
import android.graphics.Color
import android.location.LocationManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.firestore.ListenerRegistration
import com.qiu.findit.data.Repo
import com.qiu.findit.databinding.FragmentMapBinding
import com.qiu.findit.model.Item
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

/** Map feature (OpenStreetMap, no API key needed): every item with a GPS location is a marker. */
class MapFragment : Fragment() {
    private var _b: FragmentMapBinding? = null
    private val b get() = _b!!
    private var listener: ListenerRegistration? = null
    private var myLocation: MyLocationNewOverlay? = null

    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) enableMyLocation()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        val ctx = requireContext().applicationContext
        Configuration.getInstance().apply {
            userAgentValue = ctx.packageName
            osmdroidBasePath = ctx.filesDir
            osmdroidTileCache = ctx.cacheDir.resolve("osm-tiles")
        }
        _b = FragmentMapBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val map = b.map
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)
        map.zoomController.setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
        // Start the camera over Sulaymaniyah
        map.controller.setZoom(14.0)
        map.controller.setCenter(GeoPoint(35.5613, 45.4373))

        b.btnMyLocation.setOnClickListener { goToMyLocation() }

        enableMyLocation()
        listener = Repo.listenItems(onChange = { showMarkers(it) }, onError = { })
    }

    /** GPS feature: find the phone with the fused provider (GPS + Wi-Fi + mobile network). */
    @SuppressLint("MissingPermission")
    private fun goToMyLocation() {
        val ctx = context ?: return
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            askLocation.launch(Manifest.permission.ACCESS_FINE_LOCATION); return
        }
        val lm = ctx.getSystemService(LocationManager::class.java)
        if (lm != null && !androidx.core.location.LocationManagerCompat.isLocationEnabled(lm)) {
            Toast.makeText(ctx, "Location is off. Turn on Location in your phone's quick settings.", Toast.LENGTH_LONG).show(); return
        }
        Toast.makeText(ctx, "Finding your location...", Toast.LENGTH_SHORT).show()
        val client = LocationServices.getFusedLocationProviderClient(ctx)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) showMe(loc.latitude, loc.longitude)
                else client.lastLocation.addOnSuccessListener { last ->
                    if (last != null) showMe(last.latitude, last.longitude)
                    else context?.let { Toast.makeText(it, "Could not find your location. Try near a window.", Toast.LENGTH_LONG).show() }
                }
            }
            .addOnFailureListener { e -> context?.let { Toast.makeText(it, "Location error: ${e.localizedMessage}", Toast.LENGTH_LONG).show() } }
    }

    private var meMarker: Marker? = null

    private fun showMe(lat: Double, lng: Double) {
        val map = _b?.map ?: return
        val p = GeoPoint(lat, lng)
        meMarker?.let { map.overlays.remove(it) }
        meMarker = Marker(map).apply {
            position = p
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = "You are here"
            ContextCompat.getDrawable(requireContext(), org.osmdroid.library.R.drawable.marker_default)?.mutate()?.let {
                it.setTint(Color.parseColor("#1A73E8")); icon = it
            }
        }
        map.overlays.add(meMarker)
        map.controller.setZoom(17.0)
        map.controller.animateTo(p)
        map.invalidate()
    }

    private fun showMarkers(items: List<Item>) {
        val map = _b?.map ?: return
        map.overlays.removeAll { it is Marker && it !== meMarker }
        items.filter { it.hasLocation && !it.resolved }.forEach { item ->
            val marker = Marker(map)
            marker.position = GeoPoint(item.lat!!, item.lng!!)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            marker.title = item.title
            marker.snippet = "${item.type.lowercase().replaceFirstChar { it.uppercase() }} • tap again for details"
            val color = if (item.type == Item.TYPE_FOUND) Color.parseColor("#2E9E4F") else Color.parseColor("#D93025")
            ContextCompat.getDrawable(requireContext(), org.osmdroid.library.R.drawable.marker_default)?.mutate()?.let {
                it.setTint(color)
                marker.icon = it
            }
            marker.setOnMarkerClickListener { m, _ ->
                if (m.isInfoWindowShown) {
                    startActivity(Intent(requireContext(), ItemDetailActivity::class.java).putExtra(ItemDetailActivity.EXTRA_ID, item.id))
                } else {
                    m.showInfoWindow()
                }
                true
            }
            map.overlays.add(marker)
        }
        map.invalidate()
    }

    private fun enableMyLocation() {
        val ctx = context ?: return
        val map = _b?.map ?: return
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            askLocation.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            return
        }
        if (myLocation == null) {
            val provider = GpsMyLocationProvider(ctx).apply { addLocationSource(LocationManager.NETWORK_PROVIDER) }
            myLocation = MyLocationNewOverlay(provider, map).also {
                it.enableMyLocation()
                map.overlays.add(it)
            }
        } else {
            myLocation?.enableMyLocation()
        }
    }

    override fun onResume() {
        super.onResume()
        _b?.map?.onResume()
        myLocation?.enableMyLocation()
    }

    override fun onPause() {
        myLocation?.disableMyLocation()
        _b?.map?.onPause()
        super.onPause()
    }

    override fun onDestroyView() {
        listener?.remove()
        myLocation = null
        meMarker = null
        _b?.map?.onDetach()
        _b = null
        super.onDestroyView()
    }
}
