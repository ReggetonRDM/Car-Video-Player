package com.radioplayer.app

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Ajustes con pestañas: Exploración, Reproducción, Apariencia, Datos, Acerca de. */
class PageSettings(private val a: MainActivity) : Page {
    private var tab = 0
    private var showHistory = false
    private val tabs = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
    private val body = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val names = listOf("Exploración", "Reproducción", "Apariencia", "Datos", "Acerca de")

    override val view: View = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL; setPadding(a.dp(24), a.dp(20), a.dp(18), a.dp(8))
        addView(a.label("Ajustes", 28, C.TEXT, true)); addView(a.spacer(1, 14))
        val hs = android.widget.HorizontalScrollView(a).apply { isHorizontalScrollBarEnabled = false }
        hs.addView(tabs); addView(hs, lp(MATCH, WRAP)); addView(a.spacer(1, 12))
        val sv = ScrollView(a).apply { isVerticalScrollBarEnabled = false }
        sv.addView(body); addView(sv, lp(MATCH, 0, 1f))
    }

    // ---------- componentes ----------
    private fun section(t: String) { body.addView(a.label(t.uppercase(), 12, a.accent, true).apply {
        letterSpacing = 0.15f; setPadding(a.dp(4), a.dp(16), 0, a.dp(8)) }) }

    private fun rowBase(title: String, desc: String?, right: View, onClick: (() -> Unit)?) {
        val c = a.card(a.accent)
        val r = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(a.dp(18), a.dp(14), a.dp(18), a.dp(14)) }
        val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        col.addView(a.label(title, 17, C.TEXT, true))
        if (desc != null) { col.addView(a.spacer(1, 3)); col.addView(a.label(desc, 12, C.MUTED).apply { maxLines = 5 }) }
        r.addView(col, lp(0, WRAP, 1f)); r.addView(right)
        c.addView(r)
        if (onClick != null) c.setOnClickListener { onClick() } else c.isClickable = false
        c.layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = a.dp(8) }
        body.addView(c)
    }

    private fun switchRow(title: String, desc: String?, get: () -> Boolean, set: (Boolean) -> Unit) {
        val tv = a.label("", 14, C.TEXT, true).apply { gravity = Gravity.CENTER; setPadding(a.dp(14), a.dp(6), a.dp(14), a.dp(6)) }
        fun paint() { val on = get(); tv.text = if (on) "ACTIVADO" else "APAGADO"
            tv.setTextColor(if (on) 0xFF14171F.toInt() else C.MUTED)
            tv.background = rounded(if (on) a.accent else C.SURFACE2, a.dp(20).toFloat()) }
        paint()
        rowBase(title, desc, tv) { set(!get()); paint() }
    }

    private fun choiceRow(title: String, desc: String?, opts: List<String>, get: () -> Int, set: (Int) -> Unit) {
        val tv = a.label(opts[get().coerceIn(opts.indices)], 15, a.accent, true)
        rowBase(title, desc, tv) { Dialogs.choose(a, a.accent, title, opts) { i -> set(i); tv.text = opts[i] } }
    }

    private fun actionRow(title: String, desc: String?, label: String, onClick: () -> Unit) {
        rowBase(title, desc, a.label("", 15, a.accent, true).apply { setGlyphText(label, a.accent) }, onClick)
    }

    // ---------- paneles ----------
    private fun panelScan() {
        section("Almacenamientos detectados")
        val vols = Scanner.volumes()
        for (v in vols) switchRow(v.label, v.path + if (v.readable) "" else "  ·  SIN ACCESO", { v.path !in a.prefs.disabledVolumes }) { on ->
            a.prefs.disabledVolumes = if (on) a.prefs.disabledVolumes - v.path else a.prefs.disabledVolumes + v.path }
        if (vols.isEmpty()) body.addView(a.label("Sin almacenamiento detectado. Conecta un pendrive y pulsa Escanear.", 14, C.MUTED))
        actionRow("Diagnóstico de almacenamiento", "Permiso, unidades detectadas y puntos de montaje", "ⓘ Ver") { diagnostics() }
        section("Carpetas adicionales a escanear")
        for (r in a.prefs.extraRoots.sorted()) actionRow(r.substringAfterLast('/'), r, "Quitar") {
            a.prefs.extraRoots = a.prefs.extraRoots - r; build() }
        actionRow("Añadir carpeta", "Para rutas que no se detectan solas", "＋ Elegir") {
            Dialogs.pickFolder(a, a.accent, "Carpeta a escanear") { a.prefs.extraRoots = a.prefs.extraRoots + it; build() } }
        section("Carpetas excluidas")
        for (r in a.prefs.excluded.sorted()) actionRow(r.substringAfterLast('/'), "$r  (incluye subcarpetas)", "Quitar") {
            a.prefs.excluded = a.prefs.excluded - r; build() }
        if (a.prefs.excluded.isEmpty()) body.addView(a.label("Ninguna carpeta excluida", 13, C.MUTED).apply { setPadding(a.dp(4), 0, 0, a.dp(8)) })
        actionRow("Excluir carpeta", "No se buscarán videos dentro de ella", "⊘ Elegir") {
            Dialogs.pickFolder(a, a.accent, "Carpeta a excluir") { a.prefs.excluded = a.prefs.excluded + it; build() } }
        section("Comportamiento")
        switchRow("Escanear al abrir", "Actualiza la biblioteca en segundo plano", { a.prefs.scanOnStart }) { a.prefs.scanOnStart = it }
        switchRow("Escanear al conectar USB", "Detecta pendrives automáticamente", { a.prefs.scanOnUsb }) { a.prefs.scanOnUsb = it }
        switchRow("Ignorar carpetas ocultas", "Las que empiezan con punto", { a.prefs.skipHidden }) { a.prefs.skipHidden = it }
        switchRow("Respetar .nomedia", "Omitir carpetas con archivo .nomedia", { a.prefs.respectNomedia }) { a.prefs.respectNomedia = it }
        choiceRow("Tamaño mínimo", "Ignora archivos más pequeños", listOf("Sin límite", "1 MB", "5 MB", "20 MB", "50 MB"),
            { listOf(0, 1, 5, 20, 50).indexOf(a.prefs.minSizeMb).coerceAtLeast(0) }) { a.prefs.minSizeMb = listOf(0, 1, 5, 20, 50)[it] }
        actionRow("Extensiones", a.prefs.extensions, "Editar") {
            Dialogs.input(a, a.accent, "Extensiones (separadas por coma)", a.prefs.extensions) { a.prefs.extensions = it; build() } }
        actionRow("Escanear ahora", "${a.store.videos.size} videos en la biblioteca", "↻ Escanear") { a.startScan() }
    }

    private fun diagnostics() {
        val sb = StringBuilder()
        sb.append("Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}) · ${android.os.Build.MODEL}\n")
        sb.append("Permiso de archivos: ${if (a.hasStoragePermission()) "CONCEDIDO" else "NO concedido"} · lectura real interna: ${if (a.storageReadable()) "SÍ" else "NO"}\n\nUnidades detectadas:\n")
        for (v in Scanner.volumes()) { val f = java.io.File(v.path); val n = try { f.listFiles()?.size } catch (e: Exception) { null }
            sb.append("• ${v.label}\n   ${v.path}  ·  existe=${f.exists()} dir=${f.isDirectory} leer=${f.canRead()} elementos=${n ?: "null"}\n") }
        sb.append("\nPuntos de montaje externos (/proc/mounts):\n")
        try {
            val l = java.io.File("/proc/mounts").readLines().filter { (it.contains(" /storage/") || it.contains(" /mnt/")) && !it.contains("emulated") }
            if (l.isEmpty()) sb.append("(ninguno visible)\n") else l.take(25).forEach { sb.append(it.take(110)).append('\n') }
        } catch (e: Exception) { sb.append("(no se puede leer: ${e.javaClass.simpleName})\n") }
        for (base in listOf("/storage", "/mnt/media_rw", "/mnt/usb_storage", "/mnt/usb")) {
            val k = java.io.File(base).list()
            sb.append("\n$base: ").append(if (k == null) "sin acceso / no existe" else k.joinToString(", ").ifEmpty { "(vacío)" })
        }
        Dialogs.info(a, a.accent, "Diagnóstico", sb.toString())
    }

    private fun panelPlay() {
        section("Controles")
        val steps = listOf(5, 10, 15, 30, 60)
        choiceRow("Salto adelantar / retroceder", "También con doble toque en la pantalla", steps.map { "$it s" },
            { steps.indexOf(a.prefs.seekStepSec).coerceAtLeast(0) }) { a.prefs.seekStepSec = steps[it] }
        choiceRow("Ocultar controles", "Tiempo sin tocar la pantalla", listOf("Nunca", "3 s", "4 s", "6 s", "10 s"),
            { listOf(0, 3, 4, 6, 10).indexOf(a.prefs.controlsHideSec).coerceAtLeast(0) }) { a.prefs.controlsHideSec = listOf(0, 3, 4, 6, 10)[it] }
        switchRow("Controles grandes", "Botones amplios para usar con el coche en marcha", { a.prefs.bigUi }) { a.prefs.bigUi = it }
        section("Reproducción")
        switchRow("Pasar al siguiente automáticamente", null, { a.prefs.autoNext }) { a.prefs.autoNext = it }
        switchRow("Reanudar donde lo dejaste", "Recuerda la posición de cada video", { a.prefs.resume }) { a.prefs.resume = it }
        choiceRow("Repetir", null, listOf("No repetir", "Repetir lista", "Repetir video"), { a.prefs.repeatMode }) { a.prefs.repeatMode = it }
        switchRow("Aleatorio", null, { a.prefs.shuffle }) { a.prefs.shuffle = it }
        val sp = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
        choiceRow("Velocidad", null, sp.map { "${it}x" }, { sp.indexOf(a.prefs.speed).coerceAtLeast(2) }) { a.prefs.speed = sp[it] }
        section("Pantalla")
        choiceRow("Ajuste de imagen", null, listOf("Ajustar", "Llenar pantalla", "Zoom"), { a.prefs.fitMode }) { a.prefs.fitMode = it }
        switchRow("Mantener pantalla encendida", null, { a.prefs.keepScreenOn }) { a.prefs.keepScreenOn = it }
    }

    private fun panelLook() {
        section("Interfaz")
        body.addView(a.label("Tema", 17, C.TEXT, true).apply { setPadding(a.dp(4), 0, 0, a.dp(10)) })
        val grid = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        var row: LinearLayout? = null
        Themes.all.forEachIndexed { i, t ->
            if (i % 5 == 0) { row = LinearLayout(a); grid.addView(row, lp(MATCH, WRAP).apply { bottomMargin = a.dp(6) }) }
            val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; isFocusable = true; isClickable = true
                setPadding(a.dp(5), a.dp(5), a.dp(5), a.dp(5))
                background = if (i == a.prefs.theme) rounded(0, a.dp(16).toFloat(), t.accent, a.dp(2)) else a.stateBg(0, a.accent) }
            val chip = android.view.View(a).apply { background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR, intArrayOf(t.bgTop, t.bgBottom, t.accent, t.accent2)).apply { cornerRadius = a.dp(12).toFloat() } }
            col.addView(chip, lp(MATCH, a.dp(46)))
            col.addView(a.spacer(1, 5)); col.addView(a.label(t.name, 11, C.TEXT).apply { gravity = Gravity.CENTER })
            col.setOnClickListener { a.prefs.theme = i; a.recreate() }
            row!!.addView(col, lp(0, WRAP, 1f).apply { rightMargin = a.dp(6) })
        }
        // la última fila se completa con huecos para que las tarjetas no se estiren
        (row?.childCount ?: 5).let { n -> if (n < 5) for (k in n until 5) row!!.addView(android.view.View(a), lp(0, 1, 1f).apply { rightMargin = a.dp(6) }) }
        body.addView(grid, lp(MATCH, WRAP)); body.addView(a.spacer(1, 10))
        section("Biblioteca")
        actionRow("Orden de los videos", "Criterio y dirección (también en el botón Orden de cada pantalla)", "⇅ " + a.store.sortLabel()) {
            Dialogs.sort(a) { a.refreshAll(); build() } }
        choiceRow("Vista de la biblioteca", "Todos los videos o agrupados por carpeta", listOf("Todos en orden", "Por carpetas"),
            { a.prefs.libMode }) { a.prefs.libMode = it }
        actionRow("Videos por fila", "Lista, automático o de 1 a 8 por fila (menos por fila = videos más grandes)", a.prefs.colsLabel()) {
            Dialogs.columns(a) { build() } }
        switchRow("Miniaturas", "Apágalas si la radio va lenta", { a.prefs.thumbs }) { a.prefs.thumbs = it; a.recreate() }
    }

    private fun panelData() {
        section("Datos")
        actionRow("Olvidar posiciones", "Borra el punto de reanudación de todos los videos", "Borrar") {
            a.prefs.clearPositions(); a.toast("Posiciones borradas") }
        actionRow("Vaciar biblioteca", "Se vuelve a crear con el siguiente escaneo", "Vaciar") {
            Dialogs.confirm(a, a.accent, "Vaciar biblioteca", "Se borrará la lista de videos conocidos.", "Vaciar") {
                a.store.setLibrary(emptyList()); a.refreshAll() } }
        actionRow("Restablecer ajustes", "Vuelve a los valores de fábrica", "Restablecer") {
            Dialogs.confirm(a, a.accent, "Restablecer ajustes", "Se perderán exclusiones y preferencias. Las listas se conservan.", "Restablecer") {
                a.prefs.reset(); a.recreate() } }
    }

    private fun panelAbout() {
        val ver = try { a.packageManager.getPackageInfo(a.packageName, 0).versionName } catch (e: Exception) { "?" }
        val logo = android.widget.ImageView(a).apply { setImageResource(R.drawable.logo); adjustViewBounds = true }
        val head = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, a.dp(8), 0, a.dp(18)) }
        head.addView(logo, lp(a.dp(150), a.dp(150)))
        head.addView(a.spacer(1, 12))
        head.addView(a.label("Car Video Player", 26, C.TEXT, true))
        head.addView(a.spacer(1, 4))
        head.addView(a.label("Versión $ver", 15, a.accent, true))
        body.addView(head, lp(MATCH, WRAP))
        section("Información")
        rowBase("Creador y propietario", "© 2026 RonnDu Corp. Todos los derechos reservados.", a.label("RonnDu Corp", 15, a.accent, true), null)
        rowBase("Motor", "Media3 ExoPlayer · reproductor de video ligero para radios Android", a.label("", 1), null)
        rowBase("Atajos de volante / teclado", "Play/Pausa, Siguiente, Anterior, Avance y Retroceso rápido; ◀ ▶ saltan con los controles ocultos", a.label("", 1), null)
        section("Versiones")
        val arrow = a.iconView("⌄", a.accent, 26).apply { rotation = if (showHistory) 180f else 0f }
        rowBase("Historial de versiones", if (showHistory) "Toca para ocultar" else "Toca para ver qué cambió en cada versión", arrow) {
            showHistory = !showHistory; build() }
        if (showHistory) for ((v, n) in Changelog.entries) rowBase("v$v", n, a.label("", 1), null)
    }

    private fun build() {
        tabs.removeAllViews(); body.removeAllViews()
        names.forEachIndexed { i, n ->
            val t = a.pill(n, a.accent, size = 15) { tab = i; build() }
            if (i == tab) { t.setTextColor(a.accent); t.background = rounded(C.SURFACE2, a.dp(14).toFloat(), a.accent, a.dp(1)) }
            tabs.addView(t); tabs.addView(a.spacer(8, 1))
        }
        when (tab) { 0 -> panelScan(); 1 -> panelPlay(); 2 -> panelLook(); 3 -> panelData(); else -> panelAbout() }
    }

    override fun refresh() { build() }
}
