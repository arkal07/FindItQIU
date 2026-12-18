package com.qiu.findit.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.qiu.findit.data.Repo
import com.qiu.findit.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.loginBtn.setOnClickListener { login() }
        b.toRegister.setOnClickListener { startActivity(Intent(this, RegisterActivity::class.java)) }
        b.forgot.setOnClickListener { askResetEmail() }
    }

    private fun login() {
        val email = b.email.text.toString().trim()
        val pass = b.password.text.toString()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { b.email.error = "Enter a valid email"; return }
        if (pass.length < 6) { b.password.error = "At least 6 characters"; return }

        setLoading(true)
        lifecycleScope.launch {
            try {
                Repo.auth.signInWithEmailAndPassword(email, pass).await()
                Toast.makeText(this@LoginActivity, "Welcome back!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                finishAffinity()
            } catch (e: Exception) {
                setLoading(false)
                MaterialAlertDialogBuilder(this@LoginActivity)
                    .setTitle("Login failed")
                    .setMessage(e.localizedMessage ?: "Please check your email and password.")
                    .setPositiveButton("OK", null).show()
            }
        }
    }

    private fun askResetEmail() {
        val input = TextInputEditText(this).apply {
            hint = "Your email"
            setText(b.email.text)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Reset password")
            .setMessage("We will email you a link to set a new password.")
            .setView(input)
            .setPositiveButton("Send") { _, _ ->
                val email = input.text.toString().trim()
                if (email.isEmpty()) return@setPositiveButton
                lifecycleScope.launch {
                    try {
                        Repo.auth.sendPasswordResetEmail(email).await()
                        Toast.makeText(this@LoginActivity, "Reset email sent", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(this@LoginActivity, e.localizedMessage, Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null).show()
    }

    private fun setLoading(on: Boolean) {
        b.progress.visibility = if (on) View.VISIBLE else View.GONE
        b.loginBtn.isEnabled = !on
    }
}
