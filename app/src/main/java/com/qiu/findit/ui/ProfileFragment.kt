package com.qiu.findit.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.ListenerRegistration
import com.qiu.findit.data.Repo
import com.qiu.findit.databinding.FragmentProfileBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProfileFragment : Fragment() {
    private var _b: FragmentProfileBinding? = null
    private val b get() = _b!!
    private var listener: ListenerRegistration? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _b = FragmentProfileBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val user = Repo.auth.currentUser ?: return
        b.name.text = user.displayName ?: "Student"
        b.email.text = user.email
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val data = Repo.getUser(user.uid)
                _b?.studentId?.text = "Student ID: ${data?.get("studentId") ?: "-"}"
            } catch (_: Exception) { }
        }
        listener = Repo.listenItems(onChange = { list ->
            val mine = list.filter { it.ownerId == user.uid }
            _b?.stats?.text = "${mine.size} posts  •  ${mine.count { it.resolved }} returned"
        }, onError = { })

        b.resetBtn.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    Repo.auth.sendPasswordResetEmail(user.email!!).await()
                    Toast.makeText(requireContext(), "Reset email sent to ${user.email}", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), e.localizedMessage, Toast.LENGTH_LONG).show()
                }
            }
        }
        b.logoutBtn.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log out?")
                .setPositiveButton("Log out") { _, _ ->
                    Repo.auth.signOut()
                    startActivity(Intent(requireContext(), LoginActivity::class.java))
                    requireActivity().finishAffinity()
                }
                .setNegativeButton("Cancel", null).show()
        }
    }

    override fun onDestroyView() { listener?.remove(); _b = null; super.onDestroyView() }
}
