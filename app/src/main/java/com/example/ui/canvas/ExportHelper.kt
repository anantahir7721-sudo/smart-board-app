package com.example.ui.canvas

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.BoardPageData
import com.example.data.DrawingTool
import com.example.data.ShapeKind
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

/**
 * Memory-safe image importer & zero-permission FileProvider board exporter.
 * Downsamples photos aggressively so old low-RAM smart interactive panels never hit OOM.
 */
object ExportHelper {

    fun importImageFromUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 900,
    ): Pair<String, Pair<Float, Float>>? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimension || bounds.outHeight / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565 // Half RAM usage of ARGB_8888!
            }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val dir = File(context.cacheDir, "board_images").apply { mkdirs() }
            val outFile = File(dir, "img_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 78, fos)
            }
            val ratio = bmp.height.toFloat() / max(bmp.width.toFloat(), 1f)
            val displayW = 320f
            val displayH = (displayW * ratio).coerceIn(140f, 440f)
            bmp.recycle()
            outFile.absolutePath to (displayW to displayH)
        }.getOrNull()
    }

    fun loadCompactJpegBytesForSync(path: String): ByteArray? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2; inPreferredConfig = Bitmap.Config.RGB_565 }
            val bmp = BitmapFactory.decodeFile(path, opts) ?: return null
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 60, baos)
            bmp.recycle()
            baos.toByteArray()
        }.getOrNull()
    }

    fun loadThumbnailBitmap(path: String, maxSize: Int = 640): Bitmap? {
        return runCatching {
            val file = File(path)
            if (!file.exists()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) sample *= 2
            val isPng = path.endsWith(".png", ignoreCase = true)
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = if (isPng) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            })
        }.getOrNull()
    }

    fun exportPageAndShare(context: Context, title: String, page: BoardPageData): Boolean {
        return runCatching {
            val width = 1280
            val height = 720
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(page.background.colorLong.toInt())

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                style = Paint.Style.STROKE
            }

            // Strokes
            for (s in page.strokes) {
                if (s.points.isEmpty()) continue
                paint.color = s.color.toInt()
                paint.alpha = when (s.tool) {
                    DrawingTool.HIGHLIGHTER -> 90
                    else -> (s.alpha * 255).toInt()
                }
                paint.strokeWidth = if (s.tool == DrawingTool.HIGHLIGHTER) s.strokeWidth * 3f else s.strokeWidth
                paint.pathEffect = if (s.tool == DrawingTool.CHALK) DashPathEffect(floatArrayOf(6f, 3f), 0f) else null
                val path = Path().apply {
                    moveTo(s.points[0].x, s.points[0].y)
                    for (i in 1 until s.points.size) lineTo(s.points[i].x, s.points[i].y)
                }
                canvas.drawPath(path, paint)
            }
            paint.pathEffect = null
            paint.alpha = 255

            // Shapes
            for (sh in page.shapes) {
                paint.color = sh.color.toInt()
                paint.strokeWidth = sh.strokeWidth
                paint.style = Paint.Style.STROKE
                val l = min(sh.startX, sh.endX)
                val t = min(sh.startY, sh.endY)
                val r = max(sh.startX, sh.endX)
                val b = max(sh.startY, sh.endY)
                when (sh.kind) {
                    ShapeKind.LINE, ShapeKind.ARROW, ShapeKind.DOUBLE_ARROW, ShapeKind.DASHED_LINE ->
                        canvas.drawLine(sh.startX, sh.startY, sh.endX, sh.endY, paint)
                    ShapeKind.RECT, ShapeKind.ROUNDED_RECT ->
                        canvas.drawRoundRect(RectF(l, t, r, b), 12f, 12f, paint)
                    ShapeKind.CIRCLE ->
                        canvas.drawOval(RectF(l, t, r, b), paint)
                    else -> {
                        val p = Path().apply {
                            moveTo((l + r) / 2f, t)
                            lineTo(r, b)
                            lineTo(l, b)
                            close()
                        }
                        canvas.drawPath(p, paint)
                    }
                }
            }

            // Sticky Notes & Text
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            for (n in page.stickyNotes) {
                paint.style = Paint.Style.FILL
                paint.color = n.color.toInt()
                canvas.drawRoundRect(RectF(n.x, n.y, n.x + n.width, n.y + n.height), 14f, 14f, paint)
                textPaint.color = android.graphics.Color.BLACK
                textPaint.textSize = 24f
                canvas.drawText(n.text.take(48), n.x + 16f, n.y + 44f, textPaint)
            }
            for (tx in page.texts) {
                textPaint.color = tx.color.toInt()
                textPaint.textSize = tx.fontSize
                canvas.drawText(tx.text, tx.x, tx.y, textPaint)
            }

            // Watermark
            textPaint.color = if (page.background.isDark) 0x88FFFFFF.toInt() else 0x88000000.toInt()
            textPaint.textSize = 18f
            canvas.drawText("$title • BoardSync", 24f, height - 22f, textPaint)

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifEmpty { "board" }
            val outFile = File(exportDir, "${safeName}_p${page.pageIndex + 1}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 92, fos)
            }
            bmp.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "$title - Page ${page.pageIndex + 1}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Board Page"))
            true
        }.getOrDefault(false)
    }
}
