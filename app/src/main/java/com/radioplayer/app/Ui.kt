package com.radioplayer.app

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Sistema de diseño mínimo: colores, tipografía y componentes (sin XML, sin librerías). */
object C {
    const val BG = 0xFF0B0D12.toInt()
    const val SURFACE = 0xE6141720.toInt()
    const val SURFACE2 = 0xF21C2029.toInt()
    const val STROKE = 0xFF2A2F3B.toInt()
    const val TEXT = 0xFFF2F3F5.toInt()
    const val MUTED = 0xFF8B93A3.toInt()
    const val DANGER = 0xFFE5594F.toInt()
}

/** Tipografía Inter incluida en assets (se ve igual en cualquier radio). */
object Fonts {
    lateinit var regular: Typeface; lateinit var semi: Typeface; lateinit var bold: Typeface
    fun init(c: Context) {
        fun f(n: String) = try { Typeface.createFromAsset(c.assets, "fonts/Inter-$n.otf") } catch (e: Exception) { Typeface.DEFAULT }
        regular = f("Regular"); semi = f("SemiBold"); bold = f("Bold")
    }
}

/** Glifos usados en los textos -> icono vectorial propio (los glifos Unicode fallan en muchas radios). */
object Icons {
    val map: Map<String, Int> = mapOf(
        "▶" to R.drawable.ic_play, "❚❚" to R.drawable.ic_pause, "⏮" to R.drawable.ic_prev, "⏭" to R.drawable.ic_next,
        "⟲" to R.drawable.ic_replay, "⟳" to R.drawable.ic_forward, "←" to R.drawable.ic_back, "↑" to R.drawable.ic_up,
        "↓" to R.drawable.ic_down, "↻" to R.drawable.ic_refresh, "＋" to R.drawable.ic_add, "⊘" to R.drawable.ic_block,
        "🗑" to R.drawable.ic_delete, "✎" to R.drawable.ic_edit, "✕" to R.drawable.ic_close, "🔀" to R.drawable.ic_shuffle,
        "🔁" to R.drawable.ic_repeat, "🔂" to R.drawable.ic_repeat_one, "⏱" to R.drawable.ic_speed, "⛶" to R.drawable.ic_fit,
        "☰" to R.drawable.ic_playlist, "▦" to R.drawable.ic_grid, "▤" to R.drawable.ic_folder, "⚙" to R.drawable.ic_settings,
        "⏏" to R.drawable.ic_usb, "▣" to R.drawable.ic_storage, "›" to R.drawable.ic_chevron, "🎞" to R.drawable.ic_movie,
        "⇅" to R.drawable.ic_sort, "▥" to R.drawable.ic_list, "⊕" to R.drawable.ic_add_list, "⌕" to R.drawable.ic_search,
        "✓" to R.drawable.ic_check, "ⓘ" to R.drawable.ic_info, "♥" to R.drawable.ic_heart, "♡" to R.drawable.ic_heart_outline, "⌄" to R.drawable.ic_expand
    )
    fun find(t: String): Pair<String, Int>? {
        for ((g, r) in map) if (t.startsWith(g)) return g to r
        return null
    }
    fun findEnd(t: String): Pair<String, Int>? {
        for ((g, r) in map) if (t.endsWith(g)) return g to r
        return null
    }
}

object Queue {
    var items: List<String> = emptyList()
    var index: Int = 0
    var title: String = ""
}

fun Context.dp(v: Int): Int = TypedValue.applyDimension(
    TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

fun Context.sp(v: Int): Float = v.toFloat()

fun rounded(color: Int, radius: Float, stroke: Int = 0, strokeW: Int = 0): GradientDrawable =
    GradientDrawable().apply {
        setColor(color); cornerRadius = radius
        if (stroke != 0) setStroke(strokeW, stroke)
    }

/** Fondo con estados: normal / enfocado (mando, volante) / presionado. */
fun Context.stateBg(normal: Int, accent: Int, radiusDp: Int = 14): StateListDrawable {
    val r = dp(radiusDp).toFloat()
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), rounded(C.SURFACE2, r, accent, dp(2)))
        addState(intArrayOf(android.R.attr.state_pressed), rounded(accent and 0x00FFFFFF or 0x40000000, r, accent, dp(1)))
        addState(intArrayOf(), rounded(normal, r))
    }
}

fun gradient(c1: Int, c2: Int, r: Float, o: android.graphics.drawable.GradientDrawable.Orientation =
    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT) =
    android.graphics.drawable.GradientDrawable(o, intArrayOf(c1, c2)).apply { cornerRadius = r }

