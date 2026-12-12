package com.radioplayer.app

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView

/** Listas de reproducción: crear, abrir, reproducir, reordenar, quitar, renombrar, borrar. */
class PagePlaylists(private val a: MainActivity) : Page {
    private var open: Playlist? = null
    private val list = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val title = a.label("Listas", 28, C.TEXT, true)
    private val sub = a.label("", 14, C.MUTED)
    private val actions = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }

    override val view: View = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL; setPadding(a.dp(24), a.dp(20), a.dp(18), a.dp(8))
        addView(title); addView(a.spacer(1, 4)); addView(sub); addView(a.spacer(1, 12))
        addView(actions, lp(MATCH, WRAP)); addView(a.spacer(1, 10))
        val sv = ScrollView(a).apply { isVerticalScrollBarEnabled = false }
        sv.addView(list)
        addView(sv, lp(MATCH, 0, 1f))
    }

    private fun row(icon: String, name: String, info: String, onClick: () -> Unit, onLong: (() -> Unit)? = null): View {
        val c = a.card(a.accent)
        val r = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14)) }
        r.addView(a.iconView(icon, a.accent, 26), LinearLayout.LayoutParams(a.dp(26), a.dp(26)).apply { rightMargin = a.dp(18) })
        val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        col.addView(a.label(name, 17, C.TEXT, true)); col.addView(a.spacer(1, 3)); col.addView(a.label(info, 12, C.MUTED))
        r.addView(col, lp(0, WRAP, 1f))
        c.addView(r)
        c.setOnClickListener { onClick() }
        onLong?.let { c.setOnLongClickListener { _ -> it(); true } }
        c.layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = a.dp(8) }
        return c
    }

    override fun refresh() {
        list.removeAllViews(); actions.removeAllViews()
        val p = open
        if (p == null) {
            title.text = "Listas"; sub.text = "${a.store.playlists.size} listas"
            actions.addView(a.pill("＋ Nueva lista", a.accent, filled = true) {
                Dialogs.input(a, a.accent, "Nueva lista") { a.store.newPlaylist(it); refresh() } })
            if (a.store.playlists.isEmpty())
                list.addView(a.label("Aún no tienes listas. Crea una o guarda una carpeta como lista.", 15, C.MUTED))
            for (pl in a.store.playlists) {
                val n = a.store.videosOf(pl).size
                list.addView(row("☰", pl.name, "$n videos", { open = pl; refresh() }, {
                    Dialogs.choose(a, a.accent, pl.name, listOf("▶ Reproducir", "✎ Renombrar", "🗑 Eliminar")) { i ->
                        when (i) {
                            0 -> a.play(a.store.videosOf(pl), 0, pl.name)
                            1 -> Dialogs.input(a, a.accent, "Renombrar", pl.name) { pl.name = it; a.store.savePlaylists(); refresh() }
                            2 -> Dialogs.confirm(a, a.accent, "Eliminar lista", pl.name, "Eliminar") { a.store.deletePlaylist(pl); refresh() }
                        }
                    }
                }))
            }
            return
        }
        val vids = a.store.videosOf(p)
        title.text = p.name; sub.text = "${vids.size} videos · mantén presionado para mover o quitar"
        actions.addView(a.pill("← Listas", a.accent) { open = null; refresh() })
        actions.addView(a.spacer(8, 1))
        actions.addView(a.pill("▶ Reproducir", a.accent, filled = true) { a.play(vids, 0, p.name) })
        actions.addView(a.spacer(8, 1))
        actions.addView(a.pill("🔀 Aleatorio", a.accent) { a.prefs.shuffle = true; a.play(vids, 0, p.name) })
        actions.addView(a.spacer(8, 1))
        actions.addView(a.pill("＋ Añadir videos", a.accent) { addVideos(p) })
        vids.forEachIndexed { i, v ->
            list.addView(row("🎞", v.title, formatSize(v.size), { a.play(vids, i, p.name) }, {
                Dialogs.choose(a, a.accent, v.title, listOf("↑ Subir", "↓ Bajar", "✕ Quitar de la lista")) { k ->
                    val idx = p.items.indexOf(v.path)
                    when (k) {
                        0 -> if (idx > 0) { p.items.removeAt(idx); p.items.add(idx - 1, v.path) }
                        1 -> if (idx in 0 until p.items.size - 1) { p.items.removeAt(idx); p.items.add(idx + 1, v.path) }
                        2 -> p.items.remove(v.path)
                    }
                    a.store.savePlaylists(); refresh()
                }
            }))
        }
    }

    /** Añade por carpeta: elige carpeta y se agregan todos sus videos (con subcarpetas). */
    private fun addVideos(p: Playlist) {
        Dialogs.pickFolder(a, a.accent, "Añadir carpeta a la lista") { folder ->
            Thread {
                val l = Scanner.scan(a, a.prefs, Scanner.Handle(), listOf(folder)).sortedBy { it.path }
                a.runOnUiThread { a.store.addToPlaylist(p, l.map { it.path }); a.toast("${l.size} videos añadidos"); refresh() }
            }.start()
        }
    }
}
