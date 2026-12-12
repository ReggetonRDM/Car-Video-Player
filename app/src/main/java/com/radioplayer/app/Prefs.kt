package com.radioplayer.app

import android.content.Context
import android.content.SharedPreferences

/** Ajustes persistentes. Un solo SharedPreferences, lectura en memoria. */
class Prefs(ctx: Context) {
    private val sp: SharedPreferences = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    init { Themes.cur = Themes.all[sp.getInt("theme", 0).coerceIn(Themes.all.indices)] }

    // --- Exploración ---
    var excluded: Set<String>
        get() = sp.getStringSet("excluded", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("excluded", HashSet(v)).apply()
    var extraRoots: Set<String>
        get() = sp.getStringSet("extraRoots", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("extraRoots", HashSet(v)).apply()
    var disabledVolumes: Set<String>
        get() = sp.getStringSet("disabledVolumes", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("disabledVolumes", HashSet(v)).apply()
    var scanOnStart by bool("scanOnStart", true)
    var scanOnUsb by bool("scanOnUsb", true)
    var skipHidden by bool("skipHidden", true)
    var respectNomedia by bool("respectNomedia", false)
    var minSizeMb by int("minSizeMb", 5)
    var extensions: String
        get() = sp.getString("ext", DEFAULT_EXT) ?: DEFAULT_EXT
        set(v) = sp.edit().putString("ext", v).apply()

    // --- Reproducción ---
    var seekStepSec by int("seekStep", 10)
    var autoNext by bool("autoNext", true)
    var resume by bool("resume", true)
    var repeatMode by int("repeat", 0)      // 0 no, 1 todo, 2 uno
    var shuffle by bool("shuffle", false)
    var speed by float("speed", 1f)
    var hwDecoder by bool("hw", true)
    var keepScreenOn by bool("keepOn", true)
    var autoPlayOnUsb by bool("autoPlayUsb", false)
    var controlsHideSec by int("hideSec", 4)
    var fitMode by int("fit", 0)            // 0 ajustar, 1 llenar, 2 zoom

    // --- Apariencia ---
    var theme: Int
        get() = sp.getInt("theme", 0).coerceIn(Themes.all.indices)
        set(v) { sp.edit().putInt("theme", v).apply(); Themes.cur = Themes.all[v] }
    val accent: Int get() = Themes.cur.accent
    var gridView by bool("grid", true)
    fun colsLabel(): String = if (!gridView) "▥ Lista" else "▦ " + (if (gridCols == 0) "Auto" else "$gridCols por fila")
    var gridCols by int("gridCols", 0)       // videos por fila: 0 = automático, 1..8
    var bigUi by bool("bigUi", true)        // controles grandes para uso en coche
    /** Orden: 0 nombre, 1 modificación, 2 añadido, 3 tamaño, 4 último reproducido, 5 carpeta */
    var sortMode by int("sort2", 0)
    var sortAsc by bool("sortAsc", true)
    var libMode by int("libMode", 0)        // 0 todos en orden, 1 por carpetas
    var thumbs by bool("thumbs", true)

    // --- Posiciones guardadas ---
    fun savePos(path: String, ms: Long, dur: Long = 0L) {
        val e = sp.edit().putLong("pos_$path", ms)
        if (dur > 0) e.putLong("dur_$path", dur)
        if (ms > 0) e.putLong("seen_$path", System.currentTimeMillis())
        e.apply()
    }
    fun getDur(path: String): Long = sp.getLong("dur_$path", 0L)
    fun getSeen(path: String): Long = sp.getLong("seen_$path", 0L)
    fun getPos(path: String): Long = sp.getLong("pos_$path", 0L)
    var lastPath: String?
        get() = sp.getString("lastPath", null)
        set(v) = sp.edit().putString("lastPath", v).apply()
    var lastQueueFolder: String?
        get() = sp.getString("lastFolder", null)
        set(v) = sp.edit().putString("lastFolder", v).apply()

    // --- Favoritos ---
    var favorites: Set<String>
        get() = sp.getStringSet("favs", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("favs", HashSet(v)).apply()
    fun isFav(path: String) = path in favorites
    fun toggleFav(path: String): Boolean {
        val f = HashSet(favorites); val on = if (path in f) { f.remove(path); false } else { f.add(path); true }
        favorites = f; return on
    }

    fun clearPositions() {
        val e = sp.edit()
        sp.all.keys.filter { it.startsWith("pos_") || it.startsWith("seen_") }.forEach { e.remove(it) }
        e.apply()
    }

    fun reset() { sp.edit().clear().apply(); Themes.cur = Themes.all[0] }

    private fun bool(k: String, d: Boolean) = object : kotlin.properties.ReadWriteProperty<Any?, Boolean> {
        override fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>) = sp.getBoolean(k, d)
        override fun setValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>, value: Boolean) =
            sp.edit().putBoolean(k, value).apply()
    }
    private fun int(k: String, d: Int) = object : kotlin.properties.ReadWriteProperty<Any?, Int> {
        override fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>) = sp.getInt(k, d)
        override fun setValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>, value: Int) =
            sp.edit().putInt(k, value).apply()
    }
    private fun float(k: String, d: Float) = object : kotlin.properties.ReadWriteProperty<Any?, Float> {
        override fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>) = sp.getFloat(k, d)
        override fun setValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>, value: Float) =
            sp.edit().putFloat(k, value).apply()
    }

    companion object {
        const val DEFAULT_EXT = "mp4,mkv,avi,mov,wmv,flv,webm,ts,m4v,3gp,mpg,mpeg,vob,divx,m2ts,mts"
    }
}
