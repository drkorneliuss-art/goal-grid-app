package com.shamil.goalgrid.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File

/** Рисует сетку 9×9 в PNG без Compose (для «Поделиться»). */
object GridImage {
    fun render(model: GridModel, doneToday: Set<Long>, size: Int = 1440): Bitmap {
        val header = size / 9
        val bmp = Bitmap.createBitmap(size, size + header, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; typeface = Typeface.DEFAULT_BOLD; textSize = header * 0.36f }
        drawCentered(c, "Сетка целей: ${model.goal.ifBlank { "моя цель" }}", RectF(0f, 0f, size.toFloat(), header.toFloat()), tp, 2)
        val cell = size / 9f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val line = Paint().apply { color = 0xFFBDBDBD.toInt(); strokeWidth = 2f; style = Paint.Style.STROKE }
        for (r in 0 until 9) for (col in 0 until 9) {
            val info = GridLayout.cell(r, col)
            val rect = RectF(col * cell, header + r * cell, (col + 1) * cell, header + (r + 1) * cell)
            val (bg, text, bold) = when (info) {
                is GridLayout.Cell.Goal -> Triple(0xFFFFF3E0.toInt(), model.goal, true)
                is GridLayout.Cell.SphereCell -> Triple(SpherePalette.light(info.spherePos), model.sphereTitle(info.spherePos), true)
                is GridLayout.Cell.HabitCell -> {
                    val h = model.habit(info.spherePos, info.habitPos)
                    val done = h != null && h.id in doneToday && h.title.isNotBlank()
                    Triple(if (done) SpherePalette.strong(info.spherePos) else Color.WHITE, h?.title.orEmpty(), false)
                }
            }
            fill.color = bg
            c.drawRect(rect, fill)
            c.drawRect(rect, line)
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (info is GridLayout.Cell.Goal) 0xFFC62828.toInt() else Color.BLACK
                typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                textSize = cell * 0.13f
            }
            drawCentered(c, text, RectF(rect.left + 4, rect.top + 4, rect.right - 4, rect.bottom - 4), p, 5)
        }
        val thick = Paint().apply { color = Color.BLACK; strokeWidth = 5f; style = Paint.Style.STROKE }
        for (i in 0..3) {
            c.drawLine(i * 3 * cell, header.toFloat(), i * 3 * cell, header + size.toFloat(), thick)
            c.drawLine(0f, header + i * 3 * cell, size.toFloat(), header + i * 3 * cell, thick)
        }
        return bmp
    }

    private fun drawCentered(c: Canvas, text: String, r: RectF, p: TextPaint, maxLines: Int) {
        if (text.isBlank()) return
        val w = r.width().toInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, w)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(maxLines).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
        c.save()
        c.translate(r.left, r.top + (r.height() - layout.height) / 2f)
        layout.draw(c)
        c.restore()
    }

    fun share(context: Context, bmp: Bitmap) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "setka_tseley.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", f)
        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, "Поделиться сеткой").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
