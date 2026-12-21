package com.monstera.harbor

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class TemporaryApkTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun confirmedInstallDeletesOnlyTheMatchingPrivateCopy() {
        val cache = folder.newFolder("cache")
        val downloads = folder.newFolder("Downloads")
        val original = downloads.resolve("selected.apk").apply { writeText("source") }
        val bytes = original.readBytes()
        val installed = TemporaryApk.stage(cache) { it.write(bytes) }
        val another = TemporaryApk.stage(cache) { it.write(bytes) }

        assertTrue(installed.file.parentFile == cache.resolve(TemporaryApk.DIRECTORY))
        assertTrue(installed.file != another.file)
        assertTrue(installed.finish(installed = true))
        assertFalse(installed.file.exists())
        assertTrue(installed.finish(installed = true))
        assertArrayEquals(bytes, original.readBytes())
        assertArrayEquals(bytes, another.file.readBytes())
    }

    @Test
    fun unconfirmedInstallKeepsTheSameCopyReadableForRetry() {
        val cache = folder.newFolder("cache")
        val bytes = byteArrayOf(1, 2, 3)
        val apk = TemporaryApk.stage(cache) { it.write(bytes) }
        assertTrue(apk.finish(installed = false))
        assertArrayEquals(bytes, apk.file.readBytes())
    }

    @Test
    fun partialCopyNeverRemainsButOtherPendingApkStaysReadable() {
        val cache = folder.newFolder("cache")
        val previous = TemporaryApk.stage(cache) { it.write(7) }
        assertThrows(IOException::class.java) {
            TemporaryApk.stage(cache) {
                it.write(8)
                throw IOException("Input failed")
            }
        }
        assertTrue(previous.file.parentFile?.listFiles()?.toList() == listOf(previous.file))
        assertArrayEquals(byteArrayOf(7), previous.file.readBytes())
    }
}
