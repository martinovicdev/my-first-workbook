package app.vjezbenica

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import app.vjezbenica.ui.App
import app.vjezbenica.ui.WorkbookState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val state = ViewModelProvider(this)[WorkbookHolder::class.java].state
        setContent { App(state) }
    }
}

/** Keeps the selected photo, crop, name and PDF alive across configuration changes (e.g. rotation). */
internal class WorkbookHolder : ViewModel() {
    val state = WorkbookState()
}
