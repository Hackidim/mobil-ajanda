package com.hackidim.mobilajanda.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.security.MessageDigest
import java.security.SecureRandom

object PinSecurity {
    fun create(pin: String): Pair<String, String> {
        require(pin.length in 4..8 && pin.all(Char::isDigit)) { "PIN 4-8 rakamdan oluşmalı." }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = digest(salt, pin.toByteArray(Charsets.UTF_8))
        return salt.toHex() to hash.toHex()
    }
    fun verify(pin: String, saltHex: String?, expectedHex: String?): Boolean {
        if (saltHex.isNullOrBlank() || expectedHex.isNullOrBlank() || pin.length !in 4..8 || !pin.all(Char::isDigit)) return false
        return runCatching {
            MessageDigest.isEqual(digest(saltHex.hexToBytes(), pin.toByteArray(Charsets.UTF_8)), expectedHex.hexToBytes())
        }.getOrDefault(false)
    }
    private fun digest(salt: ByteArray, pin: ByteArray): ByteArray {
        val input = ByteArray(salt.size + pin.size)
        System.arraycopy(salt, 0, input, 0, salt.size)
        System.arraycopy(pin, 0, input, salt.size, pin.size)
        return MessageDigest.getInstance("SHA-256").digest(input)
    }
    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.hexToBytes(): ByteArray {
        require(length % 2 == 0)
        return chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
}

@Composable
fun PinGateScreen(salt: String?, hash: String?, onUnlock: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Mobil Ajanda", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text("Devam etmek için PIN kodunu gir.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(
            value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(8); error = null },
            modifier = Modifier.fillMaxWidth(), label = { Text("PIN kodu") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(16.dp))
        Button(onClick = { if (PinSecurity.verify(pin, salt, hash)) onUnlock() else error = "PIN kodu yanlış. Tekrar dene." }, modifier = Modifier.fillMaxWidth()) { Text("Kilidi aç") }
    }
}
