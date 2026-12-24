package com.auraflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.auraflow.ui.AuraApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AuraFlowApplication).container
        setContent {
            AuraApp(
                auraRepository = container.auraRepository,
                authRepository = container.authRepository,
                aiRepository = container.aiRepository
            )
        }
    }
}
