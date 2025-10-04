package com.example.densose1

// MainActivity.kt

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {

    // Bluetooth有効化を要求するためのランチャー
    private val requestEnableBluetooth = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { /* 結果の処理 */ }

    // 権限を要求するためのランチャー
    private val requestMultiplePermissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        // 権限が許可されたかどうかの処理
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 必要な権限を要求
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            requestMultiplePermissions.launch(arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            ))
        } else {
            requestMultiplePermissions.launch(arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            ))
        }

        setContent {
            // ViewModelのインスタンスを作成
            val viewModel: BluetoothViewModel = viewModel(
                factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return BluetoothViewModel(applicationContext) as T
                    }
                }
            )
            BluetoothApp(viewModel, onBluetoothEnableRequest = {
                requestEnableBluetooth.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            })
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun BluetoothApp(viewModel: BluetoothViewModel, onBluetoothEnableRequest: () -> Unit) {
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val receivedData by viewModel.receivedData.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager
        if (bluetoothManager.adapter?.isEnabled == false) {
            onBluetoothEnableRequest()
        }
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text("ステータス: $connectionStatus", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.SpaceAround, modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { viewModel.getPairedDevices() }) {
                Text("ペアリング済み端末の検索")
            }
            Button(onClick = { viewModel.closeConnection() }) {
                Text("切断")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("デバイスリスト:")
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(pairedDevices) { device ->
                DeviceListItem(device, onClick = {
                    viewModel.connectToDevice(device)
                })
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("受信データ:", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = receivedData,
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }
}

@SuppressLint("MissingPermission")
@Composable
fun DeviceListItem(device: BluetoothDevice, onClick: () -> Unit) {
    Card(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp)
        .clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = device.name ?: "Unknown Device")
            Text(text = device.address, style = MaterialTheme.typography.bodySmall)
        }
    }
}