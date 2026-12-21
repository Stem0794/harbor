package com.monstera.harbor

import java.io.File
import java.io.IOException
import java.io.OutputStream

/** Owns exactly one newly-created private cache file, never a source URI or Downloads entry. */
internal class TemporaryApk private constructor(val file: File) {
    fun finish(installed: Boolean): Boolean = !installed || remove()

    fun discardBeforeHandoff(): Boolean = remove()

    private fun remove(): Boolean = file.delete() || !file.exists()

    companion object {
        const val DIRECTORY = "install-apks"

        fun stage(cacheDir: File, write: (OutputStream) -> Unit): TemporaryApk {
            val directory = File(cacheDir, DIRECTORY)
            if (!directory.mkdirs() && !directory.isDirectory) throw IOException("APK cache unavailable")
            val apk = TemporaryApk(File.createTempFile("harbor-", ".apk", directory))
            try {
                apk.file.outputStream().use(write)
                return apk
            } catch (error: Exception) {
                if (!apk.discardBeforeHandoff()) error.addSuppressed(IOException("Incomplete APK could not be removed"))
                throw error
            }
        }
    }
}
