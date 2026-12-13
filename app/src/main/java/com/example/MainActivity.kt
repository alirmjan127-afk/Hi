package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.LedgerRepository
import com.example.ui.BakirKhataApp
import com.example.ui.LedgerViewModel
import com.example.ui.LedgerViewModelFactory
import com.example.ui.theme.BakirKhataTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE)
        )

        val database = AppDatabase.getInstance(applicationContext)
        val repository = LedgerRepository(database.ledgerDao(), applicationContext)
        val factory = LedgerViewModelFactory(repository)

        setContent {
            BakirKhataTheme {
                val viewModel: LedgerViewModel = viewModel(factory = factory)
                BakirKhataApp(viewModel = viewModel)
            }
        }
    }
}
