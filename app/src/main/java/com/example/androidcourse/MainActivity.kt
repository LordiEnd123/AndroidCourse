package com.example.androidcourse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.androidcourse.navigation.ReactorApp
import com.example.androidcourse.ui.ReactorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as ReactorApplication
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                val vm: ReactorViewModel = viewModel(factory = app.reactorViewModelFactory)
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ReactorApp(
                        vm = vm,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}