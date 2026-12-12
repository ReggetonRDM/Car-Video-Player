package com.radioplayer.app

import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Biblioteca: dos vistas — "Todos" (todos los videos en el orden elegido) y "Por carpetas"
 * (tarjetas de carpeta en cuadrícula; al tocar una se abren sus videos). Búsqueda, orden y favoritos.
 */
class PageLibrary(private val a: MainActivity) : Page {
    private var query = ""
    private var folderOpen: String? = null
    private var shown: List<Video> = emptyList()
    private val rv = RecyclerView(a)
    private val title = a.label("Biblioteca", 30, C.TEXT, true)
    private val count = a.label("", 14, C.MUTED)
    private val emptyTv = a.label("No hay videos todavía. Conecta un USB y pulsa actualizar.", 15, C.MUTED).apply {
        maxLines = 3; visibility = View.GONE }
    private lateinit var adapter: VideoAdapter
    private lateinit var contAdapter: VideoAdapter
    private var contList: List<Video> = emptyList()
    private val contLabel = a.label("Continuar viendo", 18, C.TEXT, true)
    private val contRv = RecyclerView(a).apply {
        layoutManager = LinearLayoutManager(a, LinearLayoutManager.HORIZONTAL, false)
        itemAnimator = null; overScrollMode = View.OVER_SCROLL_NEVER; clipToPadding = false
    }
    private val allLabel = a.label("Todos los videos", 18, C.TEXT, true)
    private lateinit var sortBtn: TextView
    private lateinit var modeBtn: TextView
    private lateinit var backBtn: TextView
    private lateinit var searchEt: EditText
    private lateinit var colsBtn: TextView

    override val view: View = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL; setPadding(a.dp(18), a.dp(18), a.dp(14), a.dp(6))
        val head = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
        val tcol = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        tcol.addView(title); tcol.addView(a.spacer(1, 4)); tcol.addView(count)
        head.addView(tcol, lp(0, WRAP, 1f))
        head.addView(a.pill("▶ Todo", a.accent, filled = true) { playAll(false) })
        head.addView(a.spacer(8, 1))
        head.addView(a.pill("🔀", a.accent) { playAll(true) })
        head.addView(a.spacer(8, 1))
        head.addView(a.pill("↻", a.accent) { a.startScan() })
        addView(head, lp(MATCH, WRAP))
        addView(a.spacer(1, 12))

