package com.radioplayer.app

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import java.io.File

/** Favoritos: los videos marcados con ♥ en cualquier pantalla, en cuadrícula. */
class PageFavorites(private val a: MainActivity) : Page {
    private var shown: List<Video> = emptyList()
    private val rv = RecyclerView(a)
    private val count = a.label("", 14, C.MUTED)
    private val empty = a.label("Aún no hay favoritos. Toca el corazón de cualquier video para añadirlo.", 15, C.MUTED).apply {
        maxLines = 3; visibility = View.GONE }
    private lateinit var ad: VideoAdapter
    private val colsBtn = a.pill(a.prefs.colsLabel(), a.accent) { Dialogs.columns(a) }
    private val sortBtn = a.pill("⇅ Orden", a.accent) { Dialogs.sort(a) { a.refreshAll() } }

    override val view: View = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL; setPadding(a.dp(18), a.dp(18), a.dp(14), a.dp(6))
        val head = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
        val tcol = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        tcol.addView(a.label("Favoritos", 30, C.TEXT, true)); tcol.addView(a.spacer(1, 4)); tcol.addView(count)
        head.addView(tcol, lp(0, WRAP, 1f))
        head.addView(a.pill("▶ Reproducir todo", a.accent, filled = true) { a.prefs.shuffle = false; a.play(shown, 0, "Favoritos") })
        head.addView(a.spacer(8, 1))
        head.addView(a.pill("🔀", a.accent) { if (shown.isNotEmpty()) { a.prefs.shuffle = true; a.play(shown, shown.indices.random(), "Favoritos") } })
        head.addView(a.spacer(8, 1))
        head.addView(sortBtn)
        head.addView(a.spacer(8, 1))
        head.addView(colsBtn)
        addView(head, lp(MATCH, WRAP)); addView(a.spacer(1, 12))
        addView(empty); addView(rv, lp(MATCH, 0, 1f))
    }

    override fun rebuild() { build() }

    init { build() }

    private fun build() {
        ad = VideoAdapter(a, a.accent, true, a.prefs.thumbs, a.prefs, 0, onFavChanged = { rv.post { refresh() } },
            onClick = { i -> a.play(shown, i, "Favoritos") },
            onLong = { i -> Dialogs.addToList(a, listOf(shown[i].path)) })
        rv.layoutManager = VideoAdapter.layout(a, true, ad); rv.adapter = ad; rv.itemAnimator = null
    }

    override fun refresh() {
        val lib = a.store.videos.associateBy { it.path }
        shown = a.store.sorted(a.prefs.favorites.mapNotNull { p -> lib[p] ?: File(p).takeIf { it.isFile }?.let { a.store.videoFrom(it) } })
        sortBtn.setGlyphText("⇅ " + a.store.sortLabel(), C.TEXT)
        colsBtn.setGlyphText(a.prefs.colsLabel(), C.TEXT)
        ad.submit(shown)
        count.text = "${shown.size} videos"
        empty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
    }
}
