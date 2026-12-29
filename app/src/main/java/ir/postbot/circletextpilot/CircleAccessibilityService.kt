package ir.postbot.circletextpilot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

class CircleAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var selectedAll = false
    private var copyClicked = false
    private var scanCount = 0

    override fun onServiceConnected() { super.onServiceConnected(); instance = this }
    override fun onDestroy() {
        if (instance === this) instance = null
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    fun startOnePhotoTest() {
        if (running) return
        running = true
        selectedAll = false
        copyClicked = false
        scanCount = 0
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val x = metrics.widthPixels / 2f
        val y = metrics.heightPixels - (metrics.density * 12f)
        dispatchLongPress(x, y, 1050L) {
            handler.postDelayed({
                dispatchTap(metrics.widthPixels * 0.50f, metrics.heightPixels * 0.46f) {
                    handler.postDelayed({ scanForActions() }, 500)
                }
            }, 1700)
        }
    }

    private fun dispatchLongPress(x: Float, y: Float, duration: Long, done: () -> Unit) {
        val path = Path().apply { moveTo(x, y) }
        val accepted = dispatchGesture(GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, duration)).build(),
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) { done() }
                override fun onCancelled(gestureDescription: GestureDescription?) { fail("لمس طولانی لغو شد") }
            }, handler)
        if (!accepted) fail("اندروید لمس طولانی را نپذیرفت")
    }

    private fun dispatchTap(x: Float, y: Float, done: () -> Unit) {
        val path = Path().apply { moveTo(x, y) }
        val accepted = dispatchGesture(GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 90)).build(),
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) { done() }
                override fun onCancelled(gestureDescription: GestureDescription?) { fail("لمس روی عکس لغو شد") }
            }, handler)
        if (!accepted) fail("اندروید لمس روی عکس را نپذیرفت")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { if (running) scanForActions() }
    override fun onInterrupt() { fail("سرویس Accessibility متوقف شد") }

    private fun scanForActions() {
        if (!running || copyClicked) return
        scanCount++
        val root = rootInActiveWindow
        if (root != null) {
            val nodes = mutableListOf<AccessibilityNodeInfo>()
            collectNodes(root, nodes, 0)
            if (!selectedAll) {
                val select = nodes.firstOrNull { isSelectAll(labelOf(it)) }
                if (select != null && clickNodeOrParent(select)) {
                    selectedAll = true
                    handler.postDelayed({ scanForActions() }, 450)
                    return
                }
            }
            if (selectedAll) {
                val copy = nodes.firstOrNull { isCopy(labelOf(it)) }
                if (copy != null && clickNodeOrParent(copy)) {
                    copyClicked = true
                    handler.postDelayed({ returnToAppForClipboard() }, 650)
                    return
                }
            }
        }
        if (scanCount < 24) handler.postDelayed({ scanForActions() }, 500)
        else fail("گزینه‌های Select All / Copy پیدا نشدند؛ ممکن است رابط Circle to Search برای Accessibility قابل مشاهده نباشد.")
    }

    private fun collectNodes(node: AccessibilityNodeInfo, out: MutableList<AccessibilityNodeInfo>, depth: Int) {
        if (depth > 18 || out.size > 500) return
        out.add(node)
        for (i in 0 until node.childCount) node.getChild(i)?.let { collectNodes(it, out, depth + 1) }
    }

    private fun labelOf(node: AccessibilityNodeInfo): String =
        listOfNotNull(node.text?.toString(), node.contentDescription?.toString()).joinToString(" ").trim().lowercase(Locale.ROOT)

    private fun isSelectAll(s: String) =
        s == "select all" || s.contains("select all") || s.contains("انتخاب همه") || s.contains("همه را انتخاب")

    private fun isCopy(s: String) =
        s == "copy" || s.contains("copy text") || s == "کپی" || s.contains("کپی متن")

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        repeat(5) {
            if (current == null) return false
            if (current!!.isClickable && current!!.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            current = current!!.parent
        }
        return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun returnToAppForClipboard() {
        running = false
        startActivity(Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_CAPTURE
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        })
    }

    private fun fail(message: String) {
        running = false
        getSharedPreferences("pilot", MODE_PRIVATE).edit().putString("last_error", message).apply()
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("automation_error", message)
        })
    }

    companion object {
        @Volatile var instance: CircleAccessibilityService? = null
            private set
    }
}
