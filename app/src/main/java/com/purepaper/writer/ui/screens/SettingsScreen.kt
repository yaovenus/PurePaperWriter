package com.purepaper.writer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.purepaper.writer.data.prefs.AutoLockTimeout
import com.purepaper.writer.data.prefs.WriterSettings
import com.purepaper.writer.ui.theme.LocalPaperPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: WriterSettings,
    isSyncing: Boolean,
    syncMessage: String?,
    biometricSupported: Boolean,
    onExportChapter: (format: String) -> Unit,
    onExportBook: (format: String) -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportTextChapter: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onSaveWebDav: (url: String, user: String, password: String?, path: String) -> Unit,
    onTestWebDav: (url: String, user: String, password: String?, path: String) -> Unit,
    onUploadWebDav: () -> Unit,
    onDownloadWebDav: () -> Unit,
    onSetupPin: (String) -> Unit,
    onDisableLock: () -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onAutoLockTimeoutChange: (AutoLockTimeout) -> Unit,
    onHideInRecentsChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalPaperPalette.current
    var davUrl by remember(settings.webDavUrl) { mutableStateOf(settings.webDavUrl) }
    var davUser by remember(settings.webDavUsername) { mutableStateOf(settings.webDavUsername) }
    var davPass by remember { mutableStateOf("") }
    var davPath by remember(settings.webDavRemotePath) { mutableStateOf(settings.webDavRemotePath) }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = palette.ink)
            }
            Text("备份、同步与安全", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
        }
        HorizontalDivider(color = palette.divider, thickness = 0.6.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Section 1: Export & Import
            SectionCard("导入与导出") {
                Text("导出当前章节", fontSize = 12.5.sp, color = palette.inkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPill("TXT", Icons.Rounded.Download, Modifier.weight(1f)) { onExportChapter("txt") }
                    ActionPill("Markdown", Icons.Rounded.Download, Modifier.weight(1f)) { onExportChapter("md") }
                    ActionPill("HTML", Icons.Rounded.Download, Modifier.weight(1f)) { onExportChapter("html") }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text("导出整本作品", fontSize = 12.5.sp, color = palette.inkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPill("TXT", Icons.Rounded.Download, Modifier.weight(1f)) { onExportBook("txt") }
                    ActionPill("Markdown", Icons.Rounded.Download, Modifier.weight(1f)) { onExportBook("md") }
                    ActionPill("HTML", Icons.Rounded.Download, Modifier.weight(1f)) { onExportBook("html") }
                }

                HorizontalDivider(color = palette.divider.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 4.dp))

                Text("全库 JSON 备份与本地导入", fontSize = 12.5.sp, color = palette.inkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPill("导出全库备份", Icons.Rounded.Download, Modifier.weight(1f), onExportJsonBackup)
                    ActionPill("恢复 JSON 备份", Icons.Rounded.Upload, Modifier.weight(1f), onImportJsonBackup)
                }
                ActionPill("导入 TXT / MD 到当前作品", Icons.Rounded.Upload, Modifier.fillMaxWidth(), onImportTextChapter)
            }

            // Section 2: WebDAV Cloud Sync
            SectionCard("WebDAV 云同步") {
                Text(
                    text = if (settings.lastSyncTime > 0L) {
                        "上次同步：${fmt.format(Date(settings.lastSyncTime))}"
                    } else {
                        "支持坚果云、Nextcloud、群晖 NAS 等标准 WebDAV 服务。"
                    },
                    fontSize = 12.sp,
                    color = palette.inkSecondary
                )

                OutlinedTextField(
                    value = davUrl,
                    onValueChange = { davUrl = it },
                    label = { Text("服务器地址（如 https://dav.jianguoyun.com/dav）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = davUser,
                    onValueChange = { davUser = it },
                    label = { Text("账号 / 邮箱") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = davPass,
                    onValueChange = { davPass = it },
                    label = {
                        Text(
                            if (settings.webDavPasswordEncrypted.isNotEmpty())
                                "应用密码（已加密保存，留空不修改）"
                            else
                                "应用专用密码"
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = davPath,
                    onValueChange = { davPath = it },
                    label = { Text("远端目录路径") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSaveWebDav(davUrl, davUser, davPass.ifEmpty { null }, davPath) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("保存配置", color = palette.ink, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = { onTestWebDav(davUrl, davUser, davPass.ifEmpty { null }, davPath) },
                        enabled = !isSyncing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudDone, null, modifier = Modifier.size(16.dp), tint = palette.accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("测试连接", color = palette.accent, fontSize = 13.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onUploadWebDav,
                        enabled = !isSyncing && settings.webDavUrl.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("上传到云端", fontSize = 13.sp)
                    }
                    Button(
                        onClick = onDownloadWebDav,
                        enabled = !isSyncing && settings.webDavUrl.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceElevated, contentColor = palette.ink),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("从云端拉取", fontSize = 13.sp)
                    }
                }

                if (isSyncing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(syncMessage ?: "正在同步…", fontSize = 12.sp, color = palette.inkSecondary)
                    }
                } else if (!syncMessage.isNullOrBlank()) {
                    Text(syncMessage, fontSize = 12.sp, color = palette.accent)
                }
            }

            // Section 3: App Lock & Privacy
            SectionCard("应用锁与隐私") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("数字密码锁", fontSize = 14.sp, color = palette.ink)
                            Text(
                                text = if (settings.appLockEnabled) "已开启（加盐哈希保护）" else "关闭状态",
                                fontSize = 11.5.sp,
                                color = palette.inkSecondary
                            )
                        }
                    }
                    Switch(
                        checked = settings.appLockEnabled,
                        onCheckedChange = { enable ->
                            if (enable) showPinSetupDialog = true else onDisableLock()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.surfaceElevated,
                            checkedTrackColor = palette.accent
                        )
                    )
                }

                if (settings.appLockEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showPinSetupDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("修改密码", fontSize = 12.5.sp, color = palette.ink)
                        }
                    }

                    if (biometricSupported) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Fingerprint, null, tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("指纹 / 面容解锁", fontSize = 14.sp, color = palette.ink)
                            }
                            Switch(
                                checked = settings.biometricEnabled,
                                onCheckedChange = onBiometricChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.surfaceElevated,
                                    checkedTrackColor = palette.accent
                                )
                            )
                        }
                    }

                    Text("自动锁定时机", fontSize = 12.5.sp, color = palette.inkSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AutoLockTimeout.entries.forEach { timeout ->
                            val selected = settings.autoLockTimeout == timeout
                            Text(
                                text = timeout.displayName.replace("锁定", ""),
                                fontSize = 11.5.sp,
                                color = if (selected) palette.accent else palette.inkSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (selected) palette.accentSoft else palette.background)
                                    .clickable { onAutoLockTimeoutChange(timeout) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("最近任务隐私模糊", fontSize = 14.sp, color = palette.ink)
                        Text("启用系统 FLAG_SECURE 防止后台预览或截屏", fontSize = 11.5.sp, color = palette.inkSecondary)
                    }
                    Switch(
                        checked = settings.hideInRecents,
                        onCheckedChange = onHideInRecentsChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.surfaceElevated,
                            checkedTrackColor = palette.accent
                        )
                    )
                }
            }

            // About footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("素纸写作 · PurePaper Writer v1.0.0", fontSize = 12.sp, color = palette.inkHint)
                Text("Room WAL 本地存储 · 时光机快照 · 零干扰纸感", fontSize = 11.sp, color = palette.inkHint)
            }
        }
    }

    if (showPinSetupDialog) {
        SetPinDialog(
            onDismiss = { showPinSetupDialog = false },
            onConfirm = { pin ->
                onSetupPin(pin)
                showPinSetupDialog = false
            }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    val palette = LocalPaperPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
        content()
    }
}

@Composable
private fun ActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalPaperPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = palette.accent, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = palette.ink)
    }
}

@Composable
private fun SetPinDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val palette = LocalPaperPalette.current
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = { Text("设置 4–6 位数字密码", fontSize = 16.sp, color = palette.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin1 = it },
                    label = { Text("输入密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin2 = it },
                    label = { Text("再次确认密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = palette.danger, fontSize = 12.sp)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = palette.inkSecondary) }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin1.length !in 4..6 -> error = "请输入 4 到 6 位数字"
                        pin1 != pin2 -> error = "两次输入的密码不一致"
                        else -> onConfirm(pin1)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Text("启用")
            }
        }
    )
}
