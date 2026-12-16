package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.DeviceConnectionState
import com.example.data.ThemePreset
import com.example.ui.CuckooUiState
import com.example.ui.components.CompactToolbar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassKeyValue
import com.example.ui.components.GlassNoteBox
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassRow
import com.example.ui.components.GlassTextField
import com.example.ui.components.GlassWarnBox
import com.example.ui.components.IosPrimaryButton
import com.example.ui.components.IosSwitch
import com.example.ui.components.IosTonalButton
import com.example.ui.theme.BreezeAccent
import com.example.ui.theme.BreezeBgMid
import com.example.ui.theme.BreezeCard
import com.example.ui.theme.LocalCuckooTokens
import com.example.ui.theme.MacaronBgMid
import com.example.ui.theme.MacaronMist
import com.example.ui.theme.MacaronPistachio
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintBgMid
import com.example.ui.theme.MintCard
import com.example.ui.theme.SageAccent
import com.example.ui.theme.SageBgMid
import com.example.ui.theme.SageCard
import com.example.ui.theme.SandAccent
import com.example.ui.theme.SandBgMid
import com.example.ui.theme.SandCard
import com.example.ui.theme.TwilightAccent
import com.example.ui.theme.TwilightBgMid
import com.example.ui.theme.TwilightCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: CuckooUiState,
    themePreset: ThemePreset,
    opaqueCardsFallback: Boolean,
    onBack: () -> Unit,
    onOpenDiscovery: () -> Unit,
    onSaveAuthSettings: (Boolean, String) -> Unit,
    onClearLocalToken: () -> Unit,
    onStartReprovisioning: () -> Unit,
    onTriggerRestart: () -> Unit,
    onUploadOtaFirmware: (ByteArray) -> Unit,
    buildSnapshotJson: () -> String,
    onRestoreSnapshotJson: (String) -> Unit,
    onSelectThemePreset: (ThemePreset) -> Unit,
    onSetOpaqueCardsFallback: (Boolean) -> Unit
) {
    val tokens = LocalCuckooTokens.current
    val context = LocalContext.current
    val isOnline = uiState.connectionState == DeviceConnectionState.CONNECTED

    var authEnabled by remember(uiState.authTokenSetOnDevice) { mutableStateOf(uiState.authTokenSetOnDevice) }
    var newTokenInput by remember { mutableStateOf("") }
    var showRestartConfirm by remember { mutableStateOf(false) }
    var logsExpanded by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val json = buildSnapshotJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) {
                onRestoreSnapshotJson(text)
            }
        }
    }

    val otaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                onUploadOtaFirmware(bytes)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CompactToolbar(
            isRootTab = false,
            pageTitle = "系统与设置",
            showBack = true,
            showGear = false,
            onBackClick = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.cardGap)
        ) {
            item {
                val info = uiState.deviceInfo
                GlassCard(title = "设备信息") {
                    if (uiState.activeDevice == null) {
                        GlassNoteBox("尚未绑定 NeoClock 设备。点击下方搜索局域网设备或发起首次热点配网。")
                        Spacer(modifier = Modifier.height(6.dp))
                    } else {
                        GlassKeyValue("设备名称", info.hostname.ifBlank { uiState.activeDevice.hostname })
                        GlassKeyValue("局域网 IP", info.ip.ifBlank { uiState.activeDevice.lastIp })
                        GlassKeyValue("固件版本", "v${info.firmwareVersion.ifBlank { uiState.activeDevice.firmwareVersion }}")
                        GlassKeyValue("连接状态", uiState.connectionState.label)
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    GlassRow(
                        title = "切换或发现设备",
                        subtitle = "打开已保存设备列表与局域网 mDNS 扫描",
                        showTopDivider = uiState.activeDevice != null,
                        onClick = onOpenDiscovery
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "打开设备发现",
                            tint = tokens.tertiaryLabel
                        )
                    }
                }
            }

            item {
                GlassCard(title = "API 鉴权") {
                    GlassRow(
                        title = "启用访问令牌保护",
                        subtitle = if (uiState.authTokenSetOnDevice) "固件已设置令牌" else "当前免令牌访问"
                    ) {
                        IosSwitch(
                            checked = authEnabled,
                            enabled = isOnline,
                            onCheckedChange = { authEnabled = it },
                            contentDesc = "API 鉴权开关"
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    GlassTextField(
                        value = newTokenInput,
                        onValueChange = { newTokenInput = it },
                        enabled = isOnline,
                        placeholder = "新令牌 8..32 字符（不回显旧令牌）"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassWarnBox("重要：忘记固件令牌后无法通过网络找回，只能对时钟执行恢复出厂设置。")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IosPrimaryButton(
                            text = "保存鉴权设置",
                            enabled = isOnline && !uiState.isWriting,
                            onClick = { onSaveAuthSettings(authEnabled, newTokenInput.trim()) },
                            modifier = Modifier.weight(1f)
                        )
                        IosTonalButton(
                            text = "擦除本机凭据",
                            textColor = tokens.red,
                            onClick = onClearLocalToken,
                            modifier = Modifier.testTag("settings_clear_token_button")
                        )
                    }
                }
            }

            item {
                GlassCard(title = "维护与备份") {
                    GlassRow(
                        title = "重新配网 (SoftAP 向导)",
                        subtitle = "更换家庭 WiFi 时连接设备热点写入新凭据",
                        onClick = onStartReprovisioning
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "重新配网", tint = tokens.tertiaryLabel)
                    }
                    GlassRow(
                        title = "重启设备",
                        subtitle = if (isOnline) "重启并自动进入 60 秒重连等待" else "需设备在线后可用",
                        showTopDivider = true,
                        onClick = if (isOnline) ({ showRestartConfirm = true }) else null
                    ) {
                        if (isOnline) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "重启设备", tint = tokens.tertiaryLabel)
                        } else {
                            GlassPill(text = "需在线")
                        }
                    }
                    GlassRow(
                        title = "OTA 固件升级 (.bin)",
                        subtitle = if (isOnline) "选择固件文件上传升级" else "需设备在线后可用",
                        showTopDivider = true,
                        onClick = if (isOnline) ({ otaLauncher.launch(arrayOf("*/*")) }) else null
                    ) {
                        if (isOnline) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "OTA 升级", tint = tokens.tertiaryLabel)
                        } else {
                            GlassPill(text = "需在线")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IosTonalButton(
                            text = "导出配置快照",
                            onClick = { exportLauncher.launch("cuckoo-snapshot.json") },
                            modifier = Modifier.weight(1f)
                        )
                        IosTonalButton(
                            text = "还原快照 JSON",
                            enabled = isOnline,
                            onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                GlassCard(title = "主题与外观配置") {
                    Text(
                        text = "浅色风格（清爽桌搭 · 极简工业）",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryLabel
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_theme_preset_control"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val lightPresets = listOf(
                            ThemePreset.BREEZE,
                            ThemePreset.MINT,
                            ThemePreset.SAND_AMBER,
                            ThemePreset.SAGE,
                            ThemePreset.MACARON
                        )
                        lightPresets.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { preset ->
                                    ThemePresetCard(
                                        preset = preset,
                                        selected = themePreset == preset,
                                        onClick = { onSelectThemePreset(preset) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "夜间床头深色",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
                        ThemePresetCard(
                            preset = ThemePreset.TWILIGHT,
                            selected = themePreset == ThemePreset.TWILIGHT,
                            onClick = { onSelectThemePreset(ThemePreset.TWILIGHT) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassRow(
                        title = "纯平无阴影卡片",
                        subtitle = "关闭卡片微投影，使用纯平极简卡片",
                        showTopDivider = true
                    ) {
                        IosSwitch(
                            checked = opaqueCardsFallback,
                            onCheckedChange = onSetOpaqueCardsFallback,
                            contentDesc = "纯平无阴影卡片开关"
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { logsExpanded = !logsExpanded }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("最近 API 操作日志 (${uiState.logs.size})", style = MaterialTheme.typography.bodyMedium, color = tokens.label)
                        GlassPill(text = if (logsExpanded) "收起" else "查看")
                    }
                    AnimatedVisibility(visible = logsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (uiState.logs.isEmpty()) {
                                GlassNoteBox("暂无本次会话 API 请求记录。")
                            } else {
                                uiState.logs.take(15).forEach { entry ->
                                    val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.timestampMillis))
                                    Text(
                                        text = "$ts [${entry.statusCode}] ${entry.method} ${entry.path} · ${entry.message}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.statusCode in 200..299) tokens.secondaryLabel else tokens.red
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(title = "关于 Cuckoo") {
                    GlassKeyValue("App 版本", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    GlassKeyValue("固件版本", "v${uiState.deviceInfo.firmwareVersion.ifBlank { uiState.activeDevice?.firmwareVersion ?: "0.1.0" }}")
                    GlassKeyValue("接口协议", "NeoClock v1")
                    GlassKeyValue("当前主题", "${themePreset.label} · ${themePreset.subtitle}")
                }
            }
        }
    }

    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            title = { Text("确认重启 NeoClock？") },
            text = { Text("重启过程约 5–15 秒，期间点阵屏将短暂离线，App 会自动进入重启等待与局域网重连流程。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartConfirm = false
                        onTriggerRestart()
                    }
                ) { Text("确认重启", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirm = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun ThemePresetCard(
    preset: ThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val (bgColor, cardColor, accentColor) = when (preset) {
        ThemePreset.BREEZE -> Triple(BreezeBgMid, BreezeCard, BreezeAccent)
        ThemePreset.MINT -> Triple(MintBgMid, MintCard, MintAccent)
        ThemePreset.SAND_AMBER -> Triple(SandBgMid, SandCard, SandAccent)
        ThemePreset.SAGE -> Triple(SageBgMid, SageCard, SageAccent)
        ThemePreset.MACARON -> Triple(MacaronPistachio, MacaronBgMid, MacaronMist)
        ThemePreset.TWILIGHT -> Triple(TwilightBgMid, TwilightCard, TwilightAccent)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) tokens.glassElevated else tokens.glassRecessed,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) tokens.accent else tokens.borderHairline
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("theme_preset_${preset.name}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(bgColor).border(0.5.dp, tokens.borderHairline, CircleShape))
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(cardColor).border(0.5.dp, tokens.borderHairline, CircleShape))
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(accentColor).border(0.5.dp, tokens.borderHairline, CircleShape))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = preset.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) tokens.accent else tokens.tertiaryLabel
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.label
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.secondaryLabel
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(tokens.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "已选中 ${preset.label}",
                        tint = tokens.onAccent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
