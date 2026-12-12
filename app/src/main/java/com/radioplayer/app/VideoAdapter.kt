package com.radioplayer.app

import android.content.Context
import android.graphics.Outline
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/** Fila de carpeta dentro de la misma cuadrícula (explorador). */
class DirItem(
    val name: String, val sub: String, val icon: String = "▤", val dim: Boolean = false,
    val onClick: () -> Unit, val onLong: (() -> Unit)? = null, val onPlay: (() -> Unit)? = null,
    val tile: Boolean = false, val cover: String? = null      // tile = tarjeta de carpeta en cuadrícula
)

/**
 * Tarjetas estilo póster (Plex / Netflix): miniatura a sangre, degradado inferior, título, formato,
 * progreso y corazón de favorito. Puede mezclar filas de carpeta al inicio (explorador).
 */
class VideoAdapter(
    private val ctx: Context,
    private val accent: Int,
    var grid: Boolean,
    private val showThumbs: Boolean,
    private val prefs: Prefs,
    private val cardWidthDp: Int = 0,
    private val onFavChanged: () -> Unit = {},
    private val onClick: (Int) -> Unit,
    private val onLong: (Int) -> Unit
) : RecyclerView.Adapter<VideoAdapter.VH>() {

    private val colsN = columns(ctx, prefs)
    private val big = colsN <= 3
    /** Alto de tarjeta (dp): proporción 16:9 según cuántas columnas se eligieron. */
    private val cardH: Int = if (cardWidthDp > 0) (cardWidthDp * 0.5625f).toInt() else cardHeightDp(ctx, colsN)
    private val titleSp: Int = if (cardWidthDp > 0) 14 else when { colsN >= 7 -> 10; colsN == 6 -> 11; colsN == 5 -> 12; colsN == 4 -> 14; colsN == 3 -> 16; colsN == 2 -> 19; else -> 22 }
    fun cols() = colsN

    var items: List<Video> = emptyList()
    var dirs: List<DirItem> = emptyList()
    fun submit(l: List<Video>, d: List<DirItem> = emptyList()) { items = l; dirs = d; notifyDataSetChanged() }
    /** true = fila de ancho completo (las tarjetas de carpeta ocupan 1 columna) */
    fun isDir(pos: Int) = pos < dirs.size && !dirs[pos].tile

    class VH(val root: FrameLayout, val thumb: ImageView, val title: TextView, val sub: TextView,
             val badge: TextView?, val fill: View?, val rest: View?, val progress: View?,
             val heart: ImageView?, val play: ImageView?) : RecyclerView.ViewHolder(root)

    private fun roundClip(v: View, r: Float) {
        v.clipToOutline = true
        v.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, o: Outline) { o.setRoundRect(0, 0, view.width, view.height, r) }
        }
    }

    override fun getItemViewType(pos: Int) = if (pos < dirs.size) (if (dirs[pos].tile) 3 else 0) else if (grid) 1 else 2
    override fun getItemCount() = dirs.size + items.size

    private fun heartView(c: Context): ImageView = ImageView(c).apply {
        setPadding(c.dp(7), c.dp(7), c.dp(7), c.dp(7))
        background = rounded(0x77000000, c.dp(16).toFloat())
    }

    override fun onCreateViewHolder(p: ViewGroup, t: Int): VH = with(ctx) {
        val card = card(accent)
        val thumb = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(C.SURFACE2) }
        val title = label("", 15, C.TEXT, true)
        val sub = label("", 12, C.MUTED)
        when (t) {
            0 -> {   // carpeta
                card.layoutParams = RecyclerView.LayoutParams(MATCH, WRAP).apply { setMargins(dp(6), dp(4), dp(6), dp(4)) }
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), dp(10), dp(12), dp(10)) }
                val ic = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
                row.addView(ic, LinearLayout.LayoutParams(dp(26), dp(26)).apply { rightMargin = dp(16) })
                title.textSize = 16f
                val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                col.addView(title); col.addView(spacer(1, 2)); col.addView(sub)
                row.addView(col, lp(0, WRAP, 1f))
                val play = ImageView(this).apply { setImageResource(R.drawable.ic_play); setColorFilter(0xFF0B0D12.toInt())
                    setPadding(dp(8), dp(8), dp(8), dp(8)); background = gradientBtn(accent, 18); isFocusable = true; isClickable = true }
                row.addView(play, LinearLayout.LayoutParams(dp(38), dp(38)).apply { leftMargin = dp(10) })
                card.addView(row, FrameLayout.LayoutParams(MATCH, WRAP))
                VH(card, ic, title, sub, null, null, null, null, null, play)
            }
            3 -> {   // tarjeta de carpeta con portada
                val w = if (cardWidthDp > 0) dp(cardWidthDp) else MATCH
                card.layoutParams = RecyclerView.LayoutParams(w, dp(cardH)).apply { setMargins(dp(5), dp(5), dp(5), dp(5)) }
                roundClip(card, dp(16).toFloat())
                title.textSize = titleSp.toFloat(); sub.textSize = (titleSp - 3).coerceAtLeast(9).toFloat()
                card.addView(thumb, FrameLayout.LayoutParams(MATCH, MATCH))
                card.addView(View(this).apply { setBackgroundColor(0x55000000) }, FrameLayout.LayoutParams(MATCH, MATCH))
                val shade = View(this).apply { background = gradient(0x00000000, 0xEE000000.toInt(), 0f,
                    android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM) }
                card.addView(shade, FrameLayout.LayoutParams(MATCH, dp(80), Gravity.BOTTOM))
                val fi = ImageView(this).apply { setImageResource(R.drawable.ic_folder); setColorFilter(accent)
                    setPadding(dp(6), dp(6), dp(6), dp(6)); background = rounded(0x88000000.toInt(), dp(16).toFloat()) }
                card.addView(fi, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.TOP or Gravity.START).apply { setMargins(dp(8), dp(8), 0, 0) })
                val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(52), dp(11)) }
                title.maxLines = 2; title.setTextColor(0xFFFFFFFF.toInt()); sub.setTextColor(0xCCFFFFFF.toInt())
                info.addView(title); info.addView(spacer(1, 2)); info.addView(sub)
                card.addView(info, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
                val play = ImageView(this).apply { setImageResource(R.drawable.ic_play); setColorFilter(0xFF0B0D12.toInt())
                    setPadding(dp(8), dp(8), dp(8), dp(8)); background = gradientBtn(accent, 18); isFocusable = true; isClickable = true }
                card.addView(play, FrameLayout.LayoutParams(dp(36), dp(36), Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dp(8), dp(8)) })
                VH(card, thumb, title, sub, null, null, null, null, null, play)
            }
            1 -> {   // póster
                val w = if (cardWidthDp > 0) dp(cardWidthDp) else MATCH
                card.layoutParams = RecyclerView.LayoutParams(w, dp(cardH)).apply { setMargins(dp(5), dp(5), dp(5), dp(5)) }
                roundClip(card, dp(16).toFloat())
                title.textSize = titleSp.toFloat(); sub.textSize = (titleSp - 3).coerceAtLeast(9).toFloat()
                card.addView(thumb, FrameLayout.LayoutParams(MATCH, MATCH))
                val shade = View(this).apply { background = gradient(0x00000000, 0xEE000000.toInt(), 0f,
                    android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM) }
                card.addView(shade, FrameLayout.LayoutParams(MATCH, (cardH * 0.65f).toInt().let { dp(it) }, Gravity.BOTTOM))
                val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(12), dp(11)) }
                title.maxLines = 2; title.setTextColor(0xFFFFFFFF.toInt()); sub.setTextColor(0xCCFFFFFF.toInt())
                info.addView(title); info.addView(spacer(1, 2)); info.addView(sub)
                card.addView(info, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
                val badge = label("", 11, 0xFF0B0D12.toInt(), true).apply {
                    background = rounded(accent, dp(8).toFloat()); setPadding(dp(8), dp(4), dp(8), dp(4)) }
                card.addView(badge, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END).apply { setMargins(0, dp(8), dp(8), 0) })
                val heart = heartView(this)
                card.addView(heart, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.TOP or Gravity.START).apply { setMargins(dp(8), dp(8), 0, 0) })
                val prog = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setBackgroundColor(0x66FFFFFF) }
                val fill = View(this).apply { setBackgroundColor(accent) }; val rest = View(this)
                prog.addView(fill, LinearLayout.LayoutParams(0, MATCH, 0f)); prog.addView(rest, LinearLayout.LayoutParams(0, MATCH, 1f))
                card.addView(prog, FrameLayout.LayoutParams(MATCH, dp(4), Gravity.BOTTOM))
                VH(card, thumb, title, sub, badge, fill, rest, prog, heart, null)
            }
            else -> {  // lista
                card.layoutParams = RecyclerView.LayoutParams(MATCH, WRAP).apply { setMargins(dp(6), dp(4), dp(6), dp(4)) }
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(10), dp(8), dp(10), dp(8)) }
                roundClip(thumb, dp(10).toFloat())
                row.addView(thumb, lp(dp(112), dp(63)))
                val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0) }
                info.addView(title); info.addView(spacer(1, 4)); info.addView(sub)
                row.addView(info, lp(0, WRAP, 1f))
                val heart = heartView(this)
                row.addView(heart, LinearLayout.LayoutParams(dp(36), dp(36)))
                card.addView(row, FrameLayout.LayoutParams(MATCH, WRAP))
                VH(card, thumb, title, sub, null, null, null, null, heart, null)
            }
        }
    }

    private fun paintHeart(h: ImageView, path: String) {
        val on = prefs.isFav(path)
        h.setImageResource(if (on) R.drawable.ic_heart else R.drawable.ic_heart_outline)
        h.setColorFilter(if (on) accent else 0xFFFFFFFF.toInt())
    }

    override fun onBindViewHolder(h: VH, i: Int) {
        if (i < dirs.size) {
            val d = dirs[i]
            h.title.text = d.name; h.sub.text = d.sub
            h.title.setTextColor(if (d.dim) C.MUTED else C.TEXT)
            if (d.tile) {
                h.thumb.clearColorFilter()
                if (showThumbs && d.cover != null) Thumbs.load(d.cover, h.thumb, big) else { h.thumb.tag = null; h.thumb.setImageDrawable(null) }
            } else {
                h.thumb.setImageResource(Icons.map[d.icon] ?: R.drawable.ic_folder)
                h.thumb.setColorFilter(if (d.dim) C.MUTED else accent)
            }
            h.root.setOnClickListener { d.onClick() }
            h.root.setOnLongClickListener { d.onLong?.invoke(); d.onLong != null }
            h.play?.visibility = if (d.onPlay != null) View.VISIBLE else View.GONE
            h.play?.setOnClickListener { d.onPlay?.invoke() }
            return
        }
        val v = items[i - dirs.size]
        h.title.text = v.title
        h.sub.text = "${formatSize(v.size)}  ·  ${v.folder.substringAfterLast('/')}"
        h.badge?.text = v.path.substringAfterLast('.', "").uppercase().take(4)
        h.heart?.let { hv ->
            paintHeart(hv, v.path)
            hv.setOnClickListener {
                val p = h.bindingAdapterPosition; if (p < 0) return@setOnClickListener
                val vid = items[p - dirs.size]
                prefs.toggleFav(vid.path); paintHeart(hv, vid.path); onFavChanged()
            }
        }
        if (h.progress != null) {
            val pos = prefs.getPos(v.path); val dur = prefs.getDur(v.path)
            val frac = if (pos > 0 && dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            h.progress.visibility = if (frac > 0f) View.VISIBLE else View.GONE
            (h.fill!!.layoutParams as LinearLayout.LayoutParams).weight = frac
            (h.rest!!.layoutParams as LinearLayout.LayoutParams).weight = 1f - frac
            h.progress.requestLayout()
        }
        if (showThumbs) Thumbs.load(v.path, h.thumb, big) else h.thumb.setImageDrawable(null)
        h.root.setOnClickListener { val p = h.bindingAdapterPosition; if (p >= 0) onClick(p - dirs.size) }
        h.root.setOnLongClickListener { val p = h.bindingAdapterPosition; if (p >= 0) onLong(p - dirs.size); true }
    }

    companion object {
        const val RAIL_DP = 84
        /** Columnas: la elegida en Ajustes (1-8) o automática según el ancho de la pantalla. */
        fun columns(ctx: Context, prefs: Prefs): Int {
            if (prefs.gridCols in 1..8) return prefs.gridCols
            val dm = ctx.resources.displayMetrics
            val w = dm.widthPixels / dm.density - RAIL_DP - 48
            return (w / 185f).toInt().coerceIn(2, 6)
        }
        fun cardHeightDp(ctx: Context, cols: Int): Int {
            val dm = ctx.resources.displayMetrics
            val w = (dm.widthPixels / dm.density - RAIL_DP - 32) / cols - 10
            return (w * 0.5625f).toInt().coerceIn(64, 360)
        }
        fun layout(ctx: Context, grid: Boolean, ad: VideoAdapter): RecyclerView.LayoutManager {
            if (!grid) return LinearLayoutManager(ctx)
            val n = ad.cols()
            return GridLayoutManager(ctx, n).apply {
                spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(p: Int) = if (ad.isDir(p)) n else 1
                }
            }
        }
    }
}
