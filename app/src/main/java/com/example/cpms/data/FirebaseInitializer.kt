package com.example.cpms.data

import android.content.Context
import com.google.firebase.FirebaseApp

object FirebaseInitializer {
    fun init(context: Context) {
        try {
            FirebaseApp.initializeApp(context)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
