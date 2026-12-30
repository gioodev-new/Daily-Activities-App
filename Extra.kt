package com.gioo.daily

import android.app.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.view.View
import android.widget.*
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.json.*

class Boot : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val a = JSONArray(c.getSharedPreferences("db", 0).getString("tagihan", "[]"))
        for (n in 0 until a.length()) a.getJSONObject(n).let { if (!it.optBoolean("done")) remind(c, it) }
    }
}

class Chart(c: Context, private val data: List<Pair<String, Double>>) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 13 * resources.displayMetrics.scaledDensity }
    override fun onDraw(cv: Canvas) {
        val max = data.maxOfOrNull { it.second } ?: return
        val h = height / data.size.toFloat()
        data.forEachIndexed { i, (name, v) ->
            p.color = 0xFF9B1B3B.toInt()
            cv.drawRoundRect(0f, i * h + h * .55f, (width * v / max.coerceAtLeast(1.0)).toFloat(), i * h + h * .85f, 12f, 12f, p)
            p.color = 0xFF888888.toInt()
            cv.drawText("$name  ${v.toLong()}", 0f, i * h + h * .4f, p)
        }
    }
}

fun Main.pick(code: Int) {
    val i = when (code) {
        1 -> Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE, "daily-backup.json")
        2 -> Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
        else -> Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
    }
    startActivityForResult(i.addCategory(Intent.CATEGORY_OPENABLE), code)
}

fun Main.result(code: Int, uri: Uri) {
    try {
        when (code) {
            1 -> {
                val o = JSONObject()
                modes.forEach { o.put(it.id, JSONArray(db.getString(it.id, "[]"))) }
                contentResolver.openOutputStream(uri)!!.use { it.write(o.toString().toByteArray()) }
                info("Cadangan", "Data berhasil disimpan.")
            }
            2 -> {
                val o = JSONObject(contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() })
                val values = modes.map { it.id to o.getJSONArray(it.id).toString() }
                load(modes[2]).forEach { cancel(it) }
                db.edit().apply { values.forEach { putString(it.first, it.second) } }.apply()
                Boot().onReceive(this, Intent())
                info("Pulihkan", "Data berhasil dipulihkan.")
            }
            3 -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(InputImage.fromFilePath(this, uri))
                .addOnSuccessListener { t ->
                    val total = Regex("\\d{1,3}(?:[.,]\\d{3})+|\\d{4,9}").findAll(t.text)
                        .mapNotNull { it.value.replace(".", "").replace(",", "").toLongOrNull() }
                        .filter { it < 100_000_000 }.maxOrNull()
                    val m = modes[3]
                    edit(m, load(m), JSONObject().put("id", newId()).put("t", "Struk").put("a", total?.toString() ?: ""), true)
                }
                .addOnFailureListener { info("Scan gagal", "Coba foto yang lebih jelas.") }
        }
    } catch (e: Exception) { info("Gagal", "File tidak bisa diproses.") }
}

fun Main.askPin(title: String, done: (String) -> Unit) {
    val e = EditText(this); e.inputType = 18
    AlertDialog.Builder(this).setTitle(title).setView(e).setCancelable(false)
        .setPositiveButton("OK") { _, _ -> done(e.text.toString()) }.show()
}

fun Main.lock() {
    val pin = db.getString("pin", "")!!
    if (pin.isNotEmpty()) askPin("Masukkan PIN") { if (it != pin) lock() else home() }
}
