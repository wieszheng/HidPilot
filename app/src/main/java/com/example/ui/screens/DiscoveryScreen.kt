package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DiscoveredDevice
import com.example.data.SavedDevice
import com.example.ui.CuckooUiState
import com.example.ui.components.CompactToolbar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassErrorBanner
import com.example.ui.components.GlassNoteBox
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassRow
import com.example.ui.components.GlassTextField
import com.example.ui.components.IosPrimaryButton
import com.example.ui.components.IosTonalButton
import com.example.ui.theme.LocalCuckooTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiscoveryScreen(
    uiState: CuckooUiState,
    canNavigateBack: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onRescan: () -> Unit,
    onSelectSavedDevice: (SavedDevice) -> Unit,
    onRemoveSavedDevice: (String) -> Unit,
    onSelectDiscoveredDevice: (DiscoveredDevice) -> Unit,
    onManualConnect: (String) -> Unit,
    onStartWizard: () -> Unit,
    onSkipToHome: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    var showManualDialog by remember { mutableStateOf(false) }
    var manualHost by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        CompactToolbar(
            isRootTab = false,
            pageTitle = "设备发现",
            showBack = canNavigateBack,
            showGear = false,
            onBackClick = if (canNavigateBack) onBack else null,
            onGearClick = null
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.cardGap)
        ) {
            if (!uiState.discoveryError.isNullOrBlank()) {
                item {
                    GlassErrorBanner(
                        text = uiState.discoveryError,
                        actionText = "重新扫描",
                        onAction = onRescan
                    )
                }
            }

            if (uiState.savedDevices.isNotEmpty()) {
                item {
                    GlassCard(title = "已保存设备") {
                        uiState.savedDevices.forEachIndexed { idx, device ->
                            val isActive = uiState.activeDevice?.hostname == device.hostname
                            val seenText = remember(device.lastSeenAtMillis) {
                                SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                                    .format(Date(device.lastSeenAtMillis))
                            }
                            GlassRow(
                                title = device.displayName.ifBlank { device.hostname },
                                subtitle = "${device.lastIp} · v${device.firmwareVersion.ifBlank { "0.1.0" }} · $seenText",
                                showTopDivider = idx > 0,
                                onClick = { onSelectSavedDevice(device) }
                            ) {
                                if (isActive) {
                                    GlassPill(
                                        text = "当前",
                                        dotColor = tokens.green,
                                        textColor = tokens.green
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveSavedDevice(device.hostname) },
                                    modifier = Modifier.testTag("remove_device_${device.hostname}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "移除 ${device.hostname}",
                                        tint = tokens.tertiaryLabel
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(title = "局域网自动发现") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.isDiscovering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = tokens.accent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Wifi,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = if (uiState.isDiscovering) "正在扫描同一 WiFi 下的时钟…" else "已发现 ${uiState.discoveredDevices.size} 台设备",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.secondaryLabel
                            )
                        }

                        IosTonalButton(
                            text = "重新扫描",
                            enabled = !uiState.isDiscovering,
                            onClick = onRescan,
                            modifier = Modifier.testTag("rescan_mdns_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (uiState.discoveredDevices.isEmpty() && !uiState.isDiscovering) {
                        GlassNoteBox(
                            text = "未发现局域网设备。如果是新时钟，请把时钟通电，屏幕出现 SETUP 后点下面的「扫描附近设备热点」。"
                        )
                    } else {
                        uiState.discoveredDevices.forEachIndexed { idx, dev ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (idx > 0) 8.dp else 0.dp)
                                    .clickable { onSelectDiscoveredDevice(dev) }
                                    .testTag("discovered_device_${dev.hostname}"),
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.glassRecessed
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dev.hostname,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.label
                                        )
                                        Text(
                                            text = "${dev.ip}:${dev.port} · 固件 v${dev.firmwareVersion}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.secondaryLabel
                                        )
                                    }
                                    GlassPill(
                                        text = "连接",
                                        dotColor = tokens.accent,
                                        textColor = tokens.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(title = "首次配网与手动接入") {
                    Text(
                        text = "把时钟通电，屏幕出现 SETUP 后点下面的按钮开始配网，或手动输入时钟的局域网 IP / .local 地址。",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryLabel
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    IosPrimaryButton(
                        text = "扫描附近设备热点（配网向导）",
                        onClick = onStartWizard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_provisioning_button")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    IosTonalButton(
                        text = "手动输入地址 (IP / .local)",
                        onClick = { showManualDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_host_button")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    IosTonalButton(
                        text = "跳过连接，先进入主页",
                        onClick = onSkipToHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("skip_to_home_button")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassNoteBox(
                        text = "权限说明：局域网 mDNS 与热点配网仅在本地 WiFi 内探测，不上传设备信息。Android 13+ 使用附近 WiFi 权限，Android 12 及以下系统要求定位权限仅用于扫描热点 SSID。"
                    )
                }
            }
        }
    }

    if (showManualDialog) {
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("手动输入设备地址") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "输入 NeoClock 的局域网 IP（例如 192.168.1.42）或 mDNS 主机名（例如 NeoClock_a1b2c3.local）。",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryLabel
                    )
                    GlassTextField(
                        value = manualHost,
                        onValueChange = { manualHost = it },
                        placeholder = "192.168.1.42 或 NeoClock_a1b2c3.local",
                        modifier = Modifier.testTag("manual_host_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showManualDialog = false
                        onManualConnect(manualHost)
                    },
                    modifier = Modifier.testTag("manual_host_confirm")
                ) {
                    Text("探测并连接")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}
