package org.example.kfdr.platform

import android.app.Application
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import org.example.kfdr.model.Location
import org.example.kfdr.geo.normalizeDeg

/**
 * Azimuth from the rotation-vector sensor, remapped for the current display rotation, corrected
 * from magnetic to true north with the offline World Magnetic Model in [GeomagneticField].
 */
class AndroidHeadingProvider(private val app: Application) : HeadingProvider {
    private val sensors = app.getSystemService(SensorManager::class.java)
    private val rotationSensor: Sensor? = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    override fun isAvailable() = rotationSensor != null

    override fun trueHeadings(position: StateFlow<Location?>): Flow<Double> = callbackFlow {
        val sensor = rotationSensor ?: run { close(); return@callbackFlow }
        val display = app.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        val rotation = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var declinationFor: Location? = null
        var declination = 0f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotation, event.values)
                val (x, y) = when (display?.rotation) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                SensorManager.remapCoordinateSystem(rotation, x, y, remapped)
                SensorManager.getOrientation(remapped, orientation)
                val magnetic = Math.toDegrees(orientation[0].toDouble())

                val here = position.value
                if (here != null && here != declinationFor) {
                    declinationFor = here
                    declination = GeomagneticField(
                        here.lat.toFloat(), here.lon.toFloat(), 0f, System.currentTimeMillis(),
                    ).declination
                }
                trySend(normalizeDeg(magnetic + declination))
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensors.unregisterListener(listener) }
    }
}
