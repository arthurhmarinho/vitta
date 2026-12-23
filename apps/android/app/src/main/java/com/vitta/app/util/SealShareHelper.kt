package com.vitta.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

object SealShareHelper {
    private const val SIZE_PX = 1080

    fun renderSealBitmap(
        spec: SealSpec,
        workoutTitle: String,
        setsCount: Int,
        durationMinutes: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.palette.backgroundHex.toInt()
        }
        canvas.drawRect(0f, 0f, SIZE_PX.toFloat(), SIZE_PX.toFloat(), bgPaint)

        val centerX = SIZE_PX / 2f
        val centerY = SIZE_PX / 2f - 28f
        val maxRadius = 290f

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.palette.ringHex.toInt()
            alpha = 38
        }
        canvas.drawCircle(centerX, centerY, maxRadius, ringPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.palette.strokeHex.toInt()
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }

        spec.strokes.forEach { stroke ->
            strokePaint.strokeWidth = 22f * stroke.strokeWidthFactor
            val startX = centerX + (maxRadius * stroke.innerRadiusRatio * cos(stroke.angleRadians)).toFloat()
            val startY = centerY + (maxRadius * stroke.innerRadiusRatio * sin(stroke.angleRadians)).toFloat()
            val endX = centerX + (maxRadius * stroke.outerRadiusRatio * cos(stroke.angleRadians)).toFloat()
            val endY = centerY + (maxRadius * stroke.outerRadiusRatio * sin(stroke.angleRadians)).toFloat()
            canvas.drawLine(startX, startY, endX, endY, strokePaint)
        }

        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.palette.coreHex.toInt()
        }
        canvas.drawCircle(centerX, centerY, maxRadius * 0.19f, corePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.palette.accentTextHex.toInt()
            textAlign = Paint.Align.CENTER
            textSize = 34f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText(workoutTitle.uppercase().take(28), centerX, 118f, titlePaint)

        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.palette.textHex.toInt()
            textAlign = Paint.Align.CENTER
            textSize = 64f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Esse é só seu.", centerX, 192f, heroPaint)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.palette.textHex.toInt()
            textAlign = Paint.Align.CENTER
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val setWord = if (setsCount == 1) "série" else "séries"
        val duration = if (durationMinutes > 0) " · $durationMinutes min" else ""
        canvas.drawText("$setsCount $setWord$duration", centerX, 905f, metaPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.palette.textHex.toInt()
            alpha = 200
            textAlign = Paint.Align.CENTER
            textSize = 36f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.12f
        }
        canvas.drawText("vitta", centerX, 986f, brandPaint)

        return bitmap
    }

    fun shareSeal(
        context: Context,
        sessionId: String,
        spec: SealSpec,
        workoutTitle: String,
        setsCount: Int,
        durationMinutes: Int
    ) {
        val sealsDir = File(context.cacheDir, "seals").apply { mkdirs() }
        val safeId = sessionId.replace(Regex("[^a-zA-Z0-9_-]"), "").ifEmpty { "treino" }
        val file = File(sealsDir, "selo-$safeId.png")

        val bitmap = renderSealBitmap(spec, workoutTitle, setsCount, durationMinutes)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val setWord = if (setsCount == 1) "série" else "séries"
        val duration = if (durationMinutes > 0) " · $durationMinutes min" else ""
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "$workoutTitle · $setsCount $setWord$duration — Vitta"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartilhar selo"))
    }
}
