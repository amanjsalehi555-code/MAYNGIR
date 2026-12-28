package app.matn
import android.app.Activity
import android.content.*
import android.graphics.Color
import android.view.View
import android.widget.*
import org.json.*

val BLUE = Color.parseColor("#1E88E5")
fun Activity.column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 32, 32, 32); layoutDirection = View.LAYOUT_DIRECTION_RTL }
fun LinearLayout.button(t: String, f: () -> Unit) = Button(context).also {
    it.text = t; it.isAllCaps = false; it.backgroundTintList = android.content.res.ColorStateList.valueOf(BLUE)
    it.setTextColor(Color.WHITE); it.setOnClickListener { f() }; addView(it, -1, -2)
}
fun Context.toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
fun Context.copy(s: String) {
    if (s.isBlank()) return toast("متنی نیست")
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("text", s))
    Store.add(this, "history", "", s); toast("کپی شد")
}
data class Item(val title: String, val body: String)
object Store {
    private fun p(c: Context) = c.getSharedPreferences("store", 0)
    fun list(c: Context, k: String): MutableList<Item> {
        val a = JSONArray(p(c).getString(k, "[]"))
        return MutableList(a.length()) { a.getJSONObject(it).run { Item(getString("t"), getString("b")) } }
    }
    fun save(c: Context, k: String, l: List<Item>) {
        val a = JSONArray(); l.forEach { a.put(JSONObject().put("t", it.title).put("b", it.body)) }
        p(c).edit().putString(k, a.toString()).apply()
    }
    fun add(c: Context, k: String, t: String, b: String) =
        save(c, k, list(c, k).apply { add(0, Item(t, b)); if (k == "history") while (size > 100) removeAt(lastIndex) })
}
