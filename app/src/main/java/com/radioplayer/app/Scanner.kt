package com.radioplayer.app

import android.content.Context
import android.os.Environment
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/** Detecta volúmenes (interno + USB/SD) y escanea carpetas/subcarpetas en paralelo. */
object Scanner {

    private var appCtx: Context? = null
    fun init(c: Context) { appCtx = c.applicationContext }

    // Padres típicos donde las radios Android montan USB / SD (se exploran 2 niveles)
    private val parents = listOf("/storage", "/mnt/media_rw", "/mnt/usb_storage", "/mnt/usb", "/mnt/usbhost",
        "/mnt/udisk", "/mnt/sdcard2", "/mnt/external_sd", "/mnt/extsd", "/mnt/ext_sdcard", "/mnt/sd-ext", "/mnt")
    private val skipNames = setOf("self", "emulated", "sdcard0", "sdcard", "knox-emulated", "runtime", "obb", "secure",
        "asec", "user", "asec", "shell", "pass_through", "default", "read", "write", "install", "android_root", "androidwritable")
    private val usbFs = setOf("vfat", "exfat", "ntfs", "ntfs3", "fuseblk", "sdfat", "texfat", "msdos", "ext4", "ext3", "f2fs")

    fun readable(f: File) = try { f.isDirectory && f.listFiles() != null } catch (e: Exception) { false }

    /** Volúmenes: interno + todo lo extraíble (varias fuentes combinadas: StorageManager, /proc/mounts y rutas típicas). */
    fun volumes(): List<Volume> {
        val out = LinkedHashMap<String, Volume>()
        val internal = Environment.getExternalStorageDirectory()
        val internalCanon = try { internal.canonicalPath } catch (e: Exception) { internal.absolutePath }
        out[internalCanon] = Volume(internal.absolutePath, "Memoria interna", false, readable(internal))

        fun isInternal(path: String): Boolean {
            val c = try { File(path).canonicalPath } catch (e: Exception) { path }
            return c == internalCanon || c.startsWith("$internalCanon/") || c.contains("/emulated") ||
                path.startsWith("/storage/self") || path == "/mnt/sdcard" || path == "/sdcard"
        }
        fun add(path: String, label: String?) {
            if (isInternal(path)) return
            val f = File(path)
            if (!f.exists() || !f.isDirectory) return
            val canon = try { f.canonicalPath } catch (e: Exception) { path }
            // la misma unidad suele aparecer como /storage/XXXX y /mnt/media_rw/XXXX: conservar la legible
            val dupKey = out.keys.firstOrNull { it == canon || it.substringAfterLast('/') == canon.substringAfterLast('/') &&
                (it.startsWith("/storage/") || it.startsWith("/mnt/media_rw/")) && (canon.startsWith("/storage/") || canon.startsWith("/mnt/media_rw/")) }
            val rd = readable(f)
            if (dupKey != null) {
                if (!out[dupKey]!!.readable && rd) out.remove(dupKey) else return
            }
            out[canon] = Volume(path, label ?: labelFor(f), true, rd)
        }

        // 1) StorageManager (la fuente oficial)
        try {
            val sm = appCtx?.getSystemService(Context.STORAGE_SERVICE) as? android.os.storage.StorageManager
            if (sm != null && android.os.Build.VERSION.SDK_INT >= 24) {
                for (v in sm.storageVolumes) {
                    if (v.isPrimary && !v.isRemovable) continue
                    val dir: String? = if (android.os.Build.VERSION.SDK_INT >= 30) v.directory?.absolutePath else
                        try { v.javaClass.getMethod("getPath").invoke(v) as? String } catch (e: Exception) { null }
                    if (dir != null) add(dir, v.getDescription(appCtx)?.takeIf { it.isNotBlank() }?.let { "USB / SD · $it" })
                }
            }
        } catch (_: Throwable) {}

        // 2) /proc/mounts (sistemas de archivos típicos de pendrives)
        try {
            File("/proc/mounts").forEachLine { line ->
                val t = line.split(' ')
                if (t.size >= 3) {
                    val mp = t[1].replace("\\040", " "); val fs = t[2]
                    val okPath = mp.startsWith("/storage/") || mp.startsWith("/mnt/")
                    if (okPath && fs in usbFs && !mp.contains("emulated") && !mp.contains("/obb") && !mp.startsWith("/mnt/runtime") &&
                        !mp.startsWith("/mnt/user") && !mp.startsWith("/mnt/pass_through") && !mp.startsWith("/mnt/installer") &&
                        !mp.startsWith("/mnt/androidwritable") && (fs != "ext4" && fs != "ext3" && fs != "f2fs" ||
                            mp.startsWith("/storage/") || mp.contains("usb", true) || mp.contains("media_rw"))) add(mp, null)
                }
            }
        } catch (_: Throwable) {}

        // 3) Rutas típicas, 2 niveles (p. ej. /mnt/usb_storage/USB_DISK1/udisk0)
        for (base in parents) {
            val kids = File(base).listFiles() ?: continue
            for (k in kids) {
                if (!k.isDirectory || k.name in skipNames || k.name.startsWith(".")) continue
                if (base == "/mnt" && !(k.name.contains("usb", true) || k.name.contains("udisk", true) ||
                        k.name.contains("sd", true) || k.name.contains("ext", true) || k.name.contains("disk", true))) continue
                val sub = k.listFiles()
                val looksLikeMount = k.name.matches(Regex("[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}")) || k.name.contains("usb", true) ||
                    k.name.contains("udisk", true) || k.name.contains("otg", true) || k.name.contains("disk", true) ||
                    k.name.startsWith("sd") || k.name.contains("ext", true)
                if (looksLikeMount) {
                    // contenedor de unidades (USB_DISK1/udisk0): añadir hijos si el contenedor sólo trae carpetas de montaje
                    val inner = sub?.filter { it.isDirectory && (it.name.contains("udisk", true) || it.name.contains("usb", true) || it.name.startsWith("sd")) }
                    if (!inner.isNullOrEmpty() && base != "/storage") inner.forEach { add(it.absolutePath, null) } else add(k.absolutePath, null)
                } else if (base == "/storage" || base == "/mnt/media_rw") add(k.absolutePath, null)
            }
        }
        return out.values.toList()
    }

    private fun labelFor(f: File): String {
        val n = f.name
        return when {
            n.contains("usb", true) || n.contains("otg", true) || n.contains("udisk", true) -> "USB · $n"
            n.matches(Regex("[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}")) -> "Pendrive / SD · $n"
            else -> "Externo · $n"
        }
    }

    class Handle { val cancelled = AtomicBoolean(false); fun cancel() = cancelled.set(true) }

    /**
     * Escaneo paralelo: un hilo por raíz y subcarpetas de primer nivel repartidas en un pool.
     * onProgress se llama con el conteo (puede venir de cualquier hilo).
     */
    fun scan(
        ctx: Context,
        prefs: Prefs,
        handle: Handle = Handle(),
        onlyRoots: List<String>? = null,
        onProgress: (Int) -> Unit = {}
    ): List<Video> {
        val roots = mutableListOf<String>()
        if (onlyRoots != null) roots += onlyRoots else {
            val disabled = prefs.disabledVolumes
            volumes().filter { it.path !in disabled && it.readable }.forEach { roots += it.path }
            roots += prefs.extraRoots.filter { File(it).isDirectory }
        }

        val excluded = prefs.excluded.map { it.trimEnd('/') }.toSet()
        val exts = prefs.extensions.lowercase().split(',', ' ', ';').map { it.trim().trimStart('.') }
            .filter { it.isNotEmpty() }.toHashSet()
        val minBytes = prefs.minSizeMb * 1024L * 1024L
        val skipHidden = prefs.skipHidden
        val nomedia = prefs.respectNomedia

        val pool = Executors.newFixedThreadPool(
            (Runtime.getRuntime().availableProcessors()).coerceIn(2, 4))
        val counter = AtomicInteger(0)
        val results = java.util.Collections.synchronizedList(ArrayList<Video>(512))
        val seen = java.util.Collections.synchronizedSet(HashSet<String>())

        fun walk(start: File) {
            val stack = ArrayDeque<File>()
            stack.addLast(start)
            while (stack.isNotEmpty() && !handle.cancelled.get()) {
                val dir = stack.removeLast()
                val path = dir.absolutePath
                if (excluded.any { path == it || path.startsWith("$it/") }) continue
                val canon = try { dir.canonicalPath } catch (e: Exception) { path }
                if (!seen.add(canon)) continue
                val kids = dir.listFiles() ?: continue
                if (nomedia && kids.any { it.name == ".nomedia" }) continue
                for (k in kids) {
                    val name = k.name
                    if (skipHidden && name.startsWith(".")) continue
                    if (k.isDirectory) {
                        if (name == "Android" && dir.absolutePath == Environment.getExternalStorageDirectory().absolutePath) continue
                        stack.addLast(k)
                    } else {
                        val dot = name.lastIndexOf('.')
                        if (dot < 0) continue
                        if (name.substring(dot + 1).lowercase() !in exts) continue
                        val len = k.length()
                        if (len < minBytes) continue
                        results.add(Video(k.absolutePath, len, k.lastModified()))
                        onProgress(counter.incrementAndGet())
                    }
                }
            }
        }

        val jobs = ArrayList<Callable<Unit>>()
        for (r in roots) {
            val root = File(r)
            val top = root.listFiles() ?: continue
            // archivos sueltos en la raíz
            jobs += Callable { walkFilesOnly(root, exts, minBytes, skipHidden, excluded, results, counter, onProgress) }
            for (k in top) {
                if (k.isDirectory) jobs += Callable { walk(k) }
            }
        }
        try { pool.invokeAll(jobs) } finally { pool.shutdown() }
        return synchronized(results) { results.distinctBy { it.path } }
    }

    private fun walkFilesOnly(
        dir: File, exts: Set<String>, minBytes: Long, skipHidden: Boolean, excluded: Set<String>,
        out: MutableList<Video>, counter: AtomicInteger, onProgress: (Int) -> Unit
    ) {
        if (excluded.any { dir.absolutePath == it }) return
        val kids = dir.listFiles() ?: return
        for (k in kids) {
            if (!k.isFile) continue
            if (skipHidden && k.name.startsWith(".")) continue
            val dot = k.name.lastIndexOf('.')
            if (dot < 0 || k.name.substring(dot + 1).lowercase() !in exts) continue
            val len = k.length()
            if (len < minBytes) continue
            out.add(Video(k.absolutePath, len, k.lastModified()))
            onProgress(counter.incrementAndGet())
        }
    }
}
