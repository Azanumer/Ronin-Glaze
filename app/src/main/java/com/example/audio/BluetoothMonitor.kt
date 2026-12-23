package com.example.audio

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.BluetoothSnapshot
import com.example.model.PairedDeviceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BluetoothMonitor(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _snapshot = MutableStateFlow(BluetoothSnapshot())
    val snapshot: StateFlow<BluetoothSnapshot> = _snapshot.asStateFlow()

    private var preferredAddress: String? = null
    private var receiverRegistered = false
    private val activeAclAddresses = mutableSetOf<String>()

    private val btReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
            when (action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    device?.address?.let { activeAclAddresses.add(it) }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    device?.address?.let { activeAclAddresses.remove(it) }
                }
            }
            refresh()
        }
    }

    fun start() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
                addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            }
            try {
                ContextCompat.registerReceiver(
                    context,
                    btReceiver,
                    filter,
                    ContextCompat.RECEIVER_EXPORTED
                )
                receiverRegistered = true
            } catch (_: SecurityException) {
                receiverRegistered = false
            }
        }
        refresh()
    }

    fun stop() {
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(btReceiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
            receiverRegistered = false
        }
    }

    fun setPreferredDeviceAddress(address: String?) {
        preferredAddress = address
        refresh()
    }

    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun refresh() {
        val adapter = bluetoothAdapter
        val (routeLabel, btAudioActive, scoActive) = detectAudioRoute()

        if (adapter == null) {
            _snapshot.value = BluetoothSnapshot(
                isSupported = false,
                isEnabled = false,
                hasPermission = hasBluetoothPermission(),
                audioRouteLabel = routeLabel,
                isBluetoothAudioActive = btAudioActive,
                isCallScoActive = scoActive
            )
            return
        }

        val permitted = hasBluetoothPermission()
        val enabled = try {
            adapter.isEnabled
        } catch (_: SecurityException) {
            false
        }

        if (!permitted) {
            _snapshot.value = BluetoothSnapshot(
                isSupported = true,
                isEnabled = enabled,
                hasPermission = false,
                pairedDevices = emptyList(),
                activeDevice = null,
                audioRouteLabel = routeLabel,
                isBluetoothAudioActive = btAudioActive,
                isCallScoActive = scoActive
            )
            return
        }

        val bonded = try {
            adapter.bondedDevices?.toList().orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }

        val a2dpConnected = try {
            adapter.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED
        } catch (_: SecurityException) {
            false
        }

        val headsetConnected = try {
            adapter.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothProfile.STATE_CONNECTED
        } catch (_: SecurityException) {
            false
        }

        val devices = bonded.map { dev ->
            val safeName = try {
                dev.name?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
            } catch (_: SecurityException) {
                "Bluetooth Audio"
            }
            val addr = dev.address ?: ""
            val lower = safeName.lowercase()
            val isLikelyGlaze = lower.contains("ronin") ||
                lower.contains("glaze") ||
                lower.contains("7145") ||
                lower.contains("r-7145")

            val connected = isDeviceConnected(dev) || activeAclAddresses.contains(addr)
            val battery = readBatteryLevelSafely(dev)

            PairedDeviceInfo(
                address = addr,
                name = safeName,
                isConnected = connected,
                isAudioConnected = connected && (a2dpConnected || headsetConnected || btAudioActive),
                batteryLevel = battery,
                isLikelyGlaze = isLikelyGlaze
            )
        }.sortedWith(
            compareByDescending<PairedDeviceInfo> { it.isConnected }
                .thenByDescending { it.isLikelyGlaze }
                .thenBy { it.name.lowercase() }
        )

        val activeDevice = devices.firstOrNull { !preferredAddress.isNullOrBlank() && it.address == preferredAddress }
            ?: devices.firstOrNull { it.isConnected && it.isLikelyGlaze }
            ?: devices.firstOrNull { it.isConnected }
            ?: devices.firstOrNull { it.isLikelyGlaze }

        _snapshot.value = BluetoothSnapshot(
            isSupported = true,
            isEnabled = enabled,
            hasPermission = true,
            pairedDevices = devices,
            activeDevice = activeDevice,
            audioRouteLabel = routeLabel,
            isBluetoothAudioActive = btAudioActive,
            isCallScoActive = scoActive
        )
    }

    private fun isDeviceConnected(device: BluetoothDevice): Boolean {
        return try {
            val method = device.javaClass.getMethod("isConnected")
            (method.invoke(device) as? Boolean) == true
        } catch (_: Exception) {
            false
        }
    }

    private fun readBatteryLevelSafely(device: BluetoothDevice): Int? {
        return try {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val level = method.invoke(device) as? Int
            if (level != null && level in 0..100) level else null
        } catch (_: Exception) {
            null
        }
    }

    private fun detectAudioRoute(): Triple<String, Boolean, Boolean> {
        val manager = audioManager ?: return Triple("Phone Speaker", false, false)
        val outputs = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        var btA2dp: String? = null
        var btSco: String? = null
        var wired = false

        for (info in outputs) {
            when (info.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> {
                    btA2dp = info.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
                }
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> {
                    btSco = info.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Call"
                }
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_USB_HEADSET -> {
                    wired = true
                }
            }
        }

        return when {
            btA2dp != null -> Triple("$btA2dp (A2DP)", true, btSco != null)
            btSco != null -> Triple("$btSco (HFP Call)", true, true)
            wired -> Triple("Wired Headset", false, false)
            else -> Triple("Phone Speaker", false, false)
        }
    }
}
