package com.qiu.findit.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.UserProfileChangeRequest
import com.qiu.findit.data.Repo
import com.qiu.findit.databinding.ActivityRegisterBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class RegisterActivity : AppCompatActivity() {
    private lateinit var b: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.registerBtn.setOnClickListener { register() }
        b.toLogin.setOnClickListener { finish() }
    }

    private fun register() {
        val name = b.name.text.toString().trim()
        val studentId = b.studentId.text.toString().trim()
        val email = b.email.text.toString().trim()
        val pass = b.password.text.toString()
        if (name.isEmpty()) { b.name.error = "Required"; return }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { b.email.error = "Enter a valid email"; return }
        if (pass.length < 6) { b.password.error = "At least 6 characters"; return }

        b.progress.visibility = View.VISIBLE
        b.registerBtn.isEnabled = false
        lifecycleScope.launch {
            try {
                val user = Repo.auth.createUserWithEmailAndPassword(email, pass).await().user!!
                user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build()).await()
                Repo.saveUser(user.uid, name, email, studentId)
                Toast.makeText(this@RegisterActivity, "Account created", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this@RegisterActivity, MainActivity::class.java))
                finishAffinity()
            } catch (e: Exception) {
                b.progress.visibility = View.GONE
                b.registerBtn.isEnabled = true
                MaterialAlertDialogBuilder(this@RegisterActivity)
                    .setTitle("Sign up failed")
                    .setMessage(e.localizedMessage ?: "Please try again.")
                    .setPositiveButton("OK", null).show()
            }
        }
    }
}
