package com.qiu.findit.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.qiu.findit.data.Repo
import com.qiu.findit.databinding.ActivitySplashBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Splash screen: shows the logo, then opens Home (if logged in) or Login. */
@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val b = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.logo.alpha = 0f
        b.logo.animate().alpha(1f).scaleX(1.1f).scaleY(1.1f).setDuration(900).start()

        lifecycleScope.launch {
            delay(1600)
            val next = if (Repo.auth.currentUser != null) MainActivity::class.java else LoginActivity::class.java
            startActivity(Intent(this@SplashActivity, next))
            finish()
        }
    }
}
