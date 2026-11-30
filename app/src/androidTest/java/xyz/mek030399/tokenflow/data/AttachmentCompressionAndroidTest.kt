package xyz.mek030399.tokenflow.data

import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Random
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AttachmentCompressionAndroidTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun oversizedSharedImageIsCompressedBelowStoredLimit() = runBlocking {
        val source = File(context.cacheDir, "camera_captures/${UUID.randomUUID()}-large.jpg").apply {
            parentFile?.mkdirs()
            writeBytes(largeNoiseJpeg())
        }
        val store = ShareDraftStore(context)
        val share = store.capture(
            Intent(Intent.ACTION_SEND)
                .setType("image/jpeg")
                .putExtra(
                    Intent.EXTRA_STREAM,
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", source),
                ),
        )!!
        val pending = requireNotNull(share.files.single().attachment)
        val sourceBytes = pending.sizeBytes
        assertTrue(sourceBytes > AttachmentStore.MAX_IMAGE_BYTES)
        assertTrue(sourceBytes <= AttachmentStore.MAX_IMAGE_SOURCE_BYTES)

        val database = Room.inMemoryDatabaseBuilder(context, TokenFlowDatabase::class.java).build()
        val attachments = AttachmentStore(context, database.localDao())
        try {
            val stored = attachments.prepare("compressed-image", listOf(pending)).single()
            try {
                assertEquals(AttachmentKind.IMAGE, stored.kind)
                assertEquals("image/jpeg", stored.mimeType)
                assertTrue(stored.sizeBytes in 1..AttachmentStore.MAX_IMAGE_BYTES)
                assertEquals(stored.sizeBytes, File(stored.storedPath).length())
                assertTrue(stored.sizeBytes < sourceBytes)
                val width = requireNotNull(stored.width)
                val height = requireNotNull(stored.height)
                assertTrue(maxOf(width, height) <= 4096)
                assertEquals(75, AttachmentStore.OVERSIZED_IMAGE_JPEG_QUALITY)
            } finally {
                attachments.deleteFiles(listOf(stored))
            }
        } finally {
            store.discard(listOf(pending))
            database.close()
            source.delete()
        }
    }

    private fun largeNoiseJpeg(): ByteArray {
        val size = 2500
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val random = Random(42)
        for (index in pixels.indices) {
            pixels[index] = (0xFF shl 24) or random.nextInt(0x1000000)
        }
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        val output = ByteArrayOutputStream()
        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 100, output))
        bitmap.recycle()
        check(output.size() > AttachmentStore.MAX_IMAGE_BYTES)
        return output.toByteArray()
    }
}