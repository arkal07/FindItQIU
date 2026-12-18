package com.qiu.findit.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.qiu.findit.databinding.FragmentScanBinding
import com.qiu.findit.util.QrUtil

/** Code scanner feature: scans an item's QR tag and opens that item. */
class ScanFragment : Fragment() {
    private var _b: FragmentScanBinding? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _b = FragmentScanBinding.inflate(inflater, container, false)
        return _b!!.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b!!.scanBtn.setOnClickListener { scan() }
    }

    private fun scan() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(requireContext(), options).startScan()
            .addOnSuccessListener { code ->
                val id = QrUtil.itemIdFrom(code.rawValue)
                if (id != null) {
                    startActivity(Intent(requireContext(), ItemDetailActivity::class.java).putExtra(ItemDetailActivity.EXTRA_ID, id))
                } else {
                    Toast.makeText(requireContext(), "This QR code is not a FindIt tag", Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener { e ->
                context?.let { Toast.makeText(it, "Scanner error: ${e.localizedMessage}", Toast.LENGTH_LONG).show() }
            }
    }

    override fun onDestroyView() { _b = null; super.onDestroyView() }
}
