package ir.postbot.circletextpilot

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.json.JSONArray

class MainActivity : ComponentActivity() {
    private lateinit var image: ImageView
    private lateinit var status: TextView
    private lateinit var count: TextView
    private val prefs by lazy { getSharedPreferences("pilot", MODE_PRIVATE) }
    private val uris = mutableListOf<Uri>()
    private val texts = mutableListOf<String>()
    private var index = 0
    private var handlingCapture = false

    private val picker = registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(100)) { selected ->
        if (selected.isNotEmpty()) {
            uris.clear()
            uris.addAll(selected)
            selected.forEach { runCatching { contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
            index = 0
            texts.clear()
            saveState()
            showCurrent()
            status.text = "${uris.size} عکس انتخاب شد. برای آزمایش آماده‌ایم."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restoreState()
        buildUi()
        showCurrent()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (intent?.action == ACTION_CAPTURE) captureClipboardAndAdvance()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(0xFFF4F6F8.toInt())
        }
        root.addView(TextView(this).apply {
            text = "آزمایش استخراج متن با Circle to Search"
            textSize = 20f
            setTextColor(0xFF17212B.toInt())
            gravity = Gravity.CENTER
        })
        status = TextView(this).apply { text = "ابتدا چند عکس انتخاب کن."; textSize = 14f; setPadding(4, 12, 4, 12) }
        root.addView(status)
        image = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(0xFFE1E5E9.toInt())
            contentDescription = "پیش‌نمایش برچسب پستی"
        }
        root.addView(image, LinearLayout.LayoutParams(-1, 0, 1f))
        count = TextView(this).apply { textSize = 14f; setPadding(2, 8, 2, 8) }
        root.addView(count)

        addButton(root, "انتخاب چند عکس") { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        addButton(root, "استخراج متن همه عکس‌ها (OCR آفلاین)") { runOfflineOcr() }
        addButton(root, "فعال‌سازی دسترسی Accessibility") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            Toast.makeText(this, "Circle Text Pilot automation را روشن کن.", Toast.LENGTH_LONG).show()
        }
        addButton(root, "آزمایش روی عکس فعلی") {
            if (uris.isEmpty()) toast("اول عکس انتخاب کن")
            else if (CircleAccessibilityService.instance == null) toast("ابتدا سرویس Accessibility را فعال کن")
            else {
                prefs.edit().putBoolean(KEY_AUTO, false).putInt(KEY_INDEX, index).apply()
                CircleAccessibilityService.instance?.startOnePhotoTest()
                status.text = "در حال تلاش برای بازکردن Circle to Search..."
            }
        }
        addButton(root, "شروع صف خودکار (آزمایشی)") {
            if (uris.isEmpty()) toast("اول عکس انتخاب کن")
            else if (CircleAccessibilityService.instance == null) toast("ابتدا سرویس Accessibility را فعال کن")
            else {
                prefs.edit().putBoolean(KEY_AUTO, true).putInt(KEY_INDEX, index).apply()
                CircleAccessibilityService.instance?.startOnePhotoTest()
                status.text = "صف شروع شد."
            }
        }
        addButton(root, "ذخیره متن‌ها به‌صورت TXT") { exportTxt() }
        addButton(root, "نمایش متن‌های ثبت‌شده") {
            AlertDialog.Builder(this).setTitle("متن‌های ثبت‌شده")
                .setMessage(if (texts.isEmpty()) "هنوز متنی ثبت نشده." else texts.mapIndexed { i, t -> "--- مرسوله ${i + 1} ---\n$t" }.joinToString("\n\n"))
                .setPositiveButton("بستن", null).show()
        }
        root.addView(TextView(this).apply { textSize = 12f; setPadding(2, 6, 2, 6); text = "متن‌ها فقط روی همین گوشی ذخیره می‌شوند." })
        setContentView(root)
    }

    private fun runOfflineOcr() {
        if (uris.isEmpty()) {
            toast("ابتدا عکس‌ها را انتخاب کن")
            return
        }
        status.text = "آماده‌سازی موتور OCR آفلاین..."
        lifecycleScope.launch {
            val processor = OcrBatchProcessor(this@MainActivity)
            texts.clear()
            repeat(uris.size) { texts.add("") }
            saveState()
            for (i in uris.indices) {
                index = i
                showCurrent()
                status.text = "در حال خواندن عکس ${i + 1} از ${uris.size}..."
                try {
                    texts[i] = processor.recognize(uris[i])
                    if (texts[i].isBlank()) texts[i] = "[متنی تشخیص داده نشد]"
                } catch (e: Exception) {
                    texts[i] = "[خطا در OCR: ${e.message ?: "نامشخص"}]"
                }
                saveState()
                count.text = "پیشرفت: ${i + 1} از ${uris.size} | متن‌های آماده: ${texts.count { it.isNotBlank() }}"
            }
            status.text = "استخراج آفلاین تمام شد. متن‌ها را بررسی و سپس TXT ذخیره کن."
            showCurrent()
        }
    }

    private fun addButton(root: LinearLayout, label: String, action: () -> Unit) {
        root.addView(Button(this).apply { text = label; isAllCaps = false; setOnClickListener { action() } }, LinearLayout.LayoutParams(-1, -2))
    }

    private fun showCurrent() {
        if (uris.isEmpty()) { image.setImageDrawable(null); count.text = "۰ عکس"; return }
        index = index.coerceIn(0, uris.lastIndex)
        try { image.setImageURI(uris[index]) } catch (_: Exception) { image.setImageDrawable(null) }
        count.text = "عکس ${index + 1} از ${uris.size} | متن ثبت‌شده: ${texts.size}"
    }

    private fun handleIntent(intent: Intent?) {
        val error = intent?.getStringExtra("automation_error")
        if (!error.isNullOrBlank()) status.text = error
    }

    private fun captureClipboardAndAdvance() {
        if (handlingCapture) return
        handlingCapture = true
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip: ClipData? = cm.primaryClip
            val value = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(this)?.toString()?.trim().orEmpty() else ""
            if (value.isNotBlank()) {
                while (texts.size <= index) texts.add("")
                texts[index] = value
                status.text = "متن عکس ${index + 1} دریافت شد."
            } else status.text = "Clipboard متن قابل‌خواندن نداشت."
            val auto = prefs.getBoolean(KEY_AUTO, false)
            if (auto && index < uris.lastIndex) {
                index++
                prefs.edit().putInt(KEY_INDEX, index).apply()
                showCurrent()
                image.postDelayed({ CircleAccessibilityService.instance?.startOnePhotoTest() }, 1200)
            } else {
                prefs.edit().putBoolean(KEY_AUTO, false).apply()
                showCurrent()
                if (auto) status.text = "صف تمام شد. ${texts.count { it.isNotBlank() }} متن ثبت شد."
            }
            saveState()
        } finally {
            handlingCapture = false
            intent?.action = null
        }
    }

    private fun exportTxt() {
        val body = texts.mapIndexedNotNull { i, t -> if (t.isBlank()) null else "========== مرسوله ${i + 1} ==========\n$t" }.joinToString("\n\n")
        if (body.isBlank()) { toast("هنوز متنی برای ذخیره وجود ندارد"); return }
        pendingExport = body
        createFile.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, "parcel_ocr_texts.txt")
        })
    }

    private var pendingExport = ""
    private val createFile = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) result.data?.data?.let { uri ->
            try {
                contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(pendingExport) }
                toast("فایل TXT ذخیره شد")
            } catch (e: Exception) { toast("خطا در ذخیره فایل: ${e.message}") }
        }
    }

    private fun restoreState() {
        index = prefs.getInt(KEY_INDEX, 0)
        val a = JSONArray(prefs.getString(KEY_URIS, "[]") ?: "[]")
        for (i in 0 until a.length()) runCatching { uris.add(Uri.parse(a.getString(i))) }
        val saved = JSONArray(prefs.getString(KEY_TEXTS, "[]") ?: "[]")
        for (i in 0 until saved.length()) texts.add(saved.optString(i, ""))
    }

    private fun saveState() {
        val u = JSONArray(); uris.forEach { u.put(it.toString()) }
        val t = JSONArray(); texts.forEach { t.put(it) }
        prefs.edit().putString(KEY_URIS, u.toString()).putString(KEY_TEXTS, t.toString()).putInt(KEY_INDEX, index).apply()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    companion object {
        const val ACTION_CAPTURE = "ir.postbot.circletextpilot.CAPTURE_CLIPBOARD"
        const val KEY_AUTO = "auto"
        const val KEY_INDEX = "index"
        const val KEY_URIS = "uris"
        const val KEY_TEXTS = "texts"
    }
}
