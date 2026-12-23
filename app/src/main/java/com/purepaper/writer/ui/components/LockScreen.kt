package com.purepaper.writer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.purepaper.writer.ui.theme.LocalPaperPalette

@Composable
fun LockScreen(
    biometricAvailable: Boolean,
    onVerifyPin: (String) -> Boolean,
    onRequestBiometric: () -> Unit,
) {
    val palette = LocalPaperPalette.current
    var entered by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun appendDigit(d: String) {
        if (entered.length >= 6) return
        errorText = null
        val next = entered + d
        entered = next
        if (next.length >= 4 && onVerifyPin(next)) {
            entered = ""
        } else if (next.length == 6) {
            errorText = "密码不正确，请重试"
            entered = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Lock, null, tint = palette.accent, modifier = Modifier.size(34.dp))
        Spacer(modifier = Modifier.height(14.dp))
        Text("素纸写作已锁定", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = errorText ?: "请输入应用锁密码",
            fontSize = 13.sp,
            color = if (errorText != null) palette.danger else palette.inkSecondary
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Pin dots
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(6) { idx ->
                val filled = idx < entered.length
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(if (filled) palette.accent else palette.surface)
                        .border(1.dp, if (filled) palette.accent else palette.divider, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(34.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
        )
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    row.forEach { digit ->
                        KeypadCircle(digit) { appendDigit(digit) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .clickable(enabled = biometricAvailable) { onRequestBiometric() },
                    contentAlignment = Alignment.Center
                ) {
                    if (biometricAvailable) {
                        Icon(Icons.Rounded.Fingerprint, "指纹解锁", tint = palette.accent, modifier = Modifier.size(30.dp))
                    }
                }
                KeypadCircle("0") { appendDigit("0") }
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (entered.isNotEmpty()) entered = entered.dropLast(1)
                            errorText = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, "退格", tint = palette.inkSecondary, modifier = Modifier.size(22.dp))
                }
            }
        }

        if (entered.length == 4 || entered.length == 5) {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "验证密码",
                fontSize = 13.5.sp,
                color = palette.accent,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        if (!onVerifyPin(entered)) {
                            errorText = "密码不正确，请重试"
                            entered = ""
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
private fun KeypadCircle(label: String, onClick: () -> Unit) {
    val palette = LocalPaperPalette.current
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(palette.surface)
            .border(0.6.dp, palette.divider, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 23.sp, fontWeight = FontWeight.Medium, color = palette.ink)
    }
}
