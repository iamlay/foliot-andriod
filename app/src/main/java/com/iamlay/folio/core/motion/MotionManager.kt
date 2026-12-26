package com.iamlay.folio.core.motion

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.setValue
import java.util.UUID
import kotlin.math.abs

object MotionManager : SensorEventListener {
    var tiltX by mutableDoubleStateOf(0.0)
        private set
    var tiltY by mutableDoubleStateOf(0.0)
        private set

    private var sensorManager: SensorManager? = null
    private var rotationSensor: Sensor? = null
    private var gravitySensor: Sensor? = null

    private val activeTokens = mutableSetOf<String>()
    private var isRunning = false
    private var smoothedX = 0.0
    private var smoothedY = 0.0
    private var lastPublishedX = 0.0
    private var lastPublishedY = 0.0
    private var lastEventNanos = 0L

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val mainHandler = Handler(Looper.getMainLooper())

    private const val PUBLISH_THRESHOLD = 0.004
    private const val MIN_INTERVAL_NANOS = 33_000_000L // ~30Hz

    fun init(context: Context) {
        val mgr = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        sensorManager = mgr
        rotationSensor = mgr?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: mgr?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        gravitySensor = mgr?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: mgr?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    @Synchronized
    fun beginUpdates(): String {
        val token = UUID.randomUUID().toString()
        val wasEmpty = activeTokens.isEmpty()
        activeTokens.add(token)
        if (wasEmpty) {
            startEngine()
        }
        return token
    }

    @Synchronized
    fun endUpdates(token: String) {
        if (!activeTokens.remove(token)) return
        if (activeTokens.isNotEmpty()) return
        stopEngine()
    }

    private fun startEngine() {
        val mgr = sensorManager ?: return
        val sensor = rotationSensor ?: gravitySensor ?: return
        if (isRunning) return
        isRunning = true
        smoothedX = 0.0
        smoothedY = 0.0
        lastPublishedX = 0.0
        lastPublishedY = 0.0
        lastEventNanos = 0L
        mgr.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    private fun stopEngine() {
        if (!isRunning) return
        isRunning = false
        sensorManager?.unregisterListener(this)
        smoothedX = 0.0
        smoothedY = 0.0
        lastPublishedX = 0.0
        lastPublishedY = 0.0
        mainHandler.post {
            tiltX = 0.0
            tiltY = 0.0
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!isRunning) return
        if (event.timestamp - lastEventNanos < MIN_INTERVAL_NANOS) return
        lastEventNanos = event.timestamp

        val clampedX: Double
        val clampedY: Double

        when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                // orientationAngles[1] = pitch (-pi/2..pi/2), orientationAngles[2] = roll (-pi..pi)
                val roll = orientationAngles[2].toDouble()
                val pitch = -orientationAngles[1].toDouble()
                clampedX = (roll / 0.55).coerceIn(-1.0, 1.0)
                clampedY = ((pitch - 0.5) / 0.55).coerceIn(-1.0, 1.0)
            }
            else -> {
                val gx = event.values[0].toDouble()
                val gy = event.values[1].toDouble()
                clampedX = (-gx / 5.5).coerceIn(-1.0, 1.0)
                clampedY = ((gy - 5.0) / 5.5).coerceIn(-1.0, 1.0)
            }
        }

        smoothedX = smoothedX * 0.78 + clampedX * 0.22
        smoothedY = smoothedY * 0.78 + clampedY * 0.22

        val nextX = smoothedX
        val nextY = smoothedY
        if (abs(nextX - lastPublishedX) > PUBLISH_THRESHOLD || abs(nextY - lastPublishedY) > PUBLISH_THRESHOLD) {
            lastPublishedX = nextX
            lastPublishedY = nextY
            mainHandler.post {
                if (isRunning) {
                    tiltX = nextX
                    tiltY = nextY
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
