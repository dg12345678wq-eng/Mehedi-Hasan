package com.example.core.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

val LocalIsBangla = compositionLocalOf { true }

@Composable
fun txt(bn: String, en: String): String {
    return if (LocalIsBangla.current) bn else en
}

fun pickText(isBangla: Boolean, bn: String, en: String): String {
    return if (isBangla) bn else en
}

object AppLabels {
    fun formatBdt(amount: Double): String = "৳${String.format(java.util.Locale.US, "%.2f", amount)}"
    fun formatInt(value: Int): String = String.format(java.util.Locale.US, "%,d", value)
}
