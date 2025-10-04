package com.example.densose1


import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.util.*

@SuppressLint("MissingPermission") // 権限チェックは各関数内で行う
class BluetoothViewModel(private val context: Context) : ViewModel() {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private var bluetoothSocket: BluetoothSocket? = null
    private var inputStream: InputStream? = null

    private val _pairedDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val pairedDevices: StateFlow<List<BluetoothDevice>> = _pairedDevices.asStateFlow()

    private val _connectionStatus = MutableStateFlow("未接続")
    val connectionStatus: StateFlow<String> = _connectionStatus.asStateFlow()

    private val _receivedData = MutableStateFlow("")
    val receivedData: StateFlow<String> = _receivedData.asStateFlow()

    // ペアリング済みデバイスのリストを取得
    fun getPairedDevices() {
        // ▼▼▼▼▼ ここから追加 ▼▼▼▼▼
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            _connectionStatus.value = "BLUETOOTH_CONNECT 権限が必要です"
            return
        }
        // ▲▲▲▲▲ ここまで追加 ▲▲▲▲▲
        _pairedDevices.value = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
    }

    // デバイスに接続する
    fun connectToDevice(device: BluetoothDevice) {
        viewModelScope.launch(Dispatchers.IO) {
            // ▼▼▼▼▼ ここから追加 ▼▼▼▼▼
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                _connectionStatus.value = "BLUETOOTH_CONNECT 権限が必要です"
                return@launch
            }
            // ▲▲▲▲▲ ここまで追加 ▲▲▲▲▲
            try {
                _connectionStatus.value = "接続中..."
                bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                bluetoothSocket?.connect()

                inputStream = bluetoothSocket?.inputStream
                _connectionStatus.value = "接続済み: ${device.name}"
                startListeningForData()

            } catch (e: IOException) {
                _connectionStatus.value = "接続失敗: ${e.message}"
                closeConnection()
            }
        }
    }

    private fun startListeningForData() {
        viewModelScope.launch(Dispatchers.IO) {
            val buffer = ByteArray(1024)
            var bytes: Int

            while (true) {
                try {
                    bytes = inputStream?.read(buffer) ?: -1
                    if (bytes != -1) {
                        val receivedString = String(buffer, 0, bytes)
                        withContext(Dispatchers.Main) {
                            _receivedData.value += receivedString
                        }
                    }
                } catch (e: IOException) {
                    _connectionStatus.value = "切断されました"
                    closeConnection()
                    break
                }
            }
        }
    }

    fun closeConnection() {
        try {
            inputStream?.close()
            bluetoothSocket?.close()
            _connectionStatus.value = "未接続"
            _receivedData.value = ""
        } catch (e: IOException) {
            // Error
        }
    }

    override fun onCleared() {
        super.onCleared()
        closeConnection()
    }
}