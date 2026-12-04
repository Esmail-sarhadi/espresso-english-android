package ir.esmail.espresso.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

/**
 * Regression for the v5.4.1 bug: the seed copied only top-level files because `assets.list()`
 * returns sub-directories (`lang`, `voices`) next to files. The real tree has 355 files in
 * 3 nested levels; every one must land in filesDir/espeak-ng-data.
 */
class AssetTreeCopierTest {

    @get:Rule
    val tmp = TemporaryFolder()

    /** In-memory tree with the same shape as assets/tts/voice/espeak-ng-data. */
    private class FakeSource(private val files: Map<String, ByteArray>) : AssetTreeCopier.Source {
        private val dirs: Set<String> = buildSet {
            for (path in files.keys) {
                var p = path
                while (p.contains('/')) {
                    p = p.substringBeforeLast('/')
                    add(p)
                }
            }
        }

        override fun list(path: String): Array<String>? {
            val prefix = if (path.isEmpty()) "" else "$path/"
            val children = mutableSetOf<String>()
            for (f in files.keys) {
                if (f.startsWith(prefix)) {
                    val rest = f.removePrefix(prefix)
                    children += rest.substringBefore('/')
                }
            }
            for (d in dirs) {
                if (d.startsWith(prefix)) children += d.removePrefix(prefix).substringBefore('/')
            }
            return if (children.isEmpty() && path !in dirs && path.isNotEmpty()) null else children.toTypedArray()
        }

        override fun open(path: String): InputStream {
            if (path in dirs) throw FileNotFoundException("$path is a directory")
            return files[path]?.let { ByteArrayInputStream(it) }
                ?: throw FileNotFoundException("$path not found")
        }
    }

    private fun realShapedTree(): Map<String, ByteArray> {
        val m = mutableMapOf<String, ByteArray>()
        val root = "tts/voice/espeak-ng-data"
        m["$root/en_dict"] = ByteArray(166_944)
        for (lang in listOf("gmn", "roa", "zls")) m["$root/lang/$lang"] = ByteArray(64)
        for (v in listOf("!v/Annie", "en-gb", "en-gb-x-rp", "en-us")) m["$root/voices/$v"] = ByteArray(32)
        m["$root/mbrola_ph"] = ByteArray(8)
        return m
    }

    @Test
    fun `copies nested directories and all files`() {
        val target = tmp.newFolder("espeak-ng-data")
        val result = AssetTreeCopier.copy(FakeSource(realShapedTree()), "tts/voice/espeak-ng-data", target)

        assertEquals(9, result.filesCopied)
        // lang, voices, voices/!v — the real tree has this depth too.
        assertEquals(3, result.dirsCreated)
        assertTrue(File(target, "en_dict").length() == 166_944L)
        assertTrue(File(target, "lang/roa").exists())
        assertTrue(File(target, "voices/en-gb-x-rp").exists())
        assertTrue(File(target, "voices/!v/Annie").exists())
        // The asset root itself must not appear as a nested folder.
        assertFalse(File(target, "tts").exists())
    }

    @Test
    fun `old flat copy would have stopped at lang - regression`() {
        // Emulates the pre-fix behaviour: open() on the first entry ("lang") throws and the
        // loop aborts. With alphabetical ordering "en_dict" comes after "lang" in the real APK
        // listing order seen on device (af_dict… before lang, en_dict after) — so en_dict was
        // never written. The new walker must not depend on ordering at all.
        val target = tmp.newFolder("espeak-ng-data")
        AssetTreeCopier.copy(FakeSource(realShapedTree()), "tts/voice/espeak-ng-data", target)
        assertTrue("en_dict must be copied regardless of listing order", File(target, "en_dict").exists())
    }

    @Test
    fun `overwrites a stale partial seed`() {
        val target = tmp.newFolder("espeak-ng-data")
        File(target, "af_dict").writeBytes(byteArrayOf(1))
        File(target, "lang").writeText("this was a FILE in the broken seed, not a dir")
        target.deleteRecursively()
        AssetTreeCopier.copy(FakeSource(realShapedTree()), "tts/voice/espeak-ng-data", target)
        assertTrue(File(target, "lang").isDirectory)
        assertFalse(File(target, "af_dict").exists())
    }
}
