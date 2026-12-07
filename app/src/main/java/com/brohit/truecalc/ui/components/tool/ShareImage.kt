package com.brohit.truecalc.ui.components.tool

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.brohit.truecalc.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Turns a capture of a tool's content into a shareable card: a header with the tool name, the
 * captured content, and a footer with the link that reopens it.
 */
internal object ShareImage {

    /** Longest content kept, in px, so a fully expanded schedule doesn't make a huge image. */
    private const val MAX_CONTENT_HEIGHT = 7000
    private const val AUTHORITY_SUFFIX = ".fileprovider"

    data class Palette(val background: Int, val text: Int, val muted: Int, val accent: Int)

    suspend fun share(
        context: Context,
        capture: Bitmap,
        title: String,
        text: String,
        link: String?,
        palette: Palette,
    ) {
        val file = withContext(Dispatchers.IO) {
            val card = compose(context, capture, title, link, palette)
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() } // keep only the latest card
            File(dir, "truecalc-${System.currentTimeMillis()}.png").also { out ->
                out.outputStream().use { card.compress(Bitmap.CompressFormat.PNG, 100, it) }
                card.recycle()
            }
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, if (link == null) text else "$text\n\n$link")
            clipData = ClipData.newRawUri(title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(send, null))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No app available to share", Toast.LENGTH_SHORT).show()
        }
    }

    private fun compose(context: Context, capture: Bitmap, title: String, link: String?, p: Palette): Bitmap {
        val density = context.resources.displayMetrics.density
        fun dp(v: Float) = v * density

        val source = if (capture.config == Bitmap.Config.HARDWARE) {
            capture.copy(Bitmap.Config.ARGB_8888, false)
        } else capture
        val contentHeight = source.height.coerceAtMost(MAX_CONTENT_HEIGHT)
        val width = source.width
        val side = dp(16f)
        val header = dp(64f)
        val footer = dp(56f)

        val sans = ResourcesCompat.getFont(context, R.font.instrument_sans_600) ?: Typeface.DEFAULT_BOLD
        val sansRegular = ResourcesCompat.getFont(context, R.font.instrument_sans_400) ?: Typeface.DEFAULT
        val mono = ResourcesCompat.getFont(context, R.font.geist_mono_500) ?: Typeface.MONOSPACE

        val out = Bitmap.createBitmap(width, (header + contentHeight + footer).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(p.background)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.text; typeface = sans; textSize = dp(20f)
        }
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.muted; typeface = sansRegular; textSize = dp(14f); textAlign = Paint.Align.RIGHT
        }
        val baseline = header / 2 + dp(7f)
        canvas.drawText(title, side, baseline, titlePaint)
        canvas.drawText("TrueCalc", width - side, baseline, brandPaint)

        canvas.drawBitmap(
            source,
            android.graphics.Rect(0, 0, width, contentHeight),
            android.graphics.Rect(0, header.toInt(), width, header.toInt() + contentHeight),
            null,
        )

        val footerTop = header + contentHeight
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent }
        canvas.drawRoundRect(
            RectF(side, footerTop + dp(18f), side + dp(20f), footerTop + dp(21f)), dp(2f), dp(2f), accent,
        )
        val linkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.muted; typeface = mono; textSize = dp(12f)
        }
        val shown = (link ?: "https://truecalc.klabs.in").removePrefix("https://")
        val ellipsized = android.text.TextUtils.ellipsize(
            shown, android.text.TextPaint(linkPaint), width - 2 * side, android.text.TextUtils.TruncateAt.END,
        ).toString()
        canvas.drawText(ellipsized, side, footerTop + dp(40f), linkPaint)

        if (source !== capture) source.recycle()
        return out
    }
}
