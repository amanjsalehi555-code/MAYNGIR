package app.matn
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.core.content.FileProvider
import java.io.File

class MainActivity : ComponentActivity() {
    private val photo by lazy { FileProvider.getUriForFile(this, "app.matn.files", File(cacheDir, "photo.jpg")) }
    private val camera = registerForActivityResult(TakePicture()) { if (it) scan(photo) }
    private val gallery = registerForActivityResult(PickVisualMedia()) { it?.let(::scan) }
    private fun scan(u: Uri) = startActivity(Intent(this, ScanActivity::class.java).setData(u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContentView(column().apply {
            button("📷 دوربین") { camera.launch(photo) }
            button("🖼 گالری") { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
            button("📝 یادداشت‌ها") { show("notes") }
            button("🕘 تاریخچه") { show("history") }
            button("⚙ فعال‌سازی کپی از صفحه") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            addView(TextView(context).apply { text = "۱) سرویس «متن‌گیر» را در دسترسی‌پذیری روشن کنید.\n۲) پنل بالا را باز کنید، مداد ویرایش را بزنید و «کپی متن» را اضافه کنید." })
        })
    }

    private fun show(k: String) {
        val l = Store.list(this, k)
        val names = l.map { it.title.ifBlank { it.body.take(60) } }.toTypedArray()
        val d = AlertDialog.Builder(this).setTitle(if (k == "notes") "یادداشت‌ها" else "تاریخچه")
            .setItems(names) { _, i -> if (k == "notes") edit(i) else copy(l[i].body) }
            .setNegativeButton("بستن", null)
        if (k == "notes") d.setPositiveButton("یادداشت جدید") { _, _ -> edit(-1) }
        else d.setNeutralButton("پاک کردن همه") { _, _ -> Store.save(this, k, emptyList()) }
        d.show()
    }

    private fun edit(i: Int) {
        val l = Store.list(this, "notes")
        val t = EditText(this).apply { hint = "عنوان" }
        val n = EditText(this).apply { hint = "متن"; minLines = 5 }
        if (i >= 0) { t.setText(l[i].title); n.setText(l[i].body) }
        val v = column().apply { addView(t); addView(n); button("کپی متن") { copy(n.text.toString()) } }
        val d = AlertDialog.Builder(this).setView(ScrollView(this).apply { addView(v) }).setCancelable(false)
            .setPositiveButton("ذخیره") { _, _ ->
                val x = Item(t.text.toString(), n.text.toString())
                if (i >= 0) l[i] = x else l.add(0, x)
                Store.save(this, "notes", l)
            }.setNegativeButton("انصراف", null)
        if (i >= 0) d.setNeutralButton("حذف") { _, _ -> l.removeAt(i); Store.save(this, "notes", l) }
        d.show()
    }
}
