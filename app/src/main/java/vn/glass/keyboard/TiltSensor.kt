package vn.glass.keyboard

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs

/**
 * Đọc độ nghiêng máy (cảm biến trọng lực, không có thì gia tốc kế) để vệt sáng trên kính
 * dịch chuyển như ánh sáng thật. Chỉ chạy khi bàn phím đang hiện; không cần quyền gì.
 */
class TiltSensor(private val ctx: Context, private val onTilt: (x: Float, y: Float) -> Unit) : SensorEventListener {
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val sensor: Sensor? = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var running = false
    private var x = 0f; private var y = 0f
    private var first = true

    val available get() = sensor != null

    private var rotation = 0

    fun start() {
        if (running || sensor == null) return
        first = true
        @Suppress("DEPRECATION")
        rotation = (ctx.getSystemService(Context.WINDOW_SERVICE) as? android.view.WindowManager)?.defaultDisplay?.rotation ?: 0
        running = sm!!.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        if (!running) return
        sm?.unregisterListener(this)
        running = false
    }

    override fun onSensorChanged(e: SensorEvent) {
        val g = SensorManager.GRAVITY_EARTH
        // đổi trục máy sang trục màn hình theo chiều xoay
        val (ax, ay) = when (rotation) {
            android.view.Surface.ROTATION_90 -> e.values[1] to e.values[0]
            android.view.Surface.ROTATION_180 -> e.values[0] to -e.values[1]
            android.view.Surface.ROTATION_270 -> -e.values[1] to -e.values[0]
            else -> -e.values[0] to e.values[1]
        }
        val rx = (ax / g).coerceIn(-1f, 1f)   // nghiêng trái/phải
        val ry = (ay / g).coerceIn(-1f, 1f)   // dựng đứng (1) ↔ nằm phẳng (0)
        if (first) { x = rx; y = ry; first = false; onTilt(x, y); return }
        // lọc thông thấp cho mượt, bỏ qua rung tay nhỏ
        val nx = x + (rx - x) * .12f; val ny = y + (ry - y) * .12f
        if (abs(nx - x) + abs(ny - y) < .002f) return
        x = nx; y = ny
        onTilt(x, y)
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
