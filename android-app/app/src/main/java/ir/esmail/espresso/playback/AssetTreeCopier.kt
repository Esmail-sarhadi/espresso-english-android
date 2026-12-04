package ir.esmail.espresso.playback

import java.io.File
import java.io.InputStream

/**
 * Walks a hierarchical tree (an asset directory) and copies every file into a target folder.
 *
 * Extracted from BundledTts so the walk is unit-testable: the v3-v5.4.1 bug was that
 * `assets.list()` returns sub-directories next to files and the old code opened every entry as a
 * file, threw on the first directory, and therefore copied nothing — leaving the offline voice
 * silently dead on every device without a system English TTS.
 */
object AssetTreeCopier {

    /** Minimal abstraction over AssetManager so the walk can run in a plain JVM test. */
    interface Source {
        /** Names directly under [path], or null when [path] does not exist. */
        fun list(path: String): Array<String>?

        /** Opens [path] for reading; must throw when [path] is a directory. */
        fun open(path: String): InputStream
    }

    class Result(val filesCopied: Int, val dirsCreated: Int)

    /**
     * Copies everything under [root] into [target], preserving relative structure.
     * [root] itself is not created as a sub-folder: `root/a/b.txt` lands in `target/a/b.txt`.
     */
    fun copy(source: Source, root: String, target: File): Result {
        var files = 0
        var dirs = 0

        fun isDirectory(path: String): Boolean = try {
            source.open(path).close()
            false
        } catch (_: Exception) {
            true
        }

        fun walk(rel: String) {
            val names = source.list(rel) ?: return
            for (name in names) {
                val child = if (rel.isEmpty()) name else "$rel/$name"
                val relativeChild = child.removePrefix(root).trimStart('/')
                if (isDirectory(child)) {
                    File(target, relativeChild).mkdirs()
                    dirs++
                    walk(child)
                } else {
                    val out = File(target, relativeChild)
                    out.parentFile?.mkdirs()
                    source.open(child).use { input -> out.outputStream().use { input.copyTo(it) } }
                    files++
                }
            }
        }

        target.mkdirs()
        walk(root)
        return Result(files, dirs)
    }
}
