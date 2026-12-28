package app.matn
import android.content.Context
import android.graphics.*
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

object Ocr {
    private val langs = listOf("fas", "ara", "eng")
    private fun fix(s: String) = s.replace('ي', 'ی').replace('ك', 'ک').trim()

    @Synchronized fun read(c: Context, bmp: Bitmap): List<Line> {
        val dir = File(c.filesDir, "tessdata").apply { mkdirs() }
        for (l in langs) {
            val f = File(dir, "$l.traineddata")
            if (!f.exists()) {
                val tmp = File(dir, "$l.tmp")
                c.assets.open("tessdata/$l.traineddata").use { i -> tmp.outputStream().use { i.copyTo(it) } }
                tmp.renameTo(f)
            }
        }
        val api = TessBaseAPI()
        try {
            check(api.init(c.filesDir.absolutePath, langs.joinToString("+"))) { "init failed" }
            api.setImage(bmp)
            api.getUTF8Text()
            val out = mutableListOf<Line>()
            val it = api.resultIterator ?: return out
            val level = TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE
            it.begin()
            do {
                val t = fix(it.getUTF8Text(level) ?: "")
                if (t.isNotEmpty()) out.add(Line(t, it.getBoundingRect(level)))
            } while (it.next(level))
            it.delete()
            return out
        } finally { api.recycle() }
    }

    fun code(b: Bitmap): String? = try {
        val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
        MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(b.width, b.height, px)))).text
    } catch (e: Exception) { null }
}
