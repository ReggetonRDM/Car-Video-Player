package com.radioplayer.app

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.*
import java.io.File

/** Diálogos oscuros consistentes con el resto de la interfaz. */
object Dialogs {

    private fun base(a: Activity, title: String, widthDp: Int = 520): Pair<Dialog, LinearLayout> {
        val d = Dialog(a)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val col = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(C.SURFACE, a.dp(20).toFloat(), C.STROKE, a.dp(1))
            setPadding(a.dp(22), a.dp(20), a.dp(22), a.dp(18))
        }
        col.addView(a.label(title, 20, C.TEXT, true))
        col.addView(a.spacer(1, 14))
        d.setContentView(col)
        d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        d.window?.setLayout(a.dp(widthDp), android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
        return d to col
    }

    fun choose(a: Activity, accent: Int, title: String, options: List<String>, onPick: (Int) -> Unit) {
        val (d, col) = base(a, title, 460)
        val sv = ScrollView(a)
        val list = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        options.forEachIndexed { i, o ->
            list.addView(a.pill(o, accent, size = 16) { d.dismiss(); onPick(i) }.apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL },
                lp(MATCH, WRAP).apply { bottomMargin = a.dp(6) })
        }
        sv.addView(list)
        col.addView(sv, lp(MATCH, WRAP))
        d.show()
    }

    fun addToList(a: MainActivity, paths: List<String>) {
        val names = a.store.playlists.map { it.name } + "＋ Nueva lista…"
        choose(a, a.accent, "Añadir a lista", names) { i ->
            if (i < a.store.playlists.size) { a.store.addToPlaylist(a.store.playlists[i], paths); a.toast("Añadido") }
            else input(a, a.accent, "Nueva lista") { n -> a.store.addToPlaylist(a.store.newPlaylist(n), paths); a.toast("Lista creada") }
        }
    }

    /** Cuántos videos por fila (o lista). Aplica de inmediato en todas las pantallas. */
    fun columns(a: MainActivity, onDone: () -> Unit = {}) {
        val p = a.prefs
        val cur = if (!p.gridView) 0 else if (p.gridCols == 0) 1 else p.gridCols + 1
        val opts = listOf("Lista (con detalles)", "Automático", "1 por fila (muy grande)", "2 por fila", "3 por fila", "4 por fila",
            "5 por fila", "6 por fila", "7 por fila", "8 por fila (muy pequeño)").mapIndexed { i, s -> if (i == cur) "✓ $s" else s }
        choose(a, a.accent, "Videos por fila", opts) { i ->
            if (i == 0) p.gridView = false else { p.gridView = true; p.gridCols = if (i == 1) 0 else i - 1 }
            a.relayout(); onDone()
        }
    }

    /** Orden: atajos rápidos + criterio + dirección. */
    fun sort(a: MainActivity, onDone: () -> Unit) {
        val (d, col) = base(a, "Ordenar", 500)
        var mode = a.prefs.sortMode
        var asc = a.prefs.sortAsc
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        val ascHints = listOf("A → Z", "Los modificados hace más tiempo primero", "Los añadidos hace más tiempo primero",
            "Los más pequeños primero", "Los vistos hace más tiempo (y los nunca vistos) primero", "Carpetas de la A a la Z")
        val descHints = listOf("Z → A", "Los modificados más recientemente primero", "Los últimos añadidos primero",
            "Los más grandes primero", "Los vistos más recientemente primero", "Carpetas de la Z a la A")
        fun apply() { a.prefs.sortMode = mode; a.prefs.sortAsc = asc; a.store.resort(); d.dismiss(); onDone() }
        fun render() {
            box.removeAllViews()
            // atajos de un toque
            box.addView(a.label("ATAJOS", 11, a.accent, true).apply { letterSpacing = 0.15f; setPadding(a.dp(4), 0, 0, a.dp(6)) })
            val presets = listOf(Triple("Últimos añadidos", 2, false), Triple("Últimos modificados", 1, false),
                Triple("Nombre A → Z", 0, true), Triple("Nombre Z → A", 0, false),
                Triple("Más grandes", 3, false), Triple("Más pequeños", 3, true))
            presets.chunked(2).forEach { pair ->
                val r = LinearLayout(a)
                pair.forEach { (n, m, asc2) ->
                    r.addView(a.pill(n, a.accent, size = 14) { mode = m; asc = asc2; apply() }.apply { setPadding(a.dp(10), a.dp(9), a.dp(10), a.dp(9)) },
                        lp(0, WRAP, 1f).apply { rightMargin = a.dp(6); bottomMargin = a.dp(6) })
                }
                box.addView(r, lp(MATCH, WRAP))
            }
            box.addView(a.spacer(1, 8))
            box.addView(a.label("PERSONALIZADO", 11, a.accent, true).apply { letterSpacing = 0.15f; setPadding(a.dp(4), 0, 0, a.dp(6)) })
            Store.SORT_NAMES.forEachIndexed { i, n ->
                val sel = i == mode
                val t = a.pill((if (sel) "✓ " else "") + n, a.accent, filled = sel, size = 15) { mode = i
                    asc = (i == 0 || i == 5); render() }.apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    setPadding(a.dp(16), a.dp(8), a.dp(16), a.dp(8)) }
                box.addView(t, lp(MATCH, WRAP).apply { bottomMargin = a.dp(5) })
            }
            box.addView(a.spacer(1, 6))
            val dirRow = LinearLayout(a)
            dirRow.addView(a.pill("↑ Ascendente", a.accent, filled = asc) { asc = true; render() }, lp(0, WRAP, 1f))
            dirRow.addView(a.spacer(8, 1))
            dirRow.addView(a.pill("↓ Descendente", a.accent, filled = !asc) { asc = false; render() }, lp(0, WRAP, 1f))
            box.addView(dirRow, lp(MATCH, WRAP))
            box.addView(a.label((if (asc) ascHints else descHints)[mode], 12, C.MUTED).apply {
                maxLines = 2; setPadding(a.dp(4), a.dp(8), 0, 0) })
        }
        render()
        val sv = ScrollView(a); sv.addView(box)
        col.addView(sv, lp(MATCH, a.dp(380)))
        col.addView(a.spacer(1, 14))
        val row = LinearLayout(a).apply { gravity = Gravity.END }
        row.addView(a.pill("Cancelar", a.accent) { d.dismiss() })
        row.addView(a.spacer(10, 1))
        row.addView(a.pill("Aplicar", a.accent, filled = true) { apply() })
        col.addView(row)
        d.show()
    }

    fun info(a: Activity, accent: Int, title: String, text: String) {
        val (d, col) = base(a, title, 640)
        val sv = ScrollView(a)
        sv.addView(a.label(text, 13, C.MUTED).apply { maxLines = Int.MAX_VALUE; ellipsize = null; setTextIsSelectable(true) })
        col.addView(sv, lp(MATCH, a.dp(300)))
        col.addView(a.spacer(1, 14))
        col.addView(a.pill("Cerrar", accent, filled = true) { d.dismiss() })
        d.show()
    }

    fun confirm(a: Activity, accent: Int, title: String, msg: String, ok: String = "Aceptar", onOk: () -> Unit) {
        val (d, col) = base(a, title, 460)
        col.addView(a.label(msg, 15, C.MUTED).apply { maxLines = 6 })
        col.addView(a.spacer(1, 18))
        val row = LinearLayout(a).apply { gravity = Gravity.END }
        row.addView(a.pill("Cancelar", accent) { d.dismiss() })
        row.addView(a.spacer(10, 1))
        row.addView(a.pill(ok, accent, filled = true) { d.dismiss(); onOk() })
        col.addView(row)
        d.show()
    }

    fun input(a: Activity, accent: Int, title: String, initial: String = "", onOk: (String) -> Unit) {
        val (d, col) = base(a, title, 460)
        val et = EditText(a).apply {
            setText(initial); setTextColor(C.TEXT); setHintTextColor(C.MUTED)
            inputType = InputType.TYPE_CLASS_TEXT; setSingleLine()
            background = rounded(C.SURFACE2, a.dp(12).toFloat(), C.STROKE, a.dp(1))
            setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12)); textSize = 17f
        }
        col.addView(et, lp(MATCH, WRAP))
        col.addView(a.spacer(1, 18))
        val row = LinearLayout(a).apply { gravity = Gravity.END }
        row.addView(a.pill("Cancelar", accent) { d.dismiss() })
        row.addView(a.spacer(10, 1))
        row.addView(a.pill("Guardar", accent, filled = true) {
            val t = et.text.toString().trim(); if (t.isNotEmpty()) { d.dismiss(); onOk(t) } })
        col.addView(row)
        d.show()
        et.requestFocus()
    }

    /** Explorador de carpetas propio (funciona en pendrives, sin depender del selector del sistema). */
    fun pickFolder(a: Activity, accent: Int, title: String, onPick: (String) -> Unit) {
        val (d, col) = base(a, title, 620)
        val pathTv = a.label("", 13, accent)
        col.addView(pathTv)
        col.addView(a.spacer(1, 10))
        val lv = ListView(a).apply { divider = null; selector = ColorDrawable(0x22FFFFFF) }
        col.addView(lv, lp(MATCH, a.dp(320)))
        col.addView(a.spacer(1, 14))
        var cur: File? = null
        var entries: List<Pair<String, File?>> = emptyList()

        fun load(dir: File?) {
            cur = dir
            if (dir == null) {
                pathTv.text = "Almacenamiento"
                entries = Scanner.volumes().map { it.label to File(it.path) }
            } else {
                pathTv.text = dir.absolutePath
                val kids = (dir.listFiles() ?: emptyArray()).filter { it.isDirectory && !it.name.startsWith(".") }
                    .sortedBy { it.name.lowercase() }
                entries = listOf("↑  Subir" to (dir.parentFile?.takeIf { it.canRead() })) + kids.map { "▤  ${it.name}" to it }
            }
            (lv.adapter as BaseAdapter).notifyDataSetChanged()
        }
        lv.adapter = object : BaseAdapter() {
            override fun getCount() = entries.size
            override fun getItem(i: Int) = entries[i]
            override fun getItemId(i: Int) = i.toLong()
            override fun getView(i: Int, v: View?, p: android.view.ViewGroup?): View {
                val t = (v as? TextView) ?: a.label("", 16).apply { setPadding(a.dp(12), a.dp(14), a.dp(12), a.dp(14)) }
                t.setGlyphText(entries[i].first, C.TEXT); return t
            }
        }
        lv.setOnItemClickListener { _, _, i, _ ->
            val e = entries[i]
            if (e.first.startsWith("↑")) load(e.second.takeIf { cur != null && cur?.parentFile != null && it != null && Scanner.volumes().none { v -> v.path == cur?.absolutePath } })
            else load(e.second)
        }
        val row = LinearLayout(a).apply { gravity = Gravity.END }
        row.addView(a.pill("Cancelar", accent) { d.dismiss() })
        row.addView(a.spacer(10, 1))
        row.addView(a.pill("Elegir esta carpeta", accent, filled = true) {
            cur?.let { d.dismiss(); onPick(it.absolutePath) } ?: a.toast("Entra a una carpeta primero") })
        col.addView(row)
        load(null)
        d.show()
    }
}
