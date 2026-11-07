package com.hackidim.mobilajanda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import com.hackidim.mobilajanda.ui.MobilAjandaTheme
import com.hackidim.mobilajanda.ui.MobilAjandaRoot
import com.hackidim.mobilajanda.ui.PinGateScreen
import com.hackidim.mobilajanda.ui.PinSecurity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as MobilAjandaApplication
        val preferences = getSharedPreferences("mobil_ajanda_preferences", MODE_PRIVATE)
        setContent {
            var themeMode by remember { mutableStateOf(preferences.getString("theme_mode", "SYSTEM") ?: "SYSTEM") }
            var pinSalt by remember { mutableStateOf(preferences.getString("pin_salt", null)) }
            var pinHash by remember { mutableStateOf(preferences.getString("pin_hash", null)) }
            var unlocked by remember { mutableStateOf(pinHash.isNullOrBlank()) }
            val dark = when (themeMode) { "DARK" -> true; "LIGHT" -> false; else -> isSystemInDarkTheme() }
            MobilAjandaTheme(darkTheme = dark) {
                if (!pinHash.isNullOrBlank() && !unlocked) {
                    PinGateScreen(pinSalt, pinHash) { unlocked = true }
                } else {
                    MobilAjandaRoot(
                        repository = app.repository,
                        themeMode = themeMode,
                        pinEnabled = !pinHash.isNullOrBlank(),
                        onThemeSelected = { selected ->
                            themeMode = selected
                            preferences.edit().putString("theme_mode", selected).apply()
                        },
                        onPinSet = { pin ->
                            val credential = PinSecurity.create(pin)
                            pinSalt = credential.first
                            pinHash = credential.second
                            preferences.edit().putString("pin_salt", pinSalt).putString("pin_hash", pinHash).apply()
                        },
                        onPinRemove = { pin ->
                            val valid = PinSecurity.verify(pin, pinSalt, pinHash)
                            if (valid) {
                                pinSalt = null
                                pinHash = null
                                preferences.edit().remove("pin_salt").remove("pin_hash").apply()
                            }
                            valid
                        }
                    )
                }
            }
        }
    }
}
