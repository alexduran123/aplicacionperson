package com.example.smartwatchapp

import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

class WearDataListenerService : WearableListenerService() {

    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path == "/sensor_data") {
            val jsonString = String(messageEvent.data)
            try {
                val json = JSONObject(jsonString)
                val heartRate = json.getDouble("heart_rate").toFloat()
                val accel = json.getJSONObject("accel")
                val gyro = json.getJSONObject("gyro")
                val timestamp = json.getLong("timestamp")

                val entidad = SensorDataEntity(
                    heartRate = heartRate,
                    accelX = accel.getDouble("x").toFloat(),
                    accelY = accel.getDouble("y").toFloat(),
                    accelZ = accel.getDouble("z").toFloat(),
                    gyroX = gyro.getDouble("x").toFloat(),
                    gyroY = gyro.getDouble("y").toFloat(),
                    gyroZ = gyro.getDouble("z").toFloat(),
                    timestamp = timestamp
                )

                // Insertar los datos en segundo plano usando Room de manera persistente
                val db = AppDatabase.getDatabase(applicationContext)
                scope.launch {
                    db.sensorDao().insertReading(entidad)
                    Log.d("Celular", "Datos guardados en SQLite con éxito")
                }

            } catch (e: Exception) {
                Log.e("Celular", "Error procesando JSON", e)
            }
        }
    }
}