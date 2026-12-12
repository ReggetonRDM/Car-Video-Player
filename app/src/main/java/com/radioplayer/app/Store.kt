package com.radioplayer.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Biblioteca en memoria + caché en disco (arranque instantáneo) + listas de reproducción. */
class Store(private val ctx: Context) {
    val prefs = Prefs(ctx)
    @Volatile var videos: List<Video> = emptyList()
    val playlists = mutableListOf<Playlist>()

    private val libFile get() = File(ctx.filesDir, "library.json")
    private val plFile get() = File(ctx.filesDir, "playlists.json")
    private val addedFile get() = File(ctx.filesDir, "added.json")
    /** Fecha en que cada video se vio por primera vez (se conserva aunque desaparezca el pendrive). */
    private val addedMap = HashMap<String, Long>()

    fun load() {
        try {
            if (addedFile.exists()) {
                val o = JSONObject(addedFile.readText())
                for (k in o.keys()) addedMap[k] = o.getLong(k)
            }
        } catch (_: Exception) {}
        try {
            if (libFile.exists()) {
                val a = JSONArray(libFile.readText())
                val l = ArrayList<Video>(a.length())
                for (i in 0 until a.length()) {
                    val o = a.getJSONArray(i)
                    val path = o.getString(0)
                    l.add(Video(path, o.getLong(1), o.getLong(2), addedMap[path] ?: o.optLong(3, 0L)))
                }
                videos = l
            }
        } catch (_: Exception) {}
        try {
            if (plFile.exists()) {
                val a = JSONArray(plFile.readText())
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    val items = mutableListOf<String>()
                    val it = o.getJSONArray("items")
                    for (j in 0 until it.length()) items.add(it.getString(j))
                    playlists.add(Playlist(o.getLong("id"), o.getString("name"), items))
                }
            }
        } catch (_: Exception) {}
    }

    fun setLibrary(list: List<Video>) {
        val now = System.currentTimeMillis()
        var changed = false
        val merged = list.map { v ->
            var t = addedMap[v.path]
            if (t == null) { t = now; addedMap[v.path] = now; changed = true }
            Video(v.path, v.size, v.modified, t)
        }
        videos = sorted(merged)
        val snapshot = videos
        val addedCopy = if (changed) HashMap(addedMap) else null
        Thread {
            try {
                val a = JSONArray()
                for (v in snapshot) a.put(JSONArray().put(v.path).put(v.size).put(v.modified).put(v.added))
                libFile.writeText(a.toString())
                if (addedCopy != null) {
                    val o = JSONObject(); for ((k, t) in addedCopy) o.put(k, t)
                    addedFile.writeText(o.toString())
                }
            } catch (_: Exception) {}
        }.start()
    }

    /** Vuelve a ordenar la biblioteca con el criterio actual. */
    fun resort() { videos = sorted(videos) }

    /** Video construido desde un archivo del disco (pendrives sin indexar), con su fecha de añadido. */
    fun videoFrom(f: File): Video = Video(f.absolutePath, f.length(), f.lastModified(), addedMap[f.absolutePath] ?: f.lastModified())

    /** Comparador según Ajustes: criterio + ascendente/descendente (nombres: sin tildes y en orden natural). */
    fun comparator(): Comparator<Video> {
        val byName = Comparator<Video> { x, y -> naturalCompare(x.normTitle, y.normTitle) }
        val base: Comparator<Video> = when (prefs.sortMode) {
            1 -> compareBy<Video> { it.modified }.then(byName)
            2 -> compareBy<Video> { it.added }.thenBy { it.modified }.then(byName)
            3 -> compareBy<Video> { it.size }.then(byName)
            4 -> compareBy<Video> { prefs.getSeen(it.path) }.then(byName)
            5 -> Comparator<Video> { x, y -> naturalCompare(normalizeText(x.folder), normalizeText(y.folder)) }.then(byName)
            else -> byName
        }
        return if (prefs.sortAsc) base else Comparator<Video> { x, y -> base.compare(y, x) }   // sin Comparator.reversed (API < 24)
    }

    fun sorted(list: List<Video>): List<Video> = list.sortedWith(comparator())

    fun sortLabel(): String = SORT_SHORT[prefs.sortMode.coerceIn(SORT_SHORT.indices)] + if (prefs.sortAsc) " ↑" else " ↓"

    companion object {
        val SORT_NAMES = listOf("Nombre", "Fecha de modificación", "Fecha de añadido", "Tamaño", "Último visto", "Carpeta")
        val SORT_SHORT = listOf("Nombre", "Modificado", "Añadido", "Tamaño", "Visto", "Carpeta")
    }

    fun savePlaylists() {
        try {
            val a = JSONArray()
            for (p in playlists) {
                a.put(JSONObject().put("id", p.id).put("name", p.name).put("items", JSONArray(p.items)))
            }
            plFile.writeText(a.toString())
        } catch (_: Exception) {}
    }

    fun newPlaylist(name: String): Playlist {
        val p = Playlist(System.currentTimeMillis(), name, mutableListOf())
        playlists.add(p); savePlaylists(); return p
    }

    fun deletePlaylist(p: Playlist) { playlists.remove(p); savePlaylists() }

    fun addToPlaylist(p: Playlist, paths: List<String>) {
        for (x in paths) if (x !in p.items) p.items.add(x)
        savePlaylists()
    }

    fun videosOf(p: Playlist): List<Video> {
        val map = videos.associateBy { it.path }
        return p.items.mapNotNull { path -> map[path] ?: File(path).takeIf { it.isFile }?.let { Video(it.path, it.length(), it.lastModified()) } }
    }

    /** Videos dentro de una carpeta; recursive incluye subcarpetas. */
    fun inFolder(path: String, recursive: Boolean): List<Video> {
        val p = path.trimEnd('/')
        return sorted(videos.filter {
            if (recursive) it.path.startsWith("$p/") else it.folder == p
        })
    }

    /** Subcarpetas inmediatas de una carpeta que contienen videos (a cualquier profundidad). */
    fun childFolders(path: String): List<FolderNode> {
        val p = path.trimEnd('/')
        val direct = HashMap<String, Int>()
        val total = HashMap<String, Int>()
        for (v in videos) {
            if (!v.path.startsWith("$p/")) continue
            val rest = v.path.substring(p.length + 1)
            val slash = rest.indexOf('/')
            if (slash < 0) continue
            val child = "$p/${rest.substring(0, slash)}"
            total[child] = (total[child] ?: 0) + 1
            if (v.folder == child) direct[child] = (direct[child] ?: 0) + 1
        }
        return total.keys.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it })
            .map { FolderNode(it, it.substringAfterLast('/'), direct[it] ?: 0, total[it] ?: 0) }
    }
}
