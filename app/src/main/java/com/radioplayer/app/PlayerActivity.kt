package com.radioplayer.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.*
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

class PlayerActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var player: ExoPlayer
    private lateinit var pv: PlayerView
    private lateinit var root: FrameLayout
    private lateinit var controls: View
    private lateinit var titleTv: TextView
    private lateinit var posTv: TextView
    private lateinit var durTv: TextView
    private lateinit var seek: SeekBar
    private lateinit var playBtn: TextView
    private lateinit var repeatBtn: TextView
    private lateinit var shuffleBtn: TextView
    private lateinit var speedBtn: TextView
    private lateinit var fitBtn: TextView
    private lateinit var toastTv: TextView
    private var queuePanel: View? = null
    private var accent = 0
    private val h = Handler(Looper.getMainLooper())
    private var dragging = false
    private var shown = true
    private var order = ArrayList<Int>()       // orden de reproducción (para aleatorio)
    private var orderPos = 0
    private val speeds = floatArrayOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

    private val hideRun = Runnable { setControls(false) }
    private val tick = object : Runnable {
        override fun run() {
            updateProgress(); h.postDelayed(this, 500)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = (application as App).store.prefs
        accent = prefs.accent
        if (Queue.items.isEmpty()) { finish(); return }

        player = ExoPlayer.Builder(this, DefaultRenderersFactory(this)
            .setEnableDecoderFallback(true)).build().apply {
            playWhenReady = true
            setPlaybackSpeed(prefs.speed)
        }
        if (prefs.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        root = FrameLayout(this).apply { setBackgroundColor(0xFF000000.toInt()) }
        pv = PlayerView(this).apply {
            useController = false
            player = this@PlayerActivity.player
            setShutterBackgroundColor(0xFF000000.toInt())
        }
        root.addView(pv, FrameLayout.LayoutParams(MATCH, MATCH))
        applyFit()

        controls = buildControls()
        root.addView(controls, FrameLayout.LayoutParams(MATCH, MATCH))

        toastTv = label("", 18, C.TEXT, true).apply {
            background = rounded(0xCC000000.toInt(), dp(14).toFloat())
            setPadding(dp(18), dp(10), dp(18), dp(10)); visibility = View.GONE
        }
        root.addView(toastTv, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER_HORIZONTAL or Gravity.TOP).apply { topMargin = dp(80) })
        setContentView(root)
        hideSystemUi()

        setupGestures()
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(p: Boolean) { playBtn.setGlyphText(if (p) "❚❚" else "▶", 0xFF0B0D12.toInt()); if (p) scheduleHide() }
            override fun onPlaybackStateChanged(s: Int) { if (s == Player.STATE_ENDED) onEnded() }
            override fun onPlayerError(e: PlaybackException) {
                flash("No se puede reproducir · saltando"); h.postDelayed({ next(false) }, 900)
            }
        })

        buildOrder()
        playIndex(orderPos)
        h.post(tick)
    }

    // ---------- cola / orden ----------
    private fun buildOrder() {
        order = ArrayList((0 until Queue.items.size).toList())
        orderPos = Queue.index.coerceIn(0, Queue.items.size - 1)
        if (prefs.shuffle) shuffleKeepingCurrent()
    }

    private fun shuffleKeepingCurrent() {
        val cur = order[orderPos]
        order.shuffle()
        order.remove(cur); order.add(0, cur); orderPos = 0
    }

    private fun playIndex(pos: Int) {
        if (pos !in order.indices) return
        saveCurrentPos()
        orderPos = pos
        val path = Queue.items[order[pos]]
        titleTv.text = path.substringAfterLast('/').substringBeforeLast('.')
        player.setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(java.io.File(path))))
        player.prepare()
        if (prefs.resume) {
            val p = prefs.getPos(path)
            if (p > 5000) { player.seekTo(p); flash("Reanudando en ${formatTime(p)}") }
        }
        prefs.lastPath = path
        refreshFav()
        player.play()
    }

    private fun saveCurrentPos() {
        if (orderPos !in order.indices || !::player.isInitialized) return
        val path = Queue.items[order[orderPos]]
        val d = player.duration
        val p = player.currentPosition
        if (d > 0 && p > 5000 && p < d - 10000) prefs.savePos(path, p, d) else prefs.savePos(path, 0, d)
    }

    private fun next(userAction: Boolean = true) {
        when {
            orderPos + 1 < order.size -> playIndex(orderPos + 1)
            prefs.repeatMode == 1 || userAction -> { if (prefs.shuffle) shuffleKeepingCurrent(); playIndex(if (prefs.shuffle) 0 else 0) }
            else -> flash("Fin de la lista")
        }
    }

    private fun prev() {
        if (player.currentPosition > 3000) { player.seekTo(0); return }
        if (orderPos > 0) playIndex(orderPos - 1) else player.seekTo(0)
    }

    private fun onEnded() {
        Queue.items.getOrNull(order[orderPos])?.let { prefs.savePos(it, 0) }
        when {
            prefs.repeatMode == 2 -> { player.seekTo(0); player.play() }
            !prefs.autoNext -> { setControls(true) }
            orderPos + 1 < order.size -> playIndex(orderPos + 1)
            prefs.repeatMode == 1 -> playIndex(0)
            else -> { setControls(true); flash("Fin de la lista") }
        }
    }

    // ---------- controles ----------
    private lateinit var favBtn: TextView

    private fun buildControls(): View {
        val c = FrameLayout(this)
        // degradados finos arriba y abajo (el centro queda libre para ver el video)
        val top = View(this).apply { background = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xB3000000.toInt(), 0)) }
        val bot = View(this).apply { background = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP, intArrayOf(0xE6000000.toInt(), 0)) }
        c.addView(top, FrameLayout.LayoutParams(MATCH, dp(84), Gravity.TOP))
        c.addView(bot, FrameLayout.LayoutParams(MATCH, dp(150), Gravity.BOTTOM))

        // ---- barra superior: volver, título, favorito, cola ----
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(16), 0) }
        bar.addView(iconBtn("←", accent) { finish() })
        bar.addView(spacer(12, 1))
        titleTv = label("", 17, C.TEXT, true)
        bar.addView(titleTv, lp(0, WRAP, 1f))
        favBtn = iconBtn("♡", accent) { toggleFav() }
        bar.addView(favBtn); bar.addView(spacer(8, 1))
        bar.addView(iconBtn("☰ Cola", accent) { toggleQueue() })
        c.addView(bar, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.TOP))

        // ---- barra inferior: progreso + transporte + extras (todo en 2 filas finas) ----
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), 0, dp(20), dp(8)) }
        val prog = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        posTv = label("00:00", 12, C.TEXT); durTv = label("00:00", 12, C.MUTED)
        seek = SeekBar(this).apply {
            max = 1000
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accent)
            progressBackgroundTintList = ColorStateList.valueOf(0x55FFFFFF)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, p: Int, user: Boolean) {
                    if (user && player.duration > 0) posTv.text = formatTime(player.duration * p / 1000)
                }
                override fun onStartTrackingTouch(s: SeekBar) { dragging = true; h.removeCallbacks(hideRun) }
                override fun onStopTrackingTouch(s: SeekBar) {
                    if (player.duration > 0) player.seekTo(player.duration * s.progress / 1000)
                    dragging = false; scheduleHide()
                }
            })
        }
        prog.addView(posTv); prog.addView(seek, lp(0, WRAP, 1f)); prog.addView(durTv)
        bottom.addView(prog, lp(MATCH, WRAP))

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val step = prefs.seekStepSec
        row.addView(iconBtn("⏮", accent) { prev() }); row.addView(spacer(6, 1))
        row.addView(iconBtn("⟲ $step", accent) { seekBy(-step * 1000L) }); row.addView(spacer(6, 1))
        playBtn = iconBtn("❚❚", accent, 0xFF0B0D12.toInt(), 24) { togglePlay() }.apply {
            background = gradientBtn(accent, 14); minWidth = dp(64); setGlyphText("❚❚", 0xFF0B0D12.toInt()) }
        row.addView(playBtn); row.addView(spacer(6, 1))
        row.addView(iconBtn("$step ⟳", accent) { seekBy(step * 1000L) }); row.addView(spacer(6, 1))
        row.addView(iconBtn("⏭", accent) { next() })
        row.addView(View(this), lp(0, 1, 1f))
        shuffleBtn = iconBtn("🔀", accent) { prefs.shuffle = !prefs.shuffle; refreshExtras()
            val cur = order[orderPos]; if (prefs.shuffle) shuffleKeepingCurrent() else { order = ArrayList((0 until Queue.items.size).toList()); orderPos = cur }
            flash(if (prefs.shuffle) "Aleatorio activado" else "Aleatorio desactivado") }
        repeatBtn = iconBtn("🔁", accent) { prefs.repeatMode = (prefs.repeatMode + 1) % 3; refreshExtras()
            flash(listOf("Sin repetir", "Repetir lista", "Repetir video")[prefs.repeatMode]) }
        speedBtn = iconBtn("⏱ 1x", accent) { cycleSpeed() }
        fitBtn = iconBtn("⛶", accent) { prefs.fitMode = (prefs.fitMode + 1) % 3; applyFit(); refreshExtras()
            flash(listOf("Ajustar", "Llenar pantalla", "Zoom")[prefs.fitMode]) }
        for (v in listOf(shuffleBtn, repeatBtn, speedBtn, fitBtn)) { row.addView(spacer(6, 1)); row.addView(v) }
        bottom.addView(row, lp(MATCH, WRAP))
        c.addView(bottom, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        refreshExtras()
        return c
    }

    private fun currentPath(): String? = order.getOrNull(orderPos)?.let { Queue.items.getOrNull(it) }

    private fun toggleFav() {
        val p = currentPath() ?: return
        val on = prefs.toggleFav(p); refreshFav()
        flash(if (on) "Añadido a favoritos" else "Quitado de favoritos")
    }

    private fun refreshFav() {
        val on = currentPath()?.let { prefs.isFav(it) } == true
        favBtn.setGlyphText(if (on) "♥" else "♡", if (on) accent else C.TEXT)
    }

    private fun refreshExtras() {
        shuffleBtn.setGlyphText("🔀", if (prefs.shuffle) accent else C.TEXT)
        repeatBtn.setGlyphText(if (prefs.repeatMode == 2) "🔂" else "🔁", if (prefs.repeatMode > 0) accent else C.TEXT)
        speedBtn.setGlyphText("⏱ ${prefs.speed}x", if (prefs.speed != 1f) accent else C.TEXT)
        fitBtn.setGlyphText("⛶", if (prefs.fitMode != 0) accent else C.TEXT)
    }

    private fun applyFit() {
        pv.resizeMode = when (prefs.fitMode) {
            1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
    }

    private fun cycleSpeed() {
        val i = speeds.indexOfFirst { it == prefs.speed }
        prefs.speed = speeds[(i + 1) % speeds.size]
        player.setPlaybackSpeed(prefs.speed); refreshExtras(); flash("Velocidad ${prefs.speed}x")
    }

    private fun togglePlay() { if (player.isPlaying) player.pause() else player.play(); scheduleHide() }

    private fun seekBy(ms: Long) {
        val t = (player.currentPosition + ms).coerceIn(0, if (player.duration > 0) player.duration else Long.MAX_VALUE)
        player.seekTo(t)
        flash((if (ms > 0) "+" else "-") + "${kotlin.math.abs(ms) / 1000}s · ${formatTime(t)}")
        scheduleHide()
    }

    private fun updateProgress() {
        if (dragging) return
        val d = player.duration
        val p = player.currentPosition
        if (d > 0) { seek.progress = (p * 1000 / d).toInt(); durTv.text = formatTime(d) }
        posTv.text = formatTime(p)
    }

    // ---------- cola ----------
    private fun toggleQueue() {
        queuePanel?.let { root.removeView(it); queuePanel = null; return }
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xF2101319.toInt()); setPadding(dp(16), dp(16), dp(16), dp(16)) }
        panel.addView(label("En cola · ${Queue.items.size} videos", 18, C.TEXT, true))
        panel.addView(spacer(1, 10))
        val lv = ListView(this).apply { divider = null; selector = android.graphics.drawable.ColorDrawable(0x22FFFFFF) }
        lv.adapter = object : BaseAdapter() {
            override fun getCount() = order.size
            override fun getItem(i: Int) = Queue.items[order[i]]
            override fun getItemId(i: Int) = i.toLong()
            override fun getView(i: Int, v: View?, p: ViewGroup?): View {
                val t = (v as? TextView) ?: label("", 16).apply { setPadding(dp(12), dp(14), dp(12), dp(14)) }
                val name = getItem(i).substringAfterLast('/').substringBeforeLast('.')
                t.text = name; t.typeface = if (i == orderPos) Fonts.bold else Fonts.regular
                t.setTextColor(if (i == orderPos) accent else C.TEXT)
                return t
            }
        }
        lv.setOnItemClickListener { _, _, i, _ -> playIndex(i); toggleQueue() }
        lv.setSelection(orderPos)
        panel.addView(lv, lp(MATCH, 0, 1f))
        root.addView(panel, FrameLayout.LayoutParams(dp(420), MATCH, Gravity.END))
        queuePanel = panel
        h.removeCallbacks(hideRun)
    }

    // ---------- gestos y teclas ----------
    @SuppressLint("ClickableViewAccessibility")
    private fun setupGestures() {
        val gd = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean { setControls(!shown); return true }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (e.x < root.width / 2f) seekBy(-prefs.seekStepSec * 1000L) else seekBy(prefs.seekStepSec * 1000L)
                return true
            }
        })
        pv.setOnTouchListener { _, e -> gd.onTouchEvent(e); true }
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (e.action == KeyEvent.ACTION_DOWN) {
            when (e.keyCode) {
                KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_CHANNEL_UP -> { next(); return true }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_CHANNEL_DOWN -> { prev(); return true }
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> { togglePlay(); return true }
                KeyEvent.KEYCODE_MEDIA_PLAY -> { player.play(); return true }
                KeyEvent.KEYCODE_MEDIA_PAUSE -> { player.pause(); return true }
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { seekBy(prefs.seekStepSec * 1000L); return true }
                KeyEvent.KEYCODE_MEDIA_REWIND -> { seekBy(-prefs.seekStepSec * 1000L); return true }
            }
            if (!shown && queuePanel == null) {
                when (e.keyCode) {
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { seekBy(prefs.seekStepSec * 1000L); return true }
                    KeyEvent.KEYCODE_DPAD_LEFT -> { seekBy(-prefs.seekStepSec * 1000L); return true }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_SPACE -> { togglePlay(); setControls(true); return true }
                    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> { setControls(true); return true }
                }
            } else scheduleHide()
        }
        return super.dispatchKeyEvent(e)
    }

    override fun onBackPressed() {
        if (queuePanel != null) toggleQueue() else super.onBackPressed()
    }

    private fun setControls(show: Boolean) {
        shown = show
        controls.animate().alpha(if (show) 1f else 0f).setDuration(150).withEndAction {
            controls.visibility = if (show) View.VISIBLE else View.INVISIBLE
        }.start()
        if (show) { controls.visibility = View.VISIBLE; scheduleHide(); playBtn.requestFocus() }
        else queuePanel?.let { root.removeView(it); queuePanel = null }
    }

    private fun scheduleHide() {
        h.removeCallbacks(hideRun)
        if (player.isPlaying && queuePanel == null && prefs.controlsHideSec > 0)
            h.postDelayed(hideRun, prefs.controlsHideSec * 1000L)
    }

    private fun flash(msg: String) {
        toastTv.text = msg; toastTv.visibility = View.VISIBLE
        h.removeCallbacks(hideToast); h.postDelayed(hideToast, 1300)
    }
    private val hideToast = Runnable { toastTv.visibility = View.GONE }

    private fun hideSystemUi() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }

    override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) hideSystemUi() }
    override fun onPause() { super.onPause(); saveCurrentPos(); player.pause() }
    override fun onDestroy() {
        h.removeCallbacksAndMessages(null)
        saveCurrentPos(); player.release(); super.onDestroy()
    }
}
