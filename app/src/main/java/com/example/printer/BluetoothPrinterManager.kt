package com.example.printer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data class Connecting(val deviceName: String) : ConnectionState()
    data class Connected(val deviceName: String, val address: String) : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}

class BluetoothPrinterManager(private val context: Context) {

    // Common SPP UUID for thermal printers
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()

    private var activeSocket: BluetoothSocket? = null

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    val isBluetoothSupported: Boolean
        get() = bluetoothAdapter != null

    val isBluetoothEnabled: Boolean
        get() = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        return try {
            bluetoothAdapter?.bondedDevices?.toList().orEmpty()
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connectToDevice(device: BluetoothDevice): Boolean = withContext(Dispatchers.IO) {
        val deviceName = try { device.name ?: "Printer" } catch (_: SecurityException) { "Printer" }
        _connectionState.value = ConnectionState.Connecting(deviceName)

        disconnectInternal()

        return@withContext try {
            val socket = device.createRfcommSocketToServiceRecord(sppUuid)
            socket.connect()
            activeSocket = socket
            _connectionState.value = ConnectionState.Connected(deviceName, device.address)
            true
        } catch (e: Exception) {
            disconnectInternal()
            _connectionState.value = ConnectionState.Error("Failed to connect: ${e.localizedMessage ?: "Unknown error"}")
            false
        }
    }

    suspend fun printBytes(bytes: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        val socket = activeSocket
        if (socket == null || !socket.isConnected) {
            return@withContext Result.failure(IOException("Printer is not connected"))
        }

        return@withContext try {
            val out: OutputStream = socket.outputStream
            out.write(bytes)
            out.flush()
            Result.success(Unit)
        } catch (e: Exception) {
            _connectionState.value = ConnectionState.Error("Transmission error: ${e.localizedMessage}")
            disconnectInternal()
            Result.failure(e)
        }
    }

    fun disconnect() {
        disconnectInternal()
        _connectionState.value = ConnectionState.Disconnected
    }

    private fun disconnectInternal() {
        try {
            activeSocket?.close()
        } catch (_: Exception) {}
        activeSocket = null
    }
}
