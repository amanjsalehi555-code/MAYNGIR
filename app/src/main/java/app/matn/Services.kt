package app.matn
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.TileService
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import java.io.File

class CaptureService : AccessibilityService() {
    companion object { var me: CaptureService? = null }
    override fun onServiceConnected() { me = this }
    override fun onUnbind(i: Intent?): Boolean { me = null; return super.onUnbind(i) }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun capture() {
        performGlobalAction(if (android.os.Build.VERSION.SDK_INT >= 31) GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE else GLOBAL_ACTION_BACK)
        Handler(Looper.getMainLooper()).postDelayed({
            takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : TakeScreenshotCallback {
                override fun onSuccess(r: ScreenshotResult) {
                    val bmp = Bitmap.wrapHardwareBuffer(r.hardwareBuffer, r.colorSpace) ?: return
                    val f = File(cacheDir, "screen.png")
                    f.outputStream().use { bmp.copy(Bitmap.Config.ARGB_8888, false).compress(Bitmap.CompressFormat.PNG, 100, it) }
                    r.hardwareBuffer.close()
                    startActivity(Intent(this@CaptureService, ScanActivity::class.java).setData(Uri.fromFile(f))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                }
                override fun onFailure(code: Int) { toast("گرفتن تصویر صفحه ممکن نشد") }
            })
        }, 800)
    }
}

class CopyTile : TileService() {
    override fun onClick() {
        CaptureService.me?.capture() ?: toast("اول سرویس متن‌گیر را در دسترسی‌پذیری روشن کنید")
    }
}
