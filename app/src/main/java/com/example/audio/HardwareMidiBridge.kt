package com.example.audio

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper

/**
 * Listens for connected USB/Bluetooth MIDI keyboards via Android [MidiManager]
 * (API 23+, zero runtime permissions required) and forwards Note On/Off and
 * Sustain Pedal (CC 64) events to the app's synth engine.
 */
class HardwareMidiBridge(
    private val context: Context,
    private val onNoteOn: (note: Int, velocity: Float) -> Unit,
    private val onNoteOff: (note: Int) -> Unit,
    private val onSustain: (down: Boolean) -> Unit,
    private val onDeviceNameChanged: (String?) -> Unit
) {
    private val midiManager: MidiManager? =
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)) {
            context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
        } else {
            null
        }

    private val handler = Handler(Looper.getMainLooper())
    private val openDevices = mutableListOf<MidiDevice>()
    private val openPorts = mutableListOf<MidiOutputPort>()
    private var deviceCallback: MidiManager.DeviceCallback? = null

    private val receiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            var i = offset
            val end = offset + count
            while (i < end) {
                val status = msg[i].toInt() and 0xFF
                val cmd = status and 0xF0
                if (cmd == 0x90 && i + 2 < end) {
                    val note = msg[i + 1].toInt() and 0x7F
                    val vel = msg[i + 2].toInt() and 0x7F
                    if (vel > 0) onNoteOn(note, vel / 127f) else onNoteOff(note)
                    i += 3
                } else if (cmd == 0x80 && i + 2 < end) {
                    val note = msg[i + 1].toInt() and 0x7F
                    onNoteOff(note)
                    i += 3
                } else if (cmd == 0xB0 && i + 2 < end) {
                    val cc = msg[i + 1].toInt() and 0x7F
                    val value = msg[i + 2].toInt() and 0x7F
                    if (cc == 64) onSustain(value >= 64)
                    i += 3
                } else {
                    i += 1
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    fun start() {
        val manager = midiManager ?: return
        try {
            manager.devices?.forEach { info -> tryOpenDevice(info) }
            val cb = object : MidiManager.DeviceCallback() {
                override fun onDeviceAdded(device: MidiDeviceInfo) {
                    tryOpenDevice(device)
                }

                override fun onDeviceRemoved(device: MidiDeviceInfo) {
                    val removedId = device.id
                    val iterator = openDevices.iterator()
                    while (iterator.hasNext()) {
                        val d = iterator.next()
                        if (d.info.id == removedId) {
                            try { d.close() } catch (_: Throwable) {}
                            iterator.remove()
                        }
                    }
                    notifyCurrentDevice()
                }
            }
            deviceCallback = cb
            manager.registerDeviceCallback(cb, handler)
        } catch (_: Throwable) {
        }
    }

    private fun tryOpenDevice(info: MidiDeviceInfo) {
        if (info.outputPortCount <= 0) return
        val manager = midiManager ?: return
        if (openDevices.any { it.info.id == info.id }) return
        try {
            manager.openDevice(info, { device ->
                if (device == null) return@openDevice
                try {
                    val port = device.openOutputPort(0)
                    if (port != null) {
                        port.connect(receiver)
                        openDevices.add(device)
                        openPorts.add(port)
                        notifyCurrentDevice()
                    } else {
                        device.close()
                    }
                } catch (_: Throwable) {
                    try { device.close() } catch (_: Throwable) {}
                }
            }, handler)
        } catch (_: Throwable) {
        }
    }

    private fun notifyCurrentDevice() {
        val name = openDevices.lastOrNull()?.info?.properties?.getString(MidiDeviceInfo.PROPERTY_NAME)
        onDeviceNameChanged(name)
    }

    fun close() {
        try {
            deviceCallback?.let { midiManager?.unregisterDeviceCallback(it) }
        } catch (_: Throwable) {
        }
        openPorts.forEach { port ->
            try { port.disconnect(receiver); port.close() } catch (_: Throwable) {}
        }
        openDevices.forEach { device ->
            try { device.close() } catch (_: Throwable) {}
        }
        openPorts.clear()
        openDevices.clear()
        deviceCallback = null
    }
}
