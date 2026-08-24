package com.spintraining

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.spintraining.data.createWorkoutRepository

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Récupère directement le Repository sans fuite de dépendance Room
        val repository = createWorkoutRepository(applicationContext)

        setContent {
            App(repository = repository)
        }
    }
}