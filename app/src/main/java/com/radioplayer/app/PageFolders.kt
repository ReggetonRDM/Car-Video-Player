package com.radioplayer.app

import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import java.io.File

/**
 * Explorador de carpetas REAL: memoria interna y cada USB/SD con sus carpetas y subcarpetas.
 * Los videos se muestran en cuadrícula con miniatura; cada carpeta tiene su botón ▶ para reproducirla entera.
 */
class PageFolders(private val a: MainActivity) : Page {
    private var path: String? = null          // null = lista de almacenamientos
    private val title = a.label("Carpetas", 30, C.TEXT, true)
    private val crumb = a.label("", 13, a.accent)
    private val actions = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
    private val rv = RecyclerView(a)
    private var vlist: List<Video> = emptyList()
    private lateinit var ad: VideoAdapter

    override val view: View = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL; setPadding(a.dp(18), a.dp(18), a.dp(14), a.dp(6))
        addView(title); addView(a.spacer(1, 3)); addView(crumb); addView(a.spacer(1, 12))
        val hs = HorizontalScrollView(a).apply { isHorizontalScrollBarEnabled = false }
        hs.addView(actions); addView(hs, lp(MATCH, WRAP)); addView(a.spacer(1, 10))
        addView(rv, lp(MATCH, 0, 1f))
    }

    init { build() }

    private fun build() {
        ad = VideoAdapter(a, a.accent, a.prefs.gridView, a.prefs.thumbs, a.prefs, 0,
            onClick = { i -> a.play(vlist, i, (path ?: "").substringAfterLast('/')) },
            onLong = { i -> videoMenu(vlist[i]) })
        rv.layoutManager = VideoAdapter.layout(a, a.prefs.gridView, ad)
        rv.adapter = ad; rv.itemAnimator = null
    }

    override fun rebuild() { build() }

    private fun go(p: String?) { path = p; refresh() }

    override fun onBack(): Boolean {
        val p = path ?: return false
        go(parentOf(p)); return true
    }

    private fun isVideo(f: File): Boolean {
        val dot = f.name.lastIndexOf('.'); if (dot < 0) return false
        val ext = f.name.substring(dot + 1).lowercase()
        return a.prefs.extensions.lowercase().split(',', ' ', ';').map { it.trim().trimStart('.') }.contains(ext)
    }

    override fun refresh() {
        actions.removeAllViews()
        val p = path
        if (p == null) { showVolumes(); return }
        crumb.text = p
        val name = p.substringAfterLast('/')
        // ---- acciones (la reproducción de carpeta completa es lo primero) ----
        actions.addView(a.pill("↑ Subir", a.accent) { go(parentOf(p)) }); actions.addView(a.spacer(8, 1))
        actions.addView(a.pill("▶ Reproducir toda la carpeta", a.accent, filled = true) { playFolder(p, false) }); actions.addView(a.spacer(8, 1))
        actions.addView(a.pill("🔀 Aleatorio", a.accent) { playFolder(p, true) }); actions.addView(a.spacer(8, 1))
        actions.addView(a.pill("＋ Lista", a.accent) { saveAsList(p) }); actions.addView(a.spacer(8, 1))
        actions.addView(a.pill("⇅ " + a.store.sortLabel(), a.accent) { Dialogs.sort(a) { a.refreshAll() } }); actions.addView(a.spacer(8, 1))
        actions.addView(a.pill(a.prefs.colsLabel(), a.accent) { Dialogs.columns(a) }); actions.addView(a.spacer(8, 1))
        actions.addView(a.pill("⊘ Excluir", a.accent) {
            Dialogs.confirm(a, a.accent, "Excluir carpeta", p, "Excluir") { a.prefs.excluded = a.prefs.excluded + p; a.startScan(); go(parentOf(p)) } })

        val kids = File(p).listFiles()
        if (kids == null) {
            vlist = emptyList()
            ad.submit(emptyList(), listOf(DirItem("No se puede leer esta carpeta", "Revisa el permiso en Ajustes › Diagnóstico", "ⓘ", true, { a.askPermission() })))
            return
        }
        val counts = a.store.childFolders(p).associate { it.path to it.totalCount }
        val excluded = a.prefs.excluded
        val dirs = kids.filter { it.isDirectory && !it.name.startsWith(".") }.sortedBy { it.name.lowercase() }.map { d ->
            val ex = excluded.any { d.absolutePath == it || d.absolutePath.startsWith("$it/") }
            val n = counts[d.absolutePath]
            DirItem(d.name, if (ex) "Excluida" else if (n != null) "$n videos" else "Carpeta", "▤", ex,
                onClick = { go(d.absolutePath) },
                onLong = {
                    Dialogs.choose(a, a.accent, d.name, listOf("▶ Reproducir todo", "🔀 Reproducir aleatorio", "⊕ Guardar como lista",
                        if (ex) "✓ Incluir de nuevo" else "⊘ Excluir carpeta")) { i ->
                        when (i) { 0 -> playFolder(d.absolutePath, false); 1 -> playFolder(d.absolutePath, true); 2 -> saveAsList(d.absolutePath)
                            3 -> { a.prefs.excluded = if (ex) a.prefs.excluded - d.absolutePath else a.prefs.excluded + d.absolutePath
                                a.startScan(); refresh() } }
                    }
                },
                onPlay = if (ex) null else ({ playFolder(d.absolutePath, false) }))
        }
        vlist = kids.filter { it.isFile && isVideo(it) }.map { a.store.videoFrom(it) }.sortedWith(a.store.comparator())
        ad.submit(vlist, dirs)
    }

    private fun videoMenu(v: Video) {
        Dialogs.choose(a, a.accent, v.title, listOf(if (a.prefs.isFav(v.path)) "♥ Quitar de favoritos" else "♡ Añadir a favoritos",
            "⊕ Añadir a lista", "▶ Reproducir")) { i ->
            when (i) { 0 -> { a.prefs.toggleFav(v.path); ad.notifyDataSetChanged() }
                1 -> Dialogs.addToList(a, listOf(v.path)); 2 -> a.play(listOf(v), 0) }
        }
    }

    private fun showVolumes() {
        crumb.text = "Selecciona un almacenamiento"
        actions.addView(a.pill("↻ Buscar dispositivos", a.accent, filled = true) { refresh(); a.toast("${Scanner.volumes().size - 1} dispositivo(s) externo(s)") })
        if (!a.hasStoragePermission() || !a.storageReadable()) {
            actions.addView(a.spacer(8, 1)); actions.addView(a.pill("Conceder permiso", a.accent) { a.askPermission() })
        }
        vlist = emptyList()
        val vols = Scanner.volumes()
        val items = vols.map { v ->
            val n = a.store.videos.count { it.path.startsWith(v.path + "/") }
            DirItem(v.label, if (!v.readable) "Sin acceso · concede el permiso de archivos" else "$n videos indexados · ${v.path}",
                if (v.removable) "⏏" else "▣", !v.readable,
                onClick = { if (v.readable) go(v.path) else a.askPermission() },
                onPlay = if (v.readable) ({ playFolder(v.path, false) }) else null)
        }.toMutableList()
        if (vols.size <= 1) items += DirItem("No se detecta ningún USB/SD", "Conéctalo y pulsa «Buscar dispositivos»", "ⓘ", true, { refresh() })
        ad.submit(emptyList(), items)
    }

    private fun parentOf(p: String): String? {
        if (Scanner.volumes().any { it.path == p }) return null
        return p.substringBeforeLast('/', "").ifEmpty { null }
    }

    /** Reproduce una carpeta entera (con subcarpetas) buscando en disco, aunque no esté en la biblioteca. */
    private fun playFolder(p: String, shuffle: Boolean) {
        a.toast("Buscando videos…")
        Thread {
            val l = a.store.sorted(Scanner.scan(a, a.prefs, Scanner.Handle(), listOf(p)).map { a.store.videoFrom(java.io.File(it.path)) })
            a.runOnUiThread {
                if (l.isEmpty()) a.toast("No hay videos en esta carpeta")
                else {
                    a.prefs.lastQueueFolder = p; a.prefs.shuffle = shuffle
                    a.play(l, if (shuffle) l.indices.random() else 0, p.substringAfterLast('/'))
                }
            }
        }.start()
    }

    private fun saveAsList(p: String) {
        Dialogs.input(a, a.accent, "Nombre de la lista", p.substringAfterLast('/')) { n ->
            Thread {
                val l = Scanner.scan(a, a.prefs, Scanner.Handle(), listOf(p))
                a.runOnUiThread { a.store.addToPlaylist(a.store.newPlaylist(n), l.sortedBy { it.path }.map { it.path }); a.toast("Lista creada · ${l.size} videos") }
            }.start()
        }
    }
}
