package com.gar.galacticcapital.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File
import java.util.UUID

object PortraitFiles {
    fun import(context: Context, uri: Uri): String {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        require(options.outWidth in 1..16_384 && options.outHeight in 1..16_384 &&
            options.outWidth.toLong() * options.outHeight <= 100_000_000L) { "Das Bildformat oder die Bildgröße wird nicht unterstützt." }
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val longerSide = maxOf(info.size.width, info.size.height)
            val scale = minOf(1f, 512f / longerSide)
            decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1),
                (info.size.height * scale).toInt().coerceAtLeast(1))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val id = "${UUID.randomUUID()}.jpg"
        val output = requireNotNull(file(context, id))
        try {
            check(output.parentFile?.let { it.isDirectory || it.mkdirs() } == true)
            output.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it)) }
        } catch (failure: Exception) {
            output.delete()
            throw failure
        } finally {
            bitmap.recycle()
        }
        return id
    }

    fun file(context: Context, id: String?): File? {
        if (id == null || !id.matches(Regex("[a-f0-9-]{36}\\.jpg"))) return null
        return File(File(context.noBackupFilesDir, "portraits"), id)
    }
}
