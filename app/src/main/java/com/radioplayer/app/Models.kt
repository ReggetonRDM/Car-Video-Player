package com.radioplayer.app

import java.io.File

data class Video(
    val path: String,
    val size: Long,
    val modified: Long,
    val added: Long = 0L          // cuándo la app vio el archivo por primera vez
) {
    val file: File get() = File(path)
    /** Texto normalizado (sin tildes, minúsculas) para búsquedas. */
    val normTitle: String by lazy(LazyThreadSafetyMode.NONE) { normalizeText(title) }
    val norm: String by lazy(LazyThreadSafetyMode.NONE) { normalizeText(title + " " + folder.substringAfterLast('/')) }
    val title: String get() = path.substringAfterLast('/').substringBeforeLast('.')
    val folder: String get() = path.substringBeforeLast('/', "/")
}

private val MARKS = Regex("\\p{M}+")
/** "Película" -> "pelicula": la búsqueda ignora tildes, diéresis, ñ y mayúsculas. */
fun normalizeText(s: String): String =
    MARKS.replace(java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD), "").lowercase()

/** Orden natural: "Cap 2" va antes que "Cap 10". Se compara texto ya normalizado (sin tildes, minúsculas). */
fun naturalCompare(a: String, b: String): Int {
    var i = 0; var j = 0
    while (i < a.length && j < b.length) {
        val ca = a[i]; val cb = b[j]
        if (ca.isDigit() && cb.isDigit()) {
            var ie = i; while (ie < a.length && a[ie].isDigit()) ie++
            var je = j; while (je < b.length && b[je].isDigit()) je++
            val na = a.substring(i, ie).trimStart('0'); val nb = b.substring(j, je).trimStart('0')
            if (na.length != nb.length) return na.length - nb.length
            val c = na.compareTo(nb); if (c != 0) return c
            i = ie; j = je
        } else {
            if (ca != cb) return ca.compareTo(cb)
            i++; j++
        }
    }
    return (a.length - i) - (b.length - j)
}

data class Volume(val path: String, val label: String, val removable: Boolean, val readable: Boolean = true)

data class Playlist(val id: Long, var name: String, val items: MutableList<String>)

/** Carpeta con sus videos directos, para la vista de explorador. */
data class FolderNode(val path: String, val name: String, val videoCount: Int, val totalCount: Int)

fun formatTime(ms: Long): String {
    if (ms < 0) return "--:--"
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

fun formatSize(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0)
    b >= 1L shl 20 -> "%.0f MB".format(b / 1048576.0)
    else -> "%d KB".format(b / 1024)
}
