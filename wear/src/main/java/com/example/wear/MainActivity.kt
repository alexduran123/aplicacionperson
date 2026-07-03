package com.example.smartwatchapp

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Text
import com.google.android.gms.wearable.Wearable
import org.json.JSONObject

class MainActivity : ComponentActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var heartRateSensor: Sensor? = null
    private var accelerometer: Sensor? = null
    private var gyroscope: Sensor? = null

    // Variables de estado dinámicas para que la pantalla del reloj se actualice sola
    private var uiHeartRate by mutableStateOf(0f)
    private var uiAccelX by mutableStateOf(0f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager

        heartRateSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE)
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        // Esta es la interfaz visual para que el reloj no se quede en negro
        setContent {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "Sensor de Ritmo cardíaco")
                    Text(text = "${uiHeartRate.toInt()} BPM", modifier = Modifier.padding(bottom = 8.dp))
                    Text(text = "Transmitiendo datos...")
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        heartRateSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        gyroscope?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        var accelY = 0f
        var accelZ = 0f
        var gyroX = 0f
        var gyroY = 0f
        var gyroZ = 0f

        when (event.sensor.type) {
            Sensor.TYPE_HEART_RATE -> {
                uiHeartRate = event.values[0]
            }
            Sensor.TYPE_ACCELEROMETER -> {
                uiAccelX = event.values[0]
                accelY = event.values[1]
                accelZ = event.values[2]
            }
            Sensor.TYPE_GYROSCOPE -> {
                gyroX = event.values[0]
                gyroY = event.values[1]
                gyroZ = event.values[2]
            }
        }
        enviarDatosAlCelular(uiHeartRate, uiAccelX, accelY, accelZ, gyroX, gyroY, gyroZ)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun enviarDatosAlCelular(hr: Float, ax: Float, ay: Float, az: Float, gx: Float, gy: Float, gz: Float) {
        val datosJson = JSONObject().apply {
            put("heart_rate", hr)
            put("accel", JSONObject().apply { put("x", ax); put("y", ay); put("z", az) })
            put("gyro", JSONObject().apply { put("x", gx); put("y", gy); put("z", gz) })
            put("timestamp", System.currentTimeMillis())
        }

        val bytesPayload = datosJson.toString().toByteArray()

        Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { nodos ->
            for (nodo in nodos) {
                Wearable.getMessageClient(this).sendMessage(nodo.id, "/sensor_data", bytesPayload)
                    .addOnSuccessListener { Log.d("WearOS", "Datos enviados exitosamente") }
            }
        }
    }
}