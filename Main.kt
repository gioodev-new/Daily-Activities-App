package com.gioo.daily

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.widget.*
import org.json.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class Alarm : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val m = c.getSystemService(NotificationManager::class.java)
        m.createNotificationChannel(NotificationChannel("bill", "Tagihan", NotificationManager.IMPORTANCE_HIGH))
        m.notify(i.getIntExtra("id", 0), Notification.Builder(c, "bill")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Tagihan jatuh tempo").setContentText(i.getStringExtra("t")).build())
    }
}

class Draw(c: Context, data: String) : View(c) {
    private val strokes = data.split(";").filter { it.isNotBlank() }.map { s ->
        s.trim().split(" ").map { val p = it.split(","); PointF(p[0].toFloat(), p[1].toFloat()) }.toMutableList()
    }.toMutableList()
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF800020.toInt(); strokeWidth = 7f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    override fun onDraw(cv: Canvas) {
        cv.drawColor(Color.WHITE)
        for (s in strokes) {
            val p = Path(); p.moveTo(s[0].x, s[0].y); s.forEach { p.lineTo(it.x, it.y) }; cv.drawPath(p, pen)
        }
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        parent.requestDisallowInterceptTouchEvent(true)
        if (e.action == MotionEvent.ACTION_DOWN) strokes.add(mutableListOf())
        strokes.lastOrNull()?.add(PointF(e.x, e.y)); invalidate(); return true
    }
    fun undo() { strokes.removeLastOrNull(); invalidate() }
    fun save() = strokes.joinToString(";") { s -> s.joinToString(" ") { "${it.x.toInt()},${it.y.toInt()}" } }
}

class F(val key: String, val label: String, val type: String = "text", val opts: List<String> = listOf())
class Mode(val id: String, val name: String, val fields: List<F>)

