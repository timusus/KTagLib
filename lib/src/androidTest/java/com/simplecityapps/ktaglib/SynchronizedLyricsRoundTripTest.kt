package com.simplecityapps.ktaglib

import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SynchronizedLyricsRoundTripTest {

    private val kTagLib = KTagLib()

    @Test
    fun writesReadsAndReplacesOnlyTheMatchingFrame() {
        val file = copyAsset("silence.mp3")
        val english = SynchronizedLyrics(
            language = "eng",
            description = "",
            lines = listOf(
                SynchronizedLyricLine(0, "Hello 世界"),
                SynchronizedLyricLine(1250, "Second line 🎵"),
            ),
        )
        val spanish = SynchronizedLyrics(
            language = "spa",
            description = "",
            lines = listOf(SynchronizedLyricLine(0, "Hola")),
        )

        val metadataWritten = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_WRITE).use { pfd ->
            kTagLib.writeMetadata(pfd.fd, mapOf("TITLE" to listOf("Keep this title")), file.name)
        }
        assertTrue(metadataWritten)
        assertTrue(write(file, english))
        assertTrue(write(file, spanish))
        assertTrue(write(file, english.copy(lines = listOf(SynchronizedLyricLine(0, "Updated")))))

        val result = read(file)
        assertNotNull(result)
        assertEquals(2, result!!.size)
        assertEquals(
            listOf(SynchronizedLyricLine(0, "Updated")),
            result.single { it.language == "eng" }.lines,
        )
        assertEquals(listOf(SynchronizedLyricLine(0, "Hola")), result.single { it.language == "spa" }.lines)
        assertEquals(LyricsTimestampFormat.ABSOLUTE_MILLISECONDS, result.first().timestampFormat)
        val metadata = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            kTagLib.getMetadata(pfd.fd, file.name)
        }
        assertEquals(listOf("Keep this title"), metadata?.propertyMap?.get("TITLE"))
    }

    @Test
    fun returnsEmptyListWhenNoSynchronizedLyricsExist() {
        val file = copyAsset("silence.mp3")
        assertEquals(emptyList<SynchronizedLyrics>(), read(file))
    }

    private fun write(file: File, lyrics: SynchronizedLyrics): Boolean =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_WRITE).use { pfd ->
            kTagLib.writeSynchronizedLyrics(pfd.fd, lyrics, file.name)
        }

    private fun read(file: File): List<SynchronizedLyrics>? =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            kTagLib.getSynchronizedLyrics(pfd.fd, file.name)
        }

    private fun copyAsset(name: String): File {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val file = File(instrumentation.targetContext.cacheDir, "sylt-$name")
        instrumentation.context.assets.open(name).use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return file
    }
}
