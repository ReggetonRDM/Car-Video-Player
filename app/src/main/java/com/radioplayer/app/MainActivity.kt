package com.radioplayer.app

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

interface Page {
    val view: View
    fun refresh()
    /** Atrás dentro de la pantalla (subir de carpeta...). true = lo manejó la página. */
    fun onBack(): Boolean = false
    /** Se llama al cambiar columnas/vista para recrear adaptadores. */
    fun rebuild() {}
}

class MainActivity : Activity() {
    lateinit var store: Store
    val prefs get() = store.prefs
    var accent = 0
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var content: FrameLayout
    private lateinit var statusTv: TextView
    private val pages = ArrayList<Page>()
    private val navBtns = ArrayList<TextView>()
    private var names: List<Pair<String, String>> = emptyList()
    private var current = 0
    @Volatile private var scanning = false
    private var handle: Scanner.Handle? = null

    private val mediaReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_MEDIA_MOUNTED && prefs.scanOnUsb) {
                toast("Dispositivo conectado · escaneando"); ui.postDelayed({ startScan() }, 1500)
            } else if (i.action == Intent.ACTION_MEDIA_UNMOUNTED || i.action == Intent.ACTION_MEDIA_REMOVED ||
                i.action == Intent.ACTION_MEDIA_EJECT) {
                ui.postDelayed({ startScan() }, 800)
            }
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        store = (application as App).store
        accent = prefs.accent
        buildShell()
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED); addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_REMOVED); addAction(Intent.ACTION_MEDIA_EJECT)
            addDataScheme("file")
        }
        registerReceiver(mediaReceiver, f)
        show(0)
        if (hasStoragePermission()) {
            if (prefs.scanOnStart || store.videos.isEmpty()) startScan()
        } else askPermission()
    }

    // ---------- estructura: riel lateral + contenido ----------
    private fun buildShell() {
        val t = Themes.cur
        val root = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR, intArrayOf(t.bgTop, t.bgBottom)) }
        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(C.SURFACE)
            setPadding(dp(8), dp(12), dp(8), dp(10))
        }
        val logo = android.widget.ImageView(this).apply {
            setImageResource(R.drawable.logo); adjustViewBounds = true; scaleType = android.widget.ImageView.ScaleType.FIT_CENTER }
        rail.addView(logo, lp(MATCH, dp(60)).apply { bottomMargin = dp(12) })

        pages += PageLibrary(this); pages += PageFolders(this)
        pages += PageFavorites(this); pages += PagePlaylists(this); pages += PageSettings(this)
        names = listOf("▦" to "Biblioteca", "▤" to "Carpetas", "♥" to "Favoritos", "☰" to "Listas", "⚙" to "Ajustes")
        names.forEachIndexed { i, n ->
            val t = TextView(this).apply {
                gravity = Gravity.CENTER; typeface = Fonts.semi; includeFontPadding = false
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11f)
                setPadding(0, dp(9), 0, dp(9)); isFocusable = true; isClickable = true
                setNav(n.first, n.second, C.TEXT); background = stateBg(C.SURFACE, accent, 14)
                setOnClickListener { show(i) }
            }
            navBtns += t
            rail.addView(t, lp(MATCH, WRAP).apply { bottomMargin = dp(6) })
        }
        rail.addView(View(this), lp(1, 0, 1f))
        statusTv = label("", 10, C.MUTED).apply { maxLines = 2; gravity = Gravity.CENTER }
        rail.addView(statusTv)
        root.addView(rail, lp(dp(VideoAdapter.RAIL_DP), MATCH))

        content = FrameLayout(this)
        root.addView(content, lp(0, MATCH, 1f))
        setContentView(root)
    }

    fun show(i: Int) {
        current = i
        content.removeAllViews()
        content.addView(pages[i].view, FrameLayout.LayoutParams(MATCH, MATCH))
        pages[i].refresh()
        navBtns.forEachIndexed { k, t ->
            val fg = if (k == i) 0xFF0B0D12.toInt() else C.TEXT
            t.setNav(names[k].first, names[k].second, fg)
            t.background = if (k == i) gradientBtn(accent) else stateBg(C.SURFACE, accent)
        }
        pages[i].view.requestFocus()
    }

    fun relayout() { pages.forEach { it.rebuild() }; refreshAll() }

    fun refreshAll() { pages.forEach { it.refresh() }; updateStatus() }

    private fun updateStatus() {
        statusTv.text = if (scanning) "Escaneando…" else "${store.videos.size}\nvideos"
    }

    // ---------- escaneo ----------
    fun startScan() {
        if (scanning) { handle?.cancel() }
        if (!hasStoragePermission()) { askPermission(); return }
        scanning = true
        val hd = Scanner.Handle(); handle = hd
        statusTv.text = "Escaneando…"
        Thread {
            var last = 0L
            val result = Scanner.scan(this, prefs, hd, null) { n ->
                val now = System.currentTimeMillis()
                if (now - last > 250) { last = now; ui.post { statusTv.text = "Escaneando… $n" } }
            }
            ui.post {
                if (!hd.cancelled.get()) {
                    store.setLibrary(result)
                    scanning = false
                    refreshAll()
                    toast("${result.size} videos encontrados")
                }
            }
        }.start()
    }

    // ---------- reproducir ----------
    fun play(list: List<Video>, index: Int, title: String = "") {
        if (list.isEmpty()) { toast("No hay videos"); return }
        Queue.items = list.map { it.path }; Queue.index = index; Queue.title = title
        startActivity(Intent(this, PlayerActivity::class.java))
    }

    // ---------- permisos ----------
    private fun hasReadPerm() = Build.VERSION.SDK_INT < 23 ||
        checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    private fun isAllFiles() = Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()
    /** Verdad real: ¿podemos listar la memoria interna? (los indicadores de permiso a veces mienten en radios) */
    fun storageReadable(): Boolean = try { Environment.getExternalStorageDirectory().listFiles() != null } catch (e: Exception) { false }
    fun hasStoragePermission(): Boolean = hasReadPerm() || isAllFiles() || storageReadable()

    fun askPermission() {
        when {
            // 1) permiso normal de lectura (funciona en Android 6-10 y en 11+ para apps de modo clásico)
            Build.VERSION.SDK_INT >= 23 && !hasReadPerm() ->
                requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE), 7)
            // 2) si aún no se puede leer, "Acceso a todos los archivos" (Android 11+)
            Build.VERSION.SDK_INT >= 30 && !isAllFiles() && !storageReadable() -> {
                toast("Activa 'Permitir acceso a todos los archivos' para Car Video Player")
                try { startActivityForResult(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName")), 7) }
                catch (e: Exception) { try { startActivityForResult(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION), 7) }
                    catch (e2: Exception) { toast("Abre Ajustes de Android > Apps > Car Video Player > Permisos y concede Archivos") } }
            }
            else -> { toast(if (storageReadable()) "Permiso correcto" else "Android bloquea la lectura. Mira Ajustes > Diagnóstico"); refreshAll() }
        }
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, r: IntArray) {
        if (rc != 7) return
        refreshAll()
        if (storageReadable()) startScan()
        else if (Build.VERSION.SDK_INT >= 30) askPermission()          // pasa al paso 2
        else toast("Sin permiso no se pueden buscar videos")
    }

    override fun onActivityResult(rc: Int, res: Int, d: Intent?) {
        if (rc == 7) { refreshAll(); if (storageReadable()) startScan() }
    }

    override fun onBackPressed() {
        if (pages.getOrNull(current)?.onBack() == true) return
        if (current != 0) { show(0); return }
        super.onBackPressed()
    }

    override fun onResume() { super.onResume(); updateStatus(); pages.getOrNull(current)?.refresh() }

    override fun onKeyDown(k: Int, e: KeyEvent): Boolean {
        if (k == KeyEvent.KEYCODE_MEDIA_PLAY && Queue.items.isNotEmpty()) {
            startActivity(Intent(this, PlayerActivity::class.java)); return true
        }
        return super.onKeyDown(k, e)
    }

    override fun onDestroy() { unregisterReceiver(mediaReceiver); handle?.cancel(); super.onDestroy() }
}
