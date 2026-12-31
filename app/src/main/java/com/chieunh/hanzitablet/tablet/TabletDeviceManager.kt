package com.chieunh.hanzitablet.tablet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.input.InputManager
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.view.InputDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TabletDeviceManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("hanzi_tablet_settings", Context.MODE_PRIVATE)
    private val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager

    private val _detectedInfo = MutableStateFlow(DetectedTabletInfo())
    val detectedInfo: StateFlow<DetectedTabletInfo> = _detectedInfo.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<TabletSettings> = _settings.asStateFlow()

    private var isRegistered = false

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED,
                UsbManager.ACTION_USB_DEVICE_DETACHED -> refreshDevices()
            }
        }
    }

    private val inputDeviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refreshDevices()
        override fun onInputDeviceRemoved(deviceId: Int) = refreshDevices()
        override fun onInputDeviceChanged(deviceId: Int) = refreshDevices()
    }

    fun startMonitoring() {
        if (isRegistered) return
        isRegistered = true
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(usbReceiver, filter)
        }
        inputManager?.registerInputDeviceListener(inputDeviceListener, null)
        refreshDevices()
    }

    fun stopMonitoring() {
        if (!isRegistered) return
        isRegistered = false
        runCatching { context.unregisterReceiver(usbReceiver) }
        runCatching { inputManager?.unregisterInputDeviceListener(inputDeviceListener) }
    }

    fun refreshDevices() {
        val detectedNames = mutableListOf<String>()
        var usbTablet: UsbDevice? = null
        var usbBrand: TabletBrand? = null

        // 1. Scan USB Host devices (USB-C drawing tablets)
        val usbDevices = runCatching { usbManager?.deviceList?.values?.toList() }.getOrNull().orEmpty()
        for (dev in usbDevices) {
            val brand = identifyUsbBrand(dev)
            val isHidDigitizer = isLikelyHidTablet(dev)
            if (brand != null || isHidDigitizer) {
                usbTablet = dev
                usbBrand = brand ?: TabletBrand.UGEE_GENERIC
                val label = listOfNotNull(dev.manufacturerName, dev.productName)
                    .joinToString(" ")
                    .ifBlank { usbBrand.displayName }
                detectedNames.add("USB: $label (0x${dev.vendorId.toString(16).uppercase()})")
                break
            }
        }

        // 2. Scan Android InputDevices for Stylus / External Tablet Digitizers
        var stylusInputName: String? = null
        var stylusBrand: TabletBrand? = null
        for (id in InputDevice.getDeviceIds()) {
            val inputDev = InputDevice.getDevice(id) ?: continue
            val sources = inputDev.sources
            val isStylus = (sources and InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS ||
                (sources and InputDevice.SOURCE_BLUETOOTH_STYLUS) == InputDevice.SOURCE_BLUETOOTH_STYLUS
            val nameLower = inputDev.name.lowercase()
            val nameMatchesTablet = listOf("wacom", "huion", "xp-pen", "xppen", "gaomon", "veikk", "ugee", "parblo", "pen", "tablet", "digitizer")
                .any { nameLower.contains(it) }

            if (isStylus || (inputDev.isExternal && nameMatchesTablet)) {
                stylusInputName = inputDev.name
                stylusBrand = identifyBrandByName(inputDev.name) ?: TabletBrand.ANDROID_STYLUS
                detectedNames.add("Input: ${inputDev.name}")
                if (inputDev.isExternal) break
            }
        }

        val finalBrand = usbBrand ?: stylusBrand ?: TabletBrand.TOUCH_ONLY
        val finalName = when {
            usbTablet != null -> {
                val prod = listOfNotNull(usbTablet.manufacturerName, usbTablet.productName)
                    .joinToString(" ").trim()
                if (prod.isNotBlank()) prod else "${finalBrand.displayName} (USB-C)"
            }
            stylusInputName != null -> stylusInputName
            else -> "Cảm ứng màn hình"
        }

        _detectedInfo.value = DetectedTabletInfo(
            isUsbTabletConnected = usbTablet != null,
            isStylusInputAvailable = stylusInputName != null,
            detectedBrand = finalBrand,
            deviceName = finalName,
            vendorIdHex = usbTablet?.let { "0x%04X".format(it.vendorId) } ?: "",
            productIdHex = usbTablet?.let { "0x%04X".format(it.productId) } ?: "",
            allInputNames = detectedNames
        )
    }

    fun updateSettings(transform: (TabletSettings) -> TabletSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        saveSettings(updated)
    }

    fun effectiveBrand(): TabletBrand {
        val cfg = _settings.value
        return if (cfg.selectedBrand == TabletBrand.AUTO) {
            _detectedInfo.value.detectedBrand
        } else {
            cfg.selectedBrand
        }
    }

    private fun identifyUsbBrand(device: UsbDevice): TabletBrand? {
        val vid = device.vendorId
        val fullName = "${device.manufacturerName.orEmpty()} ${device.productName.orEmpty()}".lowercase()
        if (vid == 0x256C) {
            return if (fullName.contains("gaomon")) TabletBrand.GAOMON else TabletBrand.HUION
        }
        return TabletBrand.entries.firstOrNull { vid in it.vendorIds }
            ?: identifyBrandByName(fullName)
    }

    private fun identifyBrandByName(name: String): TabletBrand? {
        val lower = name.lowercase()
        return when {
            lower.contains("wacom") -> TabletBrand.WACOM
            lower.contains("huion") -> TabletBrand.HUION
            lower.contains("xp-pen") || lower.contains("xppen") || lower.contains("hanvon ugee") -> TabletBrand.XP_PEN
            lower.contains("gaomon") -> TabletBrand.GAOMON
            lower.contains("veikk") -> TabletBrand.VEIKK
            lower.contains("ugee") || lower.contains("parblo") || lower.contains("bosto") || lower.contains("xencelabs") -> TabletBrand.UGEE_GENERIC
            else -> null
        }
    }

    private fun isLikelyHidTablet(device: UsbDevice): Boolean {
        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            if (intf.interfaceClass == UsbConstants.USB_CLASS_HID) {
                val name = "${device.manufacturerName.orEmpty()} ${device.productName.orEmpty()}".lowercase()
                if (name.contains("pen") || name.contains("tablet") || name.contains("pad") || name.contains("digitizer")) {
                    return true
                }
            }
        }
        return false
    }

    private fun loadSettings(): TabletSettings {
        return TabletSettings(
            selectedBrand = runCatching {
                TabletBrand.valueOf(prefs.getString("brand", TabletBrand.AUTO.name)!!)
            }.getOrDefault(TabletBrand.AUTO),
            inputFilterMode = runCatching {
                InputFilterMode.valueOf(prefs.getString("input_filter", InputFilterMode.AUTO.name)!!)
            }.getOrDefault(InputFilterMode.AUTO),
            pressureCurve = runCatching {
                PressureCurve.valueOf(prefs.getString("pressure_curve", PressureCurve.NORMAL.name)!!)
            }.getOrDefault(PressureCurve.NORMAL),
            baseStrokeWidthDp = prefs.getFloat("stroke_width_dp", 8f),
            showHoverCursor = prefs.getBoolean("show_hover_cursor", true),
            leftHandedFlip = prefs.getBoolean("left_handed_flip", false),
            primaryButtonAction = runCatching {
                StylusButtonAction.valueOf(prefs.getString("btn_primary", StylusButtonAction.UNDO.name)!!)
            }.getOrDefault(StylusButtonAction.UNDO),
            secondaryButtonAction = runCatching {
                StylusButtonAction.valueOf(prefs.getString("btn_secondary", StylusButtonAction.CLEAR.name)!!)
            }.getOrDefault(StylusButtonAction.CLEAR)
        )
    }

    private fun saveSettings(s: TabletSettings) {
        prefs.edit()
            .putString("brand", s.selectedBrand.name)
            .putString("input_filter", s.inputFilterMode.name)
            .putString("pressure_curve", s.pressureCurve.name)
            .putFloat("stroke_width_dp", s.baseStrokeWidthDp)
            .putBoolean("show_hover_cursor", s.showHoverCursor)
            .putBoolean("left_handed_flip", s.leftHandedFlip)
            .putString("btn_primary", s.primaryButtonAction.name)
            .putString("btn_secondary", s.secondaryButtonAction.name)
            .apply()
    }
}
