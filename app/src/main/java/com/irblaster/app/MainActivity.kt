package com.irblaster.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.irblaster.app.data.RemoteStore
import com.irblaster.app.ir.IrTransmitter
import com.irblaster.app.ui.IrBlasterApp
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = RemoteStore(File(filesDir, "remotes"))
        val transmitter = IrTransmitter(this)
        setContent {
            MaterialTheme {
                IrBlasterApp(store = store, transmitter = transmitter)
            }
        }
    }
}
