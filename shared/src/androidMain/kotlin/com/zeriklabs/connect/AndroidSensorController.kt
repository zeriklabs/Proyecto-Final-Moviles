package com.zeriklabs.connect

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

class AndroidSensorController(
    context: Context
) : SensorController, SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _sensorData = MutableStateFlow(SensorData())
    override val sensorData: StateFlow<SensorData> = _sensorData.asStateFlow()

    override fun startListening() {
        rotationSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun stopListening() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            val rotationMatrix = FloatArray(9)
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)

            // Re-mapear el sistema de coordenadas de Android al modo Horizontal (Landscape)
            val landscapeMatrix = FloatArray(9)
            SensorManager.remapCoordinateSystem(
                rotationMatrix,
                SensorManager.AXIS_Y,
                SensorManager.AXIS_MINUS_X,
                landscapeMatrix
            )

            val orientation = FloatArray(3)
            SensorManager.getOrientation(landscapeMatrix, orientation)

            // roll (orientation[2]) ahora es la inclinación de dirección izquierda/derecha en Landscape
            val rollDegrees = Math.toDegrees(orientation[2].toDouble()).toFloat()
            val pitchDegrees = Math.toDegrees(orientation[1].toDouble()).toFloat()

            // Negamos rollDegrees para que la inclinación a la izquierda sea negativa (< 0)
            // y a la derecha sea positiva (> 0), alineado con la UI y los comandos del dron/carrito.
            _sensorData.value = SensorData(
                roll = (-rollDegrees * 10).roundToInt() / 10f,
                pitch = (pitchDegrees * 10).roundToInt() / 10f
            )
        } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            // En modo Landscape, el eje X del acelerómetro mide la inclinación de volante (izquierda/derecha).
            // Inclinación a la izquierda (top hacia abajo) produce x < 0, dando roll < 0 (IZQ).
            val roll = (x * 9f).coerceIn(-45f, 45f)
            val pitch = (y * 9f).coerceIn(-45f, 45f)
            _sensorData.value = SensorData(
                roll = (roll * 10).roundToInt() / 10f,
                pitch = (pitch * 10).roundToInt() / 10f
            )
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
