package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.WizardStep
import com.example.ui.WizardUiState
import com.example.ui.components.CompactToolbar
import com.example.ui.components.DotMatrixPreview
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassErrorBanner
import com.example.ui.components.GlassKeyValue
import com.example.ui.components.GlassNoteBox
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassTextField
import com.example.ui.components.GlassWarnBox
import com.example.ui.components.IosPrimaryButton
import com.example.ui.components.IosTonalButton
import com.example.ui.theme.LocalCuckooTokens

/**
 * Built-in pixel pattern spelling "SETUP" on a 32x8 matrix for W01 guide preview.
 */
private fun setupBannerPixels(): List<Int> {
    val grid = IntArray(256) { 0 }
    val amber = 0xFFB000
    val rows = listOf(
        "111101111011111010010111000",
        "100001000000100010010100100",
        "111101110000100010010111000",
        "000101000000100010010100000",
        "111101111000100001100100000"
    )
    for (r in rows.indices) {
        val line = rows[r]
        for (c in line.indices) {
            if (line[c] == '1') {
                grid[(r + 1) * 32 + (c + 3)] = amber
            }
        }
    }
    return grid.toList()
}

@Composable
fun ProvisioningWizardScreen(
    wizard: WizardUiState,
    canStepBack: Boolean,
    onStepBackOrExit: () -> Unit,
    onMoveToW02: () -> Unit,
    onRefreshHotspots: () -> Unit,
    onHotspotSsidChange: (String) -> Unit,
    onConnectHotspot: (String) -> Unit,
    onHomeWifiInput: (String, String) -> Unit,
    onSubmitHomeWifi: () -> Unit,
    onRetryMdnsFromW04: () -> Unit,
    onManualIpFromW04: () -> Unit,
    onRestartWizardFromW04: () -> Unit,
    onFinishToOverview: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    val setupPixels = remember { setupBannerPixels() }

    // Enforce PRD navigation rule: W01..W03 can step back; W04/W05 block returning to W02/W03
    BackHandler(enabled = true) {
        if (canStepBack) {
            onStepBackOrExit()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        onMoveToW02()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CompactToolbar(
            isRootTab = false,
            pageTitle = "配网向导 · ${wizard.step.title}",
            showBack = canStepBack,
            showGear = false,
            onBackClick = if (canStepBack) onStepBackOrExit else null
        )

        StepIndicatorBar(currentIndex = wizard.step.index)

        AnimatedContent(
            targetState = wizard.step,
            transitionSpec = {
                val dir = if (targetState.index >= initialState.index) 1 else -1
                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { (it * 0.16f * dir).toInt() } +
                    fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { (-it * 0.12f * dir).toInt() } +
                        fadeOut(tween(160)))
            },
            label = "wizardStepTransition",
            modifier = Modifier.weight(1f)
        ) { currentStep ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.cardGap)
            ) {
                if (!wizard.errorText.isNullOrBlank()) {
                    item {
                        GlassErrorBanner(text = wizard.errorText)
                    }
                }

                when (currentStep) {
                WizardStep.W01_GUIDE -> {
                    item {
                        GlassCard(title = "第 1 步：确认时钟进入配网模式") {
                            DotMatrixPreview(
                                pixels = setupPixels,
                                powerOn = true,
                                isConnecting = false,
                                brightness = 240,
                                statusLabel = "当屏幕显示 SETUP 时设备已开启热点",
                                isStale = false,
                                descriptionText = "SETUP 配网模式点阵示例"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassNoteBox(
                                text = "如果时钟此前已配网但想换 WiFi，请长按设备配网键或使用已有设置页触发重新配网。系统仅在本地扫描 NeoClock_xxxxxx 热点，不上传位置或 WiFi 列表。"
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            IosPrimaryButton(
                                text = "我已看到 SETUP，扫描附近热点",
                                onClick = {
                                    val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        Manifest.permission.NEARBY_WIFI_DEVICES
                                    } else {
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    }
                                    permLauncher.launch(perm)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_w01_next_button")
                            )
                        }
                    }
                }

                WizardStep.W02_HOTSPOT -> {
                    item {
                        GlassCard(title = "第 2 步：连接 NeoClock 热点") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("附近 NeoClock_* 热点", style = MaterialTheme.typography.bodyMedium, color = tokens.secondaryLabel)
                                IosTonalButton(text = "重新扫描", onClick = onRefreshHotspots)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (wizard.nearbyHotspots.isEmpty()) {
                                GlassNoteBox("未扫描到热点（可能缺少权限或设备未显示 SETUP），可直接输入热点名称：")
                            } else {
                                wizard.nearbyHotspots.forEach { ap ->
                                    val selected = ap.ssid == wizard.selectedHotspotSsid
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clickable { onHotspotSsidChange(ap.ssid) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) tokens.accent.copy(alpha = 0.14f) else tokens.glassRecessed
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(ap.ssid, style = MaterialTheme.typography.bodyMedium, color = tokens.label, fontWeight = FontWeight.Medium)
                                            GlassPill(text = "${ap.rssi} dBm")
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            GlassTextField(
                                value = wizard.selectedHotspotSsid,
                                onValueChange = onHotspotSsidChange,
                                placeholder = "NeoClock_a1b2c3"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            IosPrimaryButton(
                                text = if (wizard.isBusy) wizard.statusText.ifBlank { "连接热点中…" } else "连接此热点并扫描家庭 WiFi",
                                loading = wizard.isBusy,
                                onClick = { onConnectHotspot(wizard.selectedHotspotSsid) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_w02_connect_button")
                            )
                        }
                    }
                }

                WizardStep.W03_WIFI_SELECT -> {
                    item {
                        GlassCard(title = "第 3 步：选择家庭 WiFi (2.4 GHz)") {
                            GlassNoteBox("提示：ESP32-C3 仅支持 2.4 GHz WiFi。允许开放网络（密码留空）。")
                            Spacer(modifier = Modifier.height(8.dp))
                            wizard.homeWifiList.forEach { net ->
                                val selected = net.ssid == wizard.selectedHomeSsid
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clickable { onHomeWifiInput(net.ssid, wizard.homeWifiPassword) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) tokens.accent.copy(alpha = 0.14f) else tokens.glassRecessed
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(net.ssid, style = MaterialTheme.typography.bodyMedium, color = tokens.label)
                                        GlassPill(text = "${if (net.secured) "加密" else "开放"} · ${net.rssi}dBm")
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            GlassTextField(
                                value = wizard.selectedHomeSsid,
                                onValueChange = { onHomeWifiInput(it, wizard.homeWifiPassword) },
                                placeholder = "WiFi 名称 (SSID)"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            GlassTextField(
                                value = wizard.homeWifiPassword,
                                onValueChange = { onHomeWifiInput(wizard.selectedHomeSsid, it) },
                                placeholder = "WiFi 密码（开放网络留空）"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            IosPrimaryButton(
                                text = "写入 WiFi 并重启时钟",
                                loading = wizard.isBusy,
                                onClick = onSubmitHomeWifi,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_w03_submit_button")
                            )
                        }
                    }
                }

                WizardStep.W04_REBOOTING -> {
                    item {
                        GlassCard(title = "第 4 步：等待设备重启并回到局域网") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!wizard.reconnectTimedOut) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = tokens.accent)
                                }
                                Text(
                                    text = if (wizard.reconnectTimedOut) "60 秒超时，暂未自动发现设备" else "正在局域网等待 ${wizard.selectedHotspotSsid.ifBlank { "NeoClock" }} 上线…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = tokens.label
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassWarnBox("固件已保存新凭据并正在重启（本阶段不会回退到配网表单，也不轮询 /status）。请确保手机已切回同一家庭 WiFi。")
                            if (wizard.reconnectTimedOut) {
                                Spacer(modifier = Modifier.height(12.dp))
                                IosPrimaryButton(
                                    text = "重新扫描 mDNS",
                                    onClick = onRetryMdnsFromW04,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                IosTonalButton(
                                    text = "手动输入设备 IP (去设备发现)",
                                    onClick = onManualIpFromW04,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                IosTonalButton(
                                    text = "重新开始配网向导 (W01)",
                                    onClick = onRestartWizardFromW04,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                WizardStep.W05_DONE -> {
                    item {
                        GlassCard(title = "第 5 步：配网并重连成功") {
                            GlassKeyValue("设备主机名", wizard.connectedHostname.ifBlank { "--" })
                            GlassKeyValue("局域网 IP", wizard.connectedIp.ifBlank { "--" })
                            GlassKeyValue("固件版本", "v${wizard.connectedVersion.ifBlank { "0.1.0" }}")
                            Spacer(modifier = Modifier.height(12.dp))
                            IosPrimaryButton(
                                text = "完成，进入总览",
                                onClick = onFinishToOverview,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_w05_finish_button")
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun StepIndicatorBar(currentIndex: Int) {
    val tokens = LocalCuckooTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (i in 0..4) {
            val barColor by animateColorAsState(
                targetValue = if (i <= currentIndex) tokens.accent else tokens.separator,
                animationSpec = tween(260),
                label = "wizardStepBar_$i"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}
