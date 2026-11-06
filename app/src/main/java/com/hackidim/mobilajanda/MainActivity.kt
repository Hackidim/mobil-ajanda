package com.hackidim.mobilajanda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.hackidim.mobilajanda.ui.MobilAjandaTheme
import com.hackidim.mobilajanda.ui.MobilAjandaRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as MobilAjandaApplication
        setContent { MobilAjandaTheme { MobilAjandaRoot(repository = app.repository) } }
    }
}