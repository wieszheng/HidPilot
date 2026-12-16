package com.example.data

enum class ThemeMode(val label: String) {
    DARK("深色"),
    LIGHT("浅色"),
    FOLLOW_SYSTEM("跟随系统")
}

enum class BtPermissionStatus(val label: String) {
    DENIED("未授权"),
    GRANTED("已授权")
}

enum class PhoneBluetoothStatus(val label: String) {
    ON("已开启"),
    OFF("已关闭"),
    TURNING("切换中"),
    UNSUPPORTED("不支持"),
    UNKNOWN("未知")
}

enum class PairedTargetStatus(val label: String) {
    NOT_SELECTED("未选择"),
    PAIRED("已配对"),
    NOT_FOUND_IN_PAIRED("当前配对列表未找到"),
    UNKNOWN("未知")
}

enum class InputDeviceStatus(val label: String) {
    NOT_ASSOCIATED("未关联"),
    IDENTIFIED("已识别"),
    NOT_PRESENT("当前未出现"),
    AMBIGUOUS_MATCH("匹配不唯一"),
    UNKNOWN("未知")
}

enum class HidCapability(val label: String) {
    KEYBOARD("键盘"),
    STYLUS("笔"),
    MOUSE("鼠标")
}

data class BondedBluetoothDeviceInfo(
    val name: String,
    val address: String,
    val isDuplicateName: Boolean = false
)

data class ExternalInputDeviceInfo(
    val deviceId: Int,
    val name: String,
    val descriptor: String,
    val vendorId: Int,
    val productId: Int,
    val capabilities: List<HidCapability>,
    val isDuplicateName: Boolean = false
)

data class SavedTargetSelection(
    val btAddress: String? = null,
    val btName: String? = null,
    val inputDescriptor: String? = null,
    val inputName: String? = null,
    val inputVendorId: Int? = null,
    val inputProductId: Int? = null,
)

data class ConnectionSnapshot(
    val btPermission: BtPermissionStatus = BtPermissionStatus.DENIED,
    val phoneBluetooth: PhoneBluetoothStatus = PhoneBluetoothStatus.UNKNOWN,
    val pairedTargetStatus: PairedTargetStatus = PairedTargetStatus.NOT_SELECTED,
    val savedTargetName: String? = null,
    val savedTargetAddress: String? = null,
    val inputDeviceStatus: InputDeviceStatus = InputDeviceStatus.NOT_ASSOCIATED,
    val savedInputName: String? = null,
    val declaredCapabilities: List<HidCapability> = emptyList(),
    val boardReadinessText: String = "当前未获取，由电脑 CLI 核验",
    val lastCheckedAtMillis: Long? = null,
    val leftWorkbenchSinceLastCheck: Boolean = false,
    val bondedDevices: List<BondedBluetoothDeviceInfo> = emptyList(),
    val bondedListChanged: Boolean = false,
    val bondedQueryError: String? = null,
    val externalInputDevices: List<ExternalInputDeviceInfo> = emptyList(),
    val inputQueryError: String? = null,
)

enum class ObservationType(val label: String) {
    ASCII("ASCII"),
    CHINESE_INPUT("中文输入"),
    TOUCH_GESTURE("触点与手势")
}

enum class ObservationStatus(val label: String) {
    PENDING_START("待开始"),
    IN_PROGRESS("未结束"),
    PENDING_REVIEW("待审核"),
    ENDED("已结束"),
    ABORTED("已中止")
}

enum class InputMode(val label: String, val recordType: ObservationType) {
    ASCII("ASCII 基线", ObservationType.ASCII),
    CHINESE("中文组合观察", ObservationType.CHINESE_INPUT)
}

enum class InputObservationStatus(val label: String, val recordStatus: ObservationStatus) {
    PENDING_START("待开始", ObservationStatus.PENDING_START),
    OBSERVING("观察中", ObservationStatus.IN_PROGRESS),
    ENDED("已结束", ObservationStatus.ENDED),
    ABORTED("已中止", ObservationStatus.ABORTED)
}

data class InputObservationState(
    val activeRecordId: Long? = null,
    val selectedMode: InputMode? = null,
    val status: InputObservationStatus = InputObservationStatus.PENDING_START,
    val keyEventCount: Int = 0,
    val textChangeCount: Int = 0,
    val imeCallCount: Int = 0,
    val anomalyReason: String = "",
    val startedAtMillis: Long? = null
)

enum class CanvasMode(val label: String, val totalSamples: Int) {
    CENTER_TRIPLE("中心三次基线", 3),
    LONG_PRESS_AND_DRAG("长按与拖动基线", 2),
    FULL_108_SAMPLES("高级：完整 108 样本", 108)
}

enum class TargetKind(val label: String) {
    TAP("点击目标"),
    LONG_PRESS("长按目标"),
    DRAG("拖动目标")
}

data class TouchTargetSpec(
    val index: Int,
    val total: Int,
    val kind: TargetKind,
    val normX: Float,
    val normY: Float,
    val normEndX: Float? = null,
    val normEndY: Float? = null,
    val label: String
)

data class TouchPointSample(
    val x: Float,
    val y: Float,
    val normX: Float,
    val normY: Float,
    val timestampMs: Long,
    val action: String,
    val toolType: String
)

data class RecordedCanvasStep(
    val stepIndex: Int,
    val kind: TargetKind,
    val targetNormX: Float,
    val targetNormY: Float,
    val targetEndNormX: Float?,
    val targetEndNormY: Float?,
    val measuredStartX: Float,
    val measuredStartY: Float,
    val measuredEndX: Float,
    val measuredEndY: Float,
    val durationMs: Long,
    val pointerTool: String,
    val points: List<TouchPointSample>,
    val reviewed: Boolean = false,
    val anomalyNote: String = ""
)

data class CanvasSessionState(
    val activeRecordId: Long? = null,
    val mode: CanvasMode? = null,
    val status: ObservationStatus = ObservationStatus.PENDING_START,
    val targets: List<TouchTargetSpec> = emptyList(),
    val currentStepIndex: Int = 0,
    val completedSteps: List<RecordedCanvasStep> = emptyList(),
    val pendingStep: RecordedCanvasStep? = null,
    val activeTrail: List<TouchPointSample> = emptyList(),
    val anomalyReason: String = "",
    val viewportWidthPx: Int = 0,
    val viewportHeightPx: Int = 0,
    val createdAtMillis: Long? = null,
    val updatedAtMillis: Long? = null
) {
    val recordedSampleCount: Int
        get() = completedSteps.size + if (pendingStep != null) 1 else 0

    val totalTargetCount: Int
        get() = targets.size
}