/** Botón principal: degradado de acento, con aro al enfocar. */
fun Context.gradientBtn(accent: Int, radiusDp: Int = 14): StateListDrawable {
    val r = dp(radiusDp).toFloat(); val t = Themes.cur
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), gradient(t.accent, t.accent2, r).apply { setStroke(dp(3), 0xFFFFFFFF.toInt()) })
        addState(intArrayOf(android.R.attr.state_pressed), gradient(t.accent2, t.accent, r))
        addState(intArrayOf(), gradient(t.accent, t.accent2, r))
    }
}

fun Context.iconDrawable(res: Int, color: Int, sizeDp: Int): android.graphics.drawable.Drawable {
    val d = resources.getDrawable(res, null).mutate()
    d.setTint(color); d.setBounds(0, 0, dp(sizeDp), dp(sizeDp)); return d
}

fun Context.iconView(glyph: String, color: Int, sizeDp: Int = 24): android.widget.ImageView =
    android.widget.ImageView(this).apply {
        Icons.map[glyph]?.let { setImageResource(it) }
        setColorFilter(color)
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
    }

/** Texto con icono vectorial al inicio o al final (si lleva un glifo conocido). */
fun TextView.setGlyphText(raw: String, color: Int = currentTextColor) {
    val sz = (textSize / resources.displayMetrics.density * 1.25f).toInt().coerceIn(16, 30)
    val lead = Icons.find(raw)
    val rest = if (lead != null) raw.removePrefix(lead.first).trim() else raw
    val trail = if (rest.length > 1 || lead == null) Icons.findEnd(rest) else null
    val clean = (if (trail != null) rest.removeSuffix(trail.first) else rest).trim()
    text = clean
    compoundDrawablePadding = if (clean.isEmpty()) 0 else context.dp(8)
    val l = lead?.let { context.iconDrawable(it.second, color, sz) }
    val r = trail?.let { context.iconDrawable(it.second, color, sz) }
    setCompoundDrawables(l, null, r, null)
}

fun Context.label(text: String, size: Int = 15, color: Int = C.TEXT, bold: Boolean = false): TextView =
    TextView(this).apply {
        this.text = text; setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, size.toFloat())
        typeface = if (!bold) Fonts.regular else if (size >= 20) Fonts.bold else Fonts.semi
        if (size >= 24) letterSpacing = -0.01f
        includeFontPadding = false
        maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
    }

/** Botón de texto/ícono unicode, grande y enfocable. */
fun Context.pill(text: String, accent: Int, filled: Boolean = false, size: Int = 15, onClick: () -> Unit): TextView =
    TextView(this).apply {
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size.toFloat())
        val fg = if (filled) 0xFF0B0D12.toInt() else C.TEXT
        setTextColor(fg)
        typeface = Fonts.semi
        includeFontPadding = false
        setGlyphText(text, fg)
        setPadding(dp(18), dp(12), dp(18), dp(12))
        background = if (filled) rounded(accent, dp(14).toFloat()) else stateBg(C.SURFACE, accent)
        if (filled) background = gradientBtn(accent)
        isFocusable = true; isClickable = true
        setOnClickListener { onClick() }
    }

fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)
const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

/** Botón fino de icono (barra del reproductor): fondo translúcido, aro al enfocar. */
fun Context.iconBtn(glyph: String, accent: Int, tint: Int = C.TEXT, sizeDp: Int = 22, onClick: () -> Unit): TextView =
    TextView(this).apply {
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f); typeface = Fonts.semi; includeFontPadding = false
        setTextColor(tint)
        setPadding(dp(10), dp(8), dp(10), dp(8)); minHeight = dp(sizeDp + 16)
        background = stateBg(0x33FFFFFF, accent, 12)
        setGlyphText(glyph, tint)
        isFocusable = true; isClickable = true
        setOnClickListener { onClick() }
    }

/** Ítem de navegación: icono arriba y texto pequeño debajo. */
fun TextView.setNav(glyph: String, label: String, color: Int) {
    text = label; setTextColor(color)
    val res = Icons.map[glyph] ?: R.drawable.ic_grid
    setCompoundDrawables(null, context.iconDrawable(res, color, 24), null, null)
    compoundDrawablePadding = context.dp(4)
}

fun Context.spacer(wDp: Int, hDp: Int): View = View(this).apply {
    layoutParams = LinearLayout.LayoutParams(dp(wDp), dp(hDp))
}

fun Context.card(accent: Int): FrameLayout = FrameLayout(this).apply {
    background = stateBg(C.SURFACE, accent, 16)
    isFocusable = true; isClickable = true
}

fun Context.toast(msg: String) = android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
