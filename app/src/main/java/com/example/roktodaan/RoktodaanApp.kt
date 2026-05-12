package com.example.roktodaan

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.roktodaan.activities.LoginActivity
import com.google.firebase.auth.FirebaseAuth

class RoktodaanApp : Application() {

    override fun onCreate() {
        super.onCreate()
        
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                // App came to foreground
                checkSessionTimeout()
            }

            override fun onStop(owner: LifecycleOwner) {
                // App went to background
                saveBackgroundTimestamp()
            }
        })
    }

    private fun saveBackgroundTimestamp() {
        val prefs = getSharedPreferences("session_prefs", Context.MODE_PRIVATE)
        prefs.edit().putLong("last_background_time", System.currentTimeMillis()).apply()
    }

    private fun checkSessionTimeout() {
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) return

        val prefs = getSharedPreferences("session_prefs", Context.MODE_PRIVATE)
        val lastBackgroundTime = prefs.getLong("last_background_time", 0L)
        
        if (lastBackgroundTime != 0L) {
            val elapsedMillis = System.currentTimeMillis() - lastBackgroundTime
            val fiveMinutesInMillis = 5 * 60 * 1000
            
            if (elapsedMillis > fiveMinutesInMillis) {
                auth.signOut()
                // If we are already in an activity, we might need to force redirect.
                // But usually, when the app starts, LoginActivity will handle the null user.
                // However, if the app was just backgrounded and resumed, we should redirect.
                val intent = Intent(this, LoginActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                startActivity(intent)
            }
        }
    }
}
