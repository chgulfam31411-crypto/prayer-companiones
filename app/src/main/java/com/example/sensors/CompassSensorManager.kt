package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class CompassAccuracy {
  HIGH,
  MEDIUM,
  LOW,
  UNAVAILABLE,
}

data class CompassReading(
  val azimuthDegrees: Float = 0f,
  val pitchDegrees: Float = 0f,
  val rollDegrees: Float = 0f,
  val accuracy: CompassAccuracy = CompassAccuracy.HIGH,
  val isSensorAvailable: Boolean = true,
)

class CompassSensorManager(context: Context) {

  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

  fun observeCompass(): Flow<CompassReading> = callbackFlow {
    val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val hasSensor = rotationSensor != null || (accelSensor != null && magnetSensor != null)
    if (!hasSensor) {
      trySend(CompassReading(azimuthDegrees = 0f, accuracy = CompassAccuracy.UNAVAILABLE, isSensorAvailable = false))
      awaitClose { }
      return@callbackFlow
    }

    val accelValues = FloatArray(3)
    val magnetValues = FloatArray(3)
    var hasAccel = false
    var hasMagnet = false
    var currentAccuracy = CompassAccuracy.HIGH
    var smoothedAzimuth = 0f
    var smoothedPitch = 0f
    var smoothedRoll = 0f
    var initialized = false

    val rotationMatrix = FloatArray(9)
    val orientationAngles = FloatArray(3)

    fun smoothAngle(targetDeg: Float): Float {
      if (!initialized) {
        initialized = true
        smoothedAzimuth = targetDeg
        return targetDeg
      }
      // Circular low-pass interpolation to prevent 359->0 wrap jitter
      val targetRad = Math.toRadians(targetDeg.toDouble())
      val curRad = Math.toRadians(smoothedAzimuth.toDouble())
      val alpha = 0.16
      val sinAvg = (1 - alpha) * sin(curRad) + alpha * sin(targetRad)
      val cosAvg = (1 - alpha) * cos(curRad) + alpha * cos(targetRad)
      var deg = Math.toDegrees(atan2(sinAvg, cosAvg)).toFloat()
      if (deg < 0f) deg += 360f
      smoothedAzimuth = deg
      return deg
    }

    fun smoothTilt(targetPitch: Float, targetRoll: Float): Pair<Float, Float> {
      val alpha = 0.18f
      smoothedPitch += alpha * (targetPitch - smoothedPitch)
      smoothedRoll += alpha * (targetRoll - smoothedRoll)
      return smoothedPitch to smoothedRoll
    }

    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
          Sensor.TYPE_ROTATION_VECTOR -> {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            var azimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
            if (azimuth < 0f) azimuth += 360f
            val pitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
            val roll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
            val (sp, sr) = smoothTilt(pitch, roll)
            trySend(
              CompassReading(
                azimuthDegrees = smoothAngle(azimuth),
                pitchDegrees = sp,
                rollDegrees = sr,
                accuracy = currentAccuracy,
                isSensorAvailable = true,
              ),
            )
          }
          Sensor.TYPE_ACCELEROMETER -> {
            System.arraycopy(event.values, 0, accelValues, 0, 3)
            hasAccel = true
          }
          Sensor.TYPE_MAGNETIC_FIELD -> {
            System.arraycopy(event.values, 0, magnetValues, 0, 3)
            hasMagnet = true
          }
        }

        if (rotationSensor == null && hasAccel && hasMagnet) {
          if (SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magnetValues)) {
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            var azimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
            if (azimuth < 0f) azimuth += 360f
            val pitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
            val roll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
            val (sp, sr) = smoothTilt(pitch, roll)
            trySend(
              CompassReading(
                azimuthDegrees = smoothAngle(azimuth),
                pitchDegrees = sp,
                rollDegrees = sr,
                accuracy = currentAccuracy,
                isSensorAvailable = true,
              ),
            )
          }
        }
      }

      override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
          currentAccuracy = when (accuracy) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MEDIUM
            else -> CompassAccuracy.LOW
          }
        }
      }
    }

    if (rotationSensor != null) {
      sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
    } else {
      sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
      sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_UI)
    }

    awaitClose {
      sensorManager.unregisterListener(listener)
    }
  }
}
