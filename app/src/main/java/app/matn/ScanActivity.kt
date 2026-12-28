package app.matn
import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.*
import kotlin.concurrent.thread

class ScanActivity : Activity() {
    private lateinit var view: PickView
    private lateinit var edit: EditText

    @Suppress("DEPRECATION")
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val uri = intent.data ?: intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) ?: return finish()
        val bmp = try {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val big = maxOf(info.size.width, info.size.height)
                if (big > 2400) d.setTargetSize(info.size.width * 2400 / big, info.size.height * 2400 / big)
            }.copy(Bitmap.Config.ARGB_8888, false)
        } catch (e: Exception) { toast("عکس باز نشد"); return finish() }
        view = PickView(this, bmp)
        edit = EditText(this).apply { hint = "متن"; maxLines = 6 }
        val root = column()
        root.addView(view, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply { text = "برای برش کادر بکشید؛ برای انتخاب، روی خط‌ها بزنید." })
        root.addView(edit, -1, -2)
        root.button("کپی") { copy(edit.text.toString()) }
        root.button("تماس / لینک / ایمیل") { smart() }
        root.button("ذخیره در یادداشت") {
            val s = edit.text.toString()
            if (s.isNotBlank()) { Store.add(this, "notes", s.lineSequence().first().take(40), s); toast("ذخیره شد") }
        }
        setContentView(root)
        view.onTap = { show(view.lines.filter { it.on }.ifEmpty { view.lines }) }
        view.onCrop = { r -> run(Bitmap.createBitmap(bmp, r.left, r.top, r.width(), r.height()), r.left, r.top) }
        run(bmp, 0, 0)
    }

    private fun show(l: List<Line>) = edit.setText(l.joinToString("\n") { it.text })

    private fun run(part: Bitmap, dx: Int, dy: Int) {
        view.busy = true
        thread {
            val qr = Ocr.code(part)
            val res = runCatching { Ocr.read(applicationContext, part) }
            runOnUiThread {
                view.busy = false
                val l = res.getOrElse { toast("خطا: ${it.message}"); emptyList() }
                l.forEach { it.box.offset(dx, dy) }
                view.lines = l
                show(l)
                if (qr != null) edit.setText("$qr\n${edit.text}")
                else if (l.isEmpty()) toast("متنی پیدا نشد")
            }
        }
    }

    private fun smart() {
        val s = edit.text.toString().map { c -> if (c in '۰'..'۹') '0' + (c - '۰') else if (c in '٠'..'٩') '0' + (c - '٠') else c }.joinToString("")
        val found = mutableListOf<Pair<String, String>>()
        fun add(p: java.util.regex.Pattern, pre: (String) -> String) {
            val m = p.matcher(s)
            while (m.find()) { val v = m.group(); found.add(v to pre(v)) }
        }
        add(Patterns.EMAIL_ADDRESS) { "mailto:$it" }
        add(Patterns.WEB_URL) { if (it.startsWith("http")) it else "https://$it" }
        add(Patterns.PHONE) { "tel:$it" }
        val l = found.filter { !it.second.startsWith("tel:") || it.first.count(Char::isDigit) >= 7 }
        if (l.isEmpty()) return toast("شماره یا لینکی پیدا نشد")
        android.app.AlertDialog.Builder(this).setItems(l.map { it.first }.toTypedArray()) { _, i ->
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(l[i].second))) }.onFailure { toast("برنامه‌ای برای باز کردن نیست") }
        }.show()
    }
}