        val tools = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
        backBtn = a.pill("← Carpetas", a.accent) { onBack() }.apply { visibility = View.GONE }
        tools.addView(backBtn); tools.addView(a.spacer(8, 1))
        // buscador con botón X para borrar el texto
        val clear = a.iconView("✕", C.MUTED, 18).apply {
            setPadding(a.dp(9), a.dp(9), a.dp(9), a.dp(9)); visibility = View.GONE; isClickable = true; isFocusable = true
            background = a.stateBg(0, a.accent, 20)
            layoutParams = android.widget.FrameLayout.LayoutParams(a.dp(40), a.dp(40), Gravity.END or Gravity.CENTER_VERTICAL).apply { rightMargin = a.dp(4) }
        }
        searchEt = EditText(a).apply {
            hint = "Buscar…"; setHintTextColor(C.MUTED); setTextColor(C.TEXT); setSingleLine(true); typeface = Fonts.regular
            background = rounded(C.SURFACE, a.dp(14).toFloat(), C.STROKE, a.dp(1))
            setPadding(a.dp(16), a.dp(10), a.dp(48), a.dp(10)); textSize = 16f
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) {
                    query = s.toString().trim(); clear.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE; applyFilter() }
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, af: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            })
        }
        clear.setOnClickListener { searchEt.setText(""); searchEt.requestFocus() }
        val box = android.widget.FrameLayout(a)
        box.addView(searchEt, android.widget.FrameLayout.LayoutParams(MATCH, WRAP))
        box.addView(clear)
        tools.addView(box, lp(0, WRAP, 1f))
        tools.addView(a.spacer(8, 1))
        sortBtn = a.pill("⇅ Orden", a.accent) { Dialogs.sort(a) { a.refreshAll() } }
        tools.addView(sortBtn); tools.addView(a.spacer(8, 1))
        modeBtn = a.pill("▤ Por carpetas", a.accent) {
            a.prefs.libMode = if (a.prefs.libMode == 0) 1 else 0; folderOpen = null; applyFilter() }
        tools.addView(modeBtn); tools.addView(a.spacer(8, 1))
        colsBtn = a.pill("▦ Auto", a.accent) { Dialogs.columns(a) }
        tools.addView(colsBtn)
        addView(tools, lp(MATCH, WRAP))
        addView(a.spacer(1, 12))
        addView(emptyTv)
        addView(contLabel); addView(a.spacer(1, 6))
        addView(contRv, lp(MATCH, a.dp(140)))
        addView(a.spacer(1, 8))
        addView(allLabel); addView(a.spacer(1, 4))
        addView(rv, lp(MATCH, 0, 1f))
    }

    private fun buildList() {
        contAdapter = VideoAdapter(a, a.accent, true, a.prefs.thumbs, a.prefs, 230,
            onClick = { i -> a.play(contList, i, "Continuar viendo") }, onLong = { i -> menu(contList[i]) })
        contRv.adapter = contAdapter
        adapter = VideoAdapter(a, a.accent, a.prefs.gridView, a.prefs.thumbs, a.prefs, 0,
            onClick = { i -> a.play(shown, i, folderOpen?.substringAfterLast('/') ?: "Biblioteca") },
            onLong = { i -> menu(shown[i]) })
        rv.layoutManager = VideoAdapter.layout(a, adapter.grid, adapter)
        rv.adapter = adapter
        rv.setHasFixedSize(true)
        rv.itemAnimator = null
    }

    private fun playAll(shuffle: Boolean) {
        val list = if (shown.isNotEmpty()) shown else a.store.videos
        if (list.isEmpty()) { a.toast("No hay videos"); return }
        a.prefs.shuffle = shuffle
        a.play(list, if (shuffle) list.indices.random() else 0, folderOpen?.substringAfterLast('/') ?: "Biblioteca")
    }

    override fun onBack(): Boolean {
        if (folderOpen != null) { folderOpen = null; applyFilter(); return true }
        return false
    }

    /** Orden de las carpetas según el criterio elegido (nombre, fecha, tamaño…). */
    private fun groupComparator(): Comparator<Map.Entry<String, List<Video>>> {
        val ci = String.CASE_INSENSITIVE_ORDER
        val base: Comparator<Map.Entry<String, List<Video>>> = when (a.prefs.sortMode) {
            1 -> compareBy<Map.Entry<String, List<Video>>> { e -> e.value.maxOf { it.modified } }
            2 -> compareBy<Map.Entry<String, List<Video>>> { e -> e.value.maxOf { it.added } }
            3 -> compareBy<Map.Entry<String, List<Video>>> { e -> e.value.sumOf { it.size } }
            4 -> compareBy<Map.Entry<String, List<Video>>> { e -> e.value.maxOf { a.prefs.getSeen(it.path) } }
            else -> Comparator<Map.Entry<String, List<Video>>> { x, y ->
                naturalCompare(normalizeText(x.key.substringAfterLast('/')), normalizeText(y.key.substringAfterLast('/'))) }
        }
        return if (a.prefs.sortAsc) base else Comparator<Map.Entry<String, List<Video>>> { x, y -> base.compare(y, x) }
    }

    private fun applyFilter() {
        val all = a.store.videos
        val mode = a.prefs.libMode
        val q = query
        sortBtn.setGlyphText("⇅ " + a.store.sortLabel(), C.TEXT)
        colsBtn.setGlyphText(a.prefs.colsLabel(), C.TEXT)
        modeBtn.setGlyphText(if (mode == 0) "▤ Por carpetas" else "▦ Todos", C.TEXT)
        backBtn.visibility = if (folderOpen != null && q.isEmpty()) View.VISIBLE else View.GONE
        title.text = if (q.isEmpty() && folderOpen != null) folderOpen!!.substringAfterLast('/') else "Biblioteca"

        var dirs: List<DirItem> = emptyList()
        val tiles = q.isEmpty() && mode == 1 && folderOpen == null
        when {
            q.isNotEmpty() -> {
                val words = normalizeText(q).split(' ').filter { it.isNotEmpty() }
                shown = all.filter { v -> words.all { v.norm.contains(it) } }
            }
            tiles -> {
                shown = emptyList()
                val groups = all.groupBy { it.folder }.entries.sortedWith(groupComparator())
                dirs = groups.map { e ->
                    val f = e.key; val vids = e.value
                    DirItem(f.substringAfterLast('/'), "${vids.size} videos · ${formatSize(vids.sumOf { it.size })}", "▤", false,
                        onClick = { folderOpen = f; applyFilter() },
                        onLong = { folderMenu(f, vids) },
                        onPlay = { a.prefs.shuffle = false; a.play(vids, 0, f.substringAfterLast('/')) },
                        tile = true, cover = vids.first().path)
                }
                count.text = "${groups.size} carpetas · ${all.size} videos"
            }
            mode == 1 && folderOpen != null -> shown = all.filter { it.folder == folderOpen }
            else -> shown = all
        }
        if (!tiles) count.text = "${shown.size} videos"

        val wantGrid = a.prefs.gridView || tiles
        if (adapter.grid != wantGrid) { adapter.grid = wantGrid; rv.layoutManager = VideoAdapter.layout(a, wantGrid, adapter) }
        adapter.submit(shown, dirs)

        contList = if (q.isEmpty() && mode == 0) all.filter { a.prefs.getPos(it.path) > 5000 }
            .sortedByDescending { a.prefs.getSeen(it.path) }.take(12) else emptyList()
        contAdapter.submit(contList)
        val showCont = contList.isNotEmpty()
        contLabel.visibility = if (showCont) View.VISIBLE else View.GONE
        contRv.visibility = if (showCont) View.VISIBLE else View.GONE
        allLabel.visibility = if (showCont) View.VISIBLE else View.GONE
        emptyTv.visibility = if (all.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun folderMenu(f: String, vids: List<Video>) {
        Dialogs.choose(a, a.accent, f.substringAfterLast('/'),
            listOf("▶ Reproducir carpeta", "🔀 Reproducir aleatorio", "⊕ Guardar como lista", "⊘ Excluir carpeta")) { i ->
            when (i) {
                0 -> { a.prefs.shuffle = false; a.play(vids, 0, f.substringAfterLast('/')) }
                1 -> { a.prefs.shuffle = true; a.play(vids, vids.indices.random(), f.substringAfterLast('/')) }
                2 -> Dialogs.input(a, a.accent, "Nombre de la lista", f.substringAfterLast('/')) { n ->
                    a.store.addToPlaylist(a.store.newPlaylist(n), vids.map { it.path }); a.toast("Lista creada · ${vids.size} videos") }
                3 -> Dialogs.confirm(a, a.accent, "Excluir carpeta", f, "Excluir") { a.prefs.excluded = a.prefs.excluded + f; a.startScan() }
            }
        }
    }

    private fun menu(v: Video) {
        Dialogs.choose(a, a.accent, v.title, listOf("▶ Reproducir", if (a.prefs.isFav(v.path)) "♥ Quitar de favoritos" else "♡ Añadir a favoritos",
            "⊕ Añadir a lista", "▤ Reproducir su carpeta", "⊘ Excluir su carpeta")) { i ->
            when (i) {
                0 -> a.play(listOf(v), 0)
                1 -> { a.prefs.toggleFav(v.path); adapter.notifyDataSetChanged(); contAdapter.notifyDataSetChanged() }
                2 -> Dialogs.addToList(a, listOf(v.path))
                3 -> { val l = a.store.inFolder(v.folder, false); a.play(l, l.indexOfFirst { it.path == v.path }.coerceAtLeast(0), v.folder.substringAfterLast('/')) }
                4 -> Dialogs.confirm(a, a.accent, "Excluir carpeta", v.folder, "Excluir") {
                    a.prefs.excluded = a.prefs.excluded + v.folder; a.startScan() }
            }
        }
    }

    init { buildList() }

    override fun rebuild() { buildList() }

    override fun refresh() { applyFilter() }
}
