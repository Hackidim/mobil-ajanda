package com.hackidim.mobilajanda.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.hackidim.mobilajanda.domain.MoneyFormatter

private class TurkishMoneyTransformation(private val raw: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val value = text.text
        val commaIndex = value.indexOf(',').let { if (it < 0) value.length else it }
        val integerDigits = value.substring(0, commaIndex).count(Char::isDigit)
        val out = StringBuilder()
        val originalToTransformed = IntArray(value.length + 1)
        var digitIndex = 0
        value.forEachIndexed { index, ch ->
            originalToTransformed[index] = out.length
            if (index < commaIndex && ch.isDigit()) {
                if (digitIndex > 0 && (integerDigits - digitIndex) % 3 == 0) out.append('.')
                digitIndex++
            }
            out.append(ch)
            originalToTransformed[index + 1] = out.length
        }
        val transformed = out.toString()
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = originalToTransformed[offset.coerceIn(0, value.length)]
            override fun transformedToOriginal(offset: Int): Int {
                val target = offset.coerceIn(0, transformed.length)
                var rawIndex = 0
                while (rawIndex < originalToTransformed.size - 1 && originalToTransformed[rawIndex + 1] <= target) rawIndex++
                return rawIndex.coerceIn(0, value.length)
            }
        }
        return TransformedText(AnnotatedString(transformed), offsetMapping)
    }
}

@Composable
fun MoneyField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Tutar (₺)",
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(MoneyFormatter.sanitizeInput(it)) },
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        visualTransformation = TurkishMoneyTransformation(value)
    )
}