package fr.celestia.freebudsbattery

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Build
import java.io.IOException
import java.util.UUID

data class BatteryLevels(val left: Int, val right: Int, val case: Int)

object HuaweiBatteryReader {
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val query = byteArrayOf(
        0x5A, 0x00, 0x09, 0x00, 0x01, 0x08,
        0x01, 0x00, 0x02, 0x00, 0x03, 0x00, 0xFB.toByte(), 0xB9.toByte()
    )

    @Suppress("MissingPermission")
    fun read(context: Context): BatteryLevels {
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: throw IOException("Bluetooth indisponible sur ce téléphone.")
        if (!adapter.isEnabled) throw IOException("Active le Bluetooth.")
        val device: BluetoothDevice = adapter.bondedDevices.firstOrNull {
            it.name.equals("HUAWEI FreeBuds SE 2", ignoreCase = true)
        } ?: throw IOException("FreeBuds SE 2 introuvables. Vérifie qu'ils sont appairés au téléphone.")

        var socket: BluetoothSocket? = null
        try {
            socket = device.createRfcommSocketToServiceRecord(sppUuid)
            socket.connect()
            socket.outputStream.write(query)
            socket.outputStream.flush()

            val input = socket.inputStream
            val buffer = ArrayList<Byte>()
            val deadline = System.currentTimeMillis() + 6000L
            while (System.currentTimeMillis() < deadline) {
                val available = input.available()
                if (available > 0) {
                    val chunk = ByteArray(minOf(available, 512))
                    val count = input.read(chunk)
                    for (i in 0 until count) buffer.add(chunk[i])
                    val result = parseBatteryFrames(buffer)
                    if (result != null) {
                        context.getSharedPreferences("battery_data", Context.MODE_PRIVATE).edit()
                            .putInt("left", result.left)
                            .putInt("right", result.right)
                            .putInt("case", result.case)
                            .putLong("updated_at", System.currentTimeMillis())
                            .apply()
                        return result
                    }
                } else {
                    Thread.sleep(40)
                }
            }
            throw IOException("Les écouteurs n'ont pas répondu. Ferme complètement Huawei AI Life puis réessaie.")
        } finally {
            try { socket?.close() } catch (_: IOException) { }
        }
    }

    private fun parseBatteryFrames(buffer: ArrayList<Byte>): BatteryLevels? {
        while (true) {
            val start = buffer.indexOf(0x5A.toByte())
            if (start < 0) {
                buffer.clear()
                return null
            }
            if (start > 0) repeat(start) { buffer.removeAt(0) }
            if (buffer.size < 5) return null
            val length = ((buffer[1].toInt() and 0xFF) shl 8) or (buffer[2].toInt() and 0xFF)
            val total = 3 + length + 2
            if (length < 3 || total > 128) {
                buffer.removeAt(0)
                continue
            }
            if (buffer.size < total) return null
            val frame = ByteArray(total) { buffer[it] }
            repeat(total) { buffer.removeAt(0) }
            if (frame[3].toInt() != 0) continue
            val expected = ((frame[total - 2].toInt() and 0xFF) shl 8) or
                (frame[total - 1].toInt() and 0xFF)
            if (crc16(frame, total - 2) != expected) continue
            val service = frame[4].toInt() and 0xFF
            val command = frame[5].toInt() and 0xFF
            if (service != 1 || (command != 8 && command != 0x27)) continue

            var index = 6
            val end = total - 2
            while (index + 2 <= end) {
                val tag = frame[index].toInt() and 0xFF
                val size = frame[index + 1].toInt() and 0xFF
                index += 2
                if (index + size > end) break
                if (tag == 2 && size == 3) {
                    val left = frame[index].toInt() and 0xFF
                    val right = frame[index + 1].toInt() and 0xFF
                    val case = frame[index + 2].toInt() and 0xFF
                    if (left <= 100 && right <= 100 && case <= 100) {
                        return BatteryLevels(left, right, case)
                    }
                }
                index += size
            }
        }
    }

    private fun crc16(data: ByteArray, length: Int): Int {
        var crc = 0
        for (i in 0 until length) {
            crc = crc xor ((data[i].toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) (crc shl 1) xor 0x1021 else crc shl 1
                crc = crc and 0xFFFF
            }
        }
        return crc
    }
}