class Main : Activity() {
    val modes = listOf(
        Mode("tugas", "✓  Tugas Harian", listOf(F("t", "Tugas"), F("p", "Prioritas", "pick", listOf("Tinggi", "Sedang", "Rendah")), F("d", "Tanggal", "date"), F("k", "Detail"))),
        Mode("utang", "⇄  Utang Piutang", listOf(F("t", "Nama orang"), F("j", "Jenis", "pick", listOf("Utang", "Piutang")), F("a", "Jumlah", "num"), F("b", "Sudah dibayar", "num"), F("d", "Jatuh tempo", "date"), F("k", "Keterangan"))),
        Mode("tagihan", "⏰  Pengingat Tagihan", listOf(F("t", "Nama tagihan"), F("a", "Jumlah", "num"), F("d", "Jatuh tempo", "date"), F("u", "Ulangi", "pick", listOf("Bulanan", "Mingguan", "Harian", "Tahunan", "Sekali")), F("k", "Keterangan"))),
        Mode("uang", "＄  Catatan Keuangan", listOf(F("t", "Keterangan"), F("j", "Jenis", "pick", listOf("Keluar", "Masuk")), F("a", "Jumlah", "num"), F("c", "Kategori", "pick", listOf("Makan", "Transport", "Belanja", "Gaji", "Lainnya")), F("d", "Tanggal", "date"))),
        Mode("notes", "✎  Notes", listOf(F("t", "Judul"), F("k", "Tulisan", "long"), F("g", "Gambar", "draw"))))
    val db by lazy { getSharedPreferences("db", 0) }
    private var mode: Mode? = null
    private var dark = true
    private var query = ""
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        dark = db.getBoolean("dark", true)
        if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        if (db.getString("pin", "")!!.isEmpty()) home() else { setContentView(View(this)); lock() }
    }
    override fun onActivityResult(q: Int, r: Int, d: Intent?) {
        super.onActivityResult(q, r, d)
        if (r == RESULT_OK) d?.data?.let { result(q, it) }
    }
    fun newId() = (System.currentTimeMillis() % 1000000000).toInt()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun ink() = if (dark) Color.WHITE else 0xFF2A0A12.toInt()
    private fun glass(v: View, accent: Boolean = false) {
        v.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, when {
            accent -> intArrayOf(0xFF9B1B3B.toInt(), 0xFF5C0A1F.toInt())
            dark -> intArrayOf(0x38FFFFFF, 0x12FFFFFF)
            else -> intArrayOf(0xE6FFFFFF.toInt(), 0x80FFFFFF.toInt())
        }).apply { cornerRadius = dp(24).toFloat(); setStroke(dp(1), 0x55FFFFFF) }
    }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun LinearLayout.text(s: String, size: Float = 16f) = TextView(context).also {
        it.text = s; it.textSize = size; it.setTextColor(ink()); it.setPadding(dp(4), dp(6), dp(4), dp(6)); addView(it)
    }
    private fun LinearLayout.card(s: String, accent: Boolean = false, click: () -> Unit) = text(s, 17f).apply {
        glass(this, accent); if (accent) setTextColor(Color.WHITE)
        setPadding(dp(20), dp(18), dp(20), dp(18))
        (layoutParams as LinearLayout.LayoutParams).apply { width = -1; topMargin = dp(10) }
        setOnClickListener { animate().scaleX(.96f).scaleY(.96f).setDuration(70).withEndAction { scaleX = 1f; scaleY = 1f; click() } }
    }
    private fun page(title: String, build: LinearLayout.() -> Unit) {
        val col = column().apply { setPadding(dp(18), dp(36), dp(18), dp(36)) }
        col.text(title, 30f).typeface = Typeface.DEFAULT_BOLD
        col.build()
        val root = ScrollView(this).apply {
            fitsSystemWindows = true
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                if (dark) intArrayOf(0xFF4A0716.toInt(), 0xFF12060A.toInt()) else intArrayOf(0xFFF7D9DF.toInt(), 0xFFFFF8F6.toInt()))
            addView(col)
        }
        setContentView(root); root.alpha = 0f; root.animate().alpha(1f).setDuration(180)
    }
    fun home() {
        mode = null; query = ""
        page("Daily Activities") {
            text("Pilih mode")
            modes.forEach { m -> card(m.name) { list(m) } }
            card("⚙  Pengaturan", true) { settings() }
        }
    }
    fun load(m: Mode) = JSONArray(db.getString(m.id, "[]")).let { a -> MutableList(a.length()) { a.getJSONObject(it) } }
    private fun store(m: Mode, l: List<JSONObject>) = db.edit().putString(m.id, JSONArray(l).toString()).apply()
    private fun rp(v: Double) = "Rp " + NumberFormat.getInstance(Locale("id", "ID")).format(v)

    private fun list(m: Mode) {
        mode = m
        val all = load(m)
        page(m.name) {
            fun sum(j: String) = all.filter { it.optString("j") == j }.sumOf { it.optDouble("a", 0.0) - it.optDouble("b", 0.0) }
            when (m.id) {
                "uang" -> text("Saldo ${rp(sum("Masuk") - sum("Keluar"))}\nMasuk ${rp(sum("Masuk"))} · Keluar ${rp(sum("Keluar"))}")
                "utang" -> text("Sisa utang ${rp(sum("Utang"))}\nSisa piutang ${rp(sum("Piutang"))}")
                "tugas", "tagihan" -> text("${all.count { !it.optBoolean("done") }} belum selesai")
            }
            if (m.id == "uang") {
                val month = fmt.format(Date()).take(7)
                val data = all.filter { it.optString("j") == "Keluar" && it.optString("d").startsWith(month) }
                    .groupBy { it.optString("c") }.map { g -> g.key to g.value.sumOf { it.optDouble("a", 0.0) } }
                if (data.isNotEmpty()) { text("Pengeluaran bulan ini"); addView(Chart(this@Main, data), -1, dp(52 * data.size)) }
                card("📷  Scan struk dari foto") { pick(3) }
            }
            card("＋ Tambah", true) { edit(m, all, null) }
            card(if (query.isEmpty()) "Cari" else "Cari: $query (ketuk untuk ubah)") {
                val e = EditText(this@Main).apply { setText(query) }
                AlertDialog.Builder(this@Main).setTitle("Cari").setView(e)
                    .setPositiveButton("OK") { _, _ -> query = e.text.toString(); list(m) }.show()
            }
            all.filter { it.toString().contains(query, true) }
                .sortedWith(compareBy({ it.optBoolean("done") }, { it.optString("d") })).forEach { o ->
                    val info = m.fields.drop(1).filter { it.type != "draw" && o.optString(it.key).isNotEmpty() }
                        .joinToString(" · ") { if (it.type == "num") "${it.label} ${rp(o.optDouble(it.key, 0.0))}" else o.optString(it.key) }
                    card((if (o.optBoolean("done")) "✔ " else "") + o.optString("t") + "\n" + info) { actions(m, all, o) }
                }
            card("‹ Kembali") { home() }
        }
    }
    private fun actions(m: Mode, all: MutableList<JSONObject>, o: JSONObject) {
        val items = mutableListOf("Ubah", "Hapus", "Bagikan")
        if (m.id != "notes" && m.id != "uang") items.add("Tandai selesai / batal")
        if (m.id == "utang") items.add("Bayar cicilan")
        AlertDialog.Builder(this).setTitle(o.optString("t")).setItems(items.toTypedArray()) { _, i ->
            when (i) {
                0 -> edit(m, all, o)
                1 -> AlertDialog.Builder(this).setMessage("Hapus data ini?").setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus") { _, _ -> cancel(o); all.remove(o); store(m, all); list(m) }.show()
                2 -> share(m.fields.filter { it.type != "draw" }.joinToString("\n") { "${it.label}: ${o.optString(it.key)}" })
                3 -> if (m.id == "utang" && items[i] == "Tandai selesai / batal") { o.put("done", !o.optBoolean("done")); store(m, all); list(m) } else {
                    if (m.id == "tagihan" && o.optString("u") != "Sekali" && o.optString("d").isNotEmpty()) {
                        val c = Calendar.getInstance(); c.time = fmt.parse(o.getString("d"))!!; when (o.optString("u")) {
                            "Harian" -> c.add(Calendar.DATE, 1)
                            "Mingguan" -> c.add(Calendar.DATE, 7)
                            "Tahunan" -> c.add(Calendar.YEAR, 1)
                            else -> c.add(Calendar.MONTH, 1)
                        }
                        o.put("d", fmt.format(c.time)); remind(o)
                    } else {
                        o.put("done", !o.optBoolean("done"))
                        if (m.id == "tagihan") { if (o.optBoolean("done")) cancel(o) else remind(o) }
                    }
                    store(m, all); list(m)
                }
                4 -> {
                    val e = EditText(this); e.inputType = 2
                    AlertDialog.Builder(this).setTitle("Jumlah dibayar").setView(e).setPositiveButton("Simpan") { _, _ ->
                        o.put("b", o.optDouble("b", 0.0) + (e.text.toString().toDoubleOrNull() ?: 0.0))
                        o.put("done", o.optDouble("b") >= o.optDouble("a", 0.0)); store(m, all); list(m)
                    }.show()
                }
            }
        }.show()
    }
    fun edit(m: Mode, all: MutableList<JSONObject>, old: JSONObject?, fresh: Boolean = false) {
        val o = old ?: JSONObject().put("id", newId())
        val box = column().apply { setPadding(dp(20), dp(8), dp(20), dp(8)) }
        val getters = m.fields.map { f ->
            box.text(f.label, 13f).setTextColor(0xFFC2415F.toInt())
            val v = o.optString(f.key)
            val get: () -> String = when (f.type) {
                "pick" -> {
                    val s = Spinner(this); s.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, f.opts)
                    s.setSelection(maxOf(0, f.opts.indexOf(v))); box.addView(s); { s.selectedItem.toString() }
                }
                "date" -> {
                    val btn = Button(this); btn.text = v.ifEmpty { fmt.format(Date()) }
                    btn.setOnClickListener {
                        val c = Calendar.getInstance(); c.time = fmt.parse(btn.text.toString())!!
                        DatePickerDialog(this, { _, y, mo, d -> btn.text = "%04d-%02d-%02d".format(Locale.US, y, mo + 1, d) },
                            c.get(1), c.get(2), c.get(5)).show()
                    }
                    box.addView(btn); { btn.text.toString() }
                }
                "draw" -> {
                    val d = Draw(this, v); box.addView(d, -1, dp(280))
                    box.card("Urungkan goresan") { d.undo() }; { d.save() }
                }
                else -> {
                    val e = EditText(this); e.setText(v)
                    if (f.type == "num") e.inputType = 2
                    if (f.type == "long") e.minLines = 4
                    box.addView(e); { e.text.toString() }
                }
            }
            f.key to get
        }
        AlertDialog.Builder(this).setTitle(if (old == null || fresh) "Tambah" else "Ubah")
            .setView(ScrollView(this).apply { addView(box) }).setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                getters.forEach { o.put(it.first, it.second()) }
                if (old == null || fresh) all.add(o)
                store(m, all)
                if (m.id == "tagihan" && !o.optBoolean("done")) remind(o)
                list(m)
            }.show()
    }
    fun cancel(o: JSONObject) = getSystemService(AlarmManager::class.java).cancel(pending(this, o))
    private fun remind(o: JSONObject): Unit = remind(this, o)
    private fun share(s: String) = startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, s), "Kirim"))
    fun info(t: String, s: String) { AlertDialog.Builder(this).setTitle(t).setMessage(s).setPositiveButton("OK", null).show() }
    private fun settings() {
        mode = modes[0]
        page("Pengaturan") {
            card(if (dark) "Tema: Gelap" else "Tema: Terang") { dark = !dark; db.edit().putBoolean("dark", dark).apply(); settings() }
            card("Lisensi") { info("Lisensi", "MIT License © 2026 Gioo") }
            card("Tentang Developer") { info("Developer", "Daily Activities 2.0\nDibuat oleh Gioo") }
            card("Laporan Bug") { share("Laporan bug Daily Activities 2.0\nHP: ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}\nMasalah: ") }
            card("Cadangkan data") { pick(1) }
            card("Pulihkan data") { pick(2) }
            card("Atur / hapus PIN") { askPin("PIN baru (kosongkan untuk hapus)") { db.edit().putString("pin", it).apply() } }
            card("Restart Aplikasi") { recreate() }
            card("Hapus Semua Data", true) {
                AlertDialog.Builder(this@Main).setMessage("Semua data akan hilang permanen. Lanjutkan?").setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus") { _, _ -> load(modes[2]).forEach { cancel(it) }; db.edit().clear().apply(); recreate() }.show()
            }
            card("‹ Kembali") { home() }
        }
    }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (mode != null) home() else super.onBackPressed() }
}

fun pending(c: Context, o: JSONObject): PendingIntent = PendingIntent.getBroadcast(c, o.optInt("id"),
    Intent(c, Alarm::class.java).putExtra("id", o.optInt("id")).putExtra("t", o.optString("t")),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
fun remind(c: Context, o: JSONObject) {
    val am = c.getSystemService(AlarmManager::class.java)
    am.cancel(pending(c, o))
    val day = try { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(o.optString("d")) } catch (e: Exception) { null } ?: return
    val time = day.time + 9 * 3600000L
    if (time > System.currentTimeMillis()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending(c, o))
}
