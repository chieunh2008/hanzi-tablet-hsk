package com.chieunh.hanzitablet.tablet

enum class TabletBrand(
    val displayName: String,
    val description: String,
    val vendorIds: Set<Int> = emptySet(),
    val defaultPressureGain: Float = 1.0f
) {
    AUTO(
        displayName = "Tự động phát hiện",
        description = "Tự nhận diện bảng vẽ USB-C (Wacom, Huion, XP-Pen, Gaomon, Veikk...) hoặc bút cảm ứng"
    ),
    WACOM(
        displayName = "Wacom",
        description = "Intuos, One by Wacom, Wacom One (VID 0x056A)",
        vendorIds = setOf(0x056A),
        defaultPressureGain = 1.0f
    ),
    HUION(
        displayName = "Huion",
        description = "Inspiroy, H640P, H430P, Kamvas (VID 0x256C)",
        vendorIds = setOf(0x256C),
        defaultPressureGain = 1.15f
    ),
    XP_PEN(
        displayName = "XP-Pen",
        description = "Deco, Star G640, Artist (VID 0x28BD)",
        vendorIds = setOf(0x28BD),
        defaultPressureGain = 1.1f
    ),
    GAOMON(
        displayName = "Gaomon",
        description = "S620, M10K Pro (VID 0x256C)",
        vendorIds = setOf(0x256C),
        defaultPressureGain = 1.15f
    ),
    VEIKK(
        displayName = "Veikk",
        description = "S640, VK640, A15 (VID 0x2FEB)",
        vendorIds = setOf(0x2FEB),
        defaultPressureGain = 1.1f
    ),
    UGEE_GENERIC(
        displayName = "Ugee / Parblo / USB-C HID",
        description = "Bảng vẽ USB-C chuẩn HID chung (Ugee, Parblo, Bosto, Xencelabs...)",
        vendorIds = setOf(0x5543, 0x0B57, 0x31DF),
        defaultPressureGain = 1.05f
    ),
    ANDROID_STYLUS(
        displayName = "S-Pen / Android Stylus",
        description = "Bút cảm ứng trực tiếp trên màn hình điện thoại/máy tính bảng",
        defaultPressureGain = 1.0f
    ),
    TOUCH_ONLY(
        displayName = "Cảm ứng tay",
        description = "Viết trực tiếp bằng ngón tay trên màn hình",
        defaultPressureGain = 1.0f
    )
}

enum class InputFilterMode(val displayName: String, val subtitle: String) {
    AUTO("Tự động", "Ưu tiên bút bảng vẽ khi kết nối, vẫn cho phép chạm tay khi cần"),
    STYLUS_ONLY("Chỉ nhận bút (Chống chạm tay)", "Bỏ qua ngón tay & lòng bàn tay, chỉ nhận nét từ bút bảng vẽ/Stylus"),
    STYLUS_AND_TOUCH("Cả bút và tay", "Nhận nét vẽ từ cả bảng vẽ USB-C, Stylus và ngón tay")
}

enum class PressureCurve(val displayName: String, val exponent: Float) {
    SOFT("Nhẹ (dễ ra nét đậm)", 0.65f),
    NORMAL("Trung bình", 1.0f),
    FIRM("Cứng (nhấn mạnh mới đậm)", 1.45f),
    OFF("Tắt (nét đều)", 0f)
}

enum class StylusButtonAction(val displayName: String) {
    UNDO("Hoàn tác nét (Undo)"),
    CLEAR("Xóa toàn bộ bảng"),
    RECOGNIZE("Kiểm tra chữ ngay"),
    NONE("Không sử dụng")
}

data class TabletSettings(
    val selectedBrand: TabletBrand = TabletBrand.AUTO,
    val inputFilterMode: InputFilterMode = InputFilterMode.AUTO,
    val pressureCurve: PressureCurve = PressureCurve.NORMAL,
    val baseStrokeWidthDp: Float = 8f,
    val showHoverCursor: Boolean = true,
    val leftHandedFlip: Boolean = false,
    val primaryButtonAction: StylusButtonAction = StylusButtonAction.UNDO,
    val secondaryButtonAction: StylusButtonAction = StylusButtonAction.CLEAR
)

data class DetectedTabletInfo(
    val isUsbTabletConnected: Boolean = false,
    val isStylusInputAvailable: Boolean = false,
    val detectedBrand: TabletBrand = TabletBrand.TOUCH_ONLY,
    val deviceName: String = "Cảm ứng màn hình",
    val vendorIdHex: String = "",
    val productIdHex: String = "",
    val allInputNames: List<String> = emptyList()
) {
    val hasHardwareTabletOrStylus: Boolean
        get() = isUsbTabletConnected || isStylusInputAvailable
}

data class StylusTelemetry(
    val x: Float = 0f,
    val y: Float = 0f,
    val pressure: Float = 0f,
    val tilt: Float = 0f,
    val toolType: String = "Chưa chạm",
    val isHovering: Boolean = false
)
