package com.razor.keyboard.ui.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object EmojiKitchenBitmapGenerator {

    fun generateStickerUri(
        context: Context,
        leftEmoji: String,
        rightEmoji: String,
        accentArgb: Long = 0xFF64D2FFL
    ): Uri? {
        return try {
            val size = 256
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val accentColorInt = accentArgb.toInt()
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    size / 2f,
                    size / 2f,
                    size * 0.48f,
                    intArrayOf(
                        Color.argb(
                            110,
                            Color.red(accentColorInt),
                            Color.green(accentColorInt),
                            Color.blue(accentColorInt)
                        ),
                        Color.argb(
                            35,
                            Color.red(accentColorInt),
                            Color.green(accentColorInt),
                            Color.blue(accentColorInt)
                        ),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(size / 2f, size / 2f, size * 0.48f, bgPaint)

            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                color = Color.argb(140, 255, 255, 255)
            }
            canvas.drawCircle(size / 2f, size / 2f, size * 0.42f, rimPaint)

            val mainEmojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 116f
                textAlign = Paint.Align.CENTER
            }
            val overlayEmojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 88f
                textAlign = Paint.Align.CENTER
            }

            canvas.drawText(leftEmoji, size * 0.39f, size * 0.60f, mainEmojiPaint)
            canvas.drawText(rightEmoji, size * 0.67f, size * 0.72f, overlayEmojiPaint)

            val stickerDir = File(context.cacheDir, "stickers").apply { mkdirs() }
            val fileHash = "${leftEmoji}_${rightEmoji}".hashCode().toUInt().toString(16)
            val stickerFile = File(stickerDir, "kitchen_$fileHash.png")
            FileOutputStream(stickerFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                stickerFile
            )
        } catch (_: Exception) {
            null
        }
    }
}
