package com.vibecoding.simplechat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {

    // Initialize ViewModel using activity delegate
    private val viewModel: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            // Render our stunning Compose interface and start lifecycle
            ChatAppScreen(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        // Auto connect socket on launch or resume
        viewModel.connect()
    }
}
