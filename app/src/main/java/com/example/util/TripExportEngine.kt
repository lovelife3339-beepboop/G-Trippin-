package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.astro.AuspiciousTravelWindow
import com.example.astro.DetailedLocationProfile
import com.example.astro.FriendCompatibilityReport
import com.example.astro.LocationReading
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object TripExportEngine {

    private fun exportsDir(context: Context): File {
        return File(context.cacheDir, "exports").apply {
            if (!exists()) mkdirs()
        }
    }

    private fun slug(input: String): String {
        return input.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "trip" }
    }

    fun renderTripCardBitmap(
        userName: String,
        reading: LocationReading,
        friendReport: FriendCompatibilityReport? = null
    ): Bitmap {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background celestial gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF070B16.toInt(), 0xFF151238.toInt(), 0xFF0F172A.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Decorative aura circles
        val glowGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x26F59E0B
        }
        canvas.drawCircle(920f, 220f, 280f, glowGold)
        val glowViolet = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x24A855F7
        }
        canvas.drawCircle(160f, 1180f, 320f, glowViolet)

        // Outer framing border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = 0x66F59E0B
        }
        canvas.drawRoundRect(RectF(42f, 42f, width - 42f, height - 42f), 40f, 40f, borderPaint)

        // Brand tag
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFDE68A.toInt()
            textSize = 34f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("G TRIPPIN' • COSMIC TRIP CARD", 86f, 126f, brandPaint)

        // Score Pill
        val scoreVal = friendReport?.combinedScore ?: reading.overallResonanceScore
        val scoreBox = RectF(740f, 82f, 994f, 174f)
        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33F59E0B }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = 0xFFF59E0B.toInt()
        }
        canvas.drawRoundRect(scoreBox, 24f, 24f, pillFill)
        canvas.drawRoundRect(scoreBox, 24f, 24f, pillStroke)
        val scorePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFDE68A.toInt()
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$scoreVal/100", 792f, 142f, scorePaint)

        // Destination Title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF8FAFC.toInt()
            textSize = 78f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.save()
        canvas.translate(86f, 230f)
        StaticLayout.Builder.obtain(reading.locationName, 0, reading.locationName.length, titlePaint, 900)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(2)
            .build()
            .draw(canvas)
        canvas.restore()

        val coordPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 30f
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText(
            "${"%.2f".format(reading.latitude)}°, ${"%.2f".format(reading.longitude)}°  •  ${reading.dominantTheme}",
            86f,
            408f,
            coordPaint
        )

        // Traveler(s) Pill
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC0F172A.toInt() }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0xFF334155.toInt()
        }

        val matchRect = RectF(86f, 455f, 994f, 680f)
        canvas.drawRoundRect(matchRect, 28f, 28f, cardFill)
        canvas.drawRoundRect(matchRect, 28f, 28f, cardStroke)

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA855F7.toInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            textSize = 33f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val topLineText = if (friendReport != null) {
            "CREW SYNASTRY: ${userName.ifBlank { "You" }} × ${friendReport.friendName}"
        } else {
            "TOP PLANETARY LINE: ${reading.dominantLines.firstOrNull()?.line?.label ?: "Open Cosmic Sky"}"
        }
        canvas.drawText(topLineText, 124f, 515f, labelPaint)

        val middleText = if (friendReport != null) {
            "${friendReport.hdDynamicTitle}\n${friendReport.sharedLines.firstOrNull()?.headline ?: reading.dominantTheme}"
        } else {
            "${reading.humanDesignAnalysis.take(150)}..."
        }
        canvas.save()
        canvas.translate(124f, 540f)
        StaticLayout.Builder.obtain(middleText, 0, middleText.length, bodyPaint, 830)
            .setMaxLines(3)
            .setLineSpacing(6f, 1f)
            .build()
            .draw(canvas)
        canvas.restore()

        // Brunch Verdict Card
        val verdictRect = RectF(86f, 720f, 994f, 1190f)
        canvas.drawRoundRect(verdictRect, 28f, 28f, cardFill)
        canvas.drawRoundRect(verdictRect, 28f, 28f, cardStroke)

        val verdictHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF59E0B.toInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("☕ THE BRUNCH VERDICT", 124f, 782f, verdictHeaderPaint)

        val verdictBody = friendReport?.brunchVerdict ?: reading.readingSummary
        canvas.save()
        canvas.translate(124f, 818f)
        StaticLayout.Builder.obtain(verdictBody, 0, verdictBody.length, bodyPaint, 830)
            .setMaxLines(7)
            .setLineSpacing(10f, 1f)
            .build()
            .draw(canvas)
        canvas.restore()

        // Footer
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF94A3B8.toInt()
            textSize = 27f
        }
        canvas.drawText(
            "Astrocartography & Human Design • Made on G Trippin'",
            86f,
            1330f,
            footerPaint
        )

        return bitmap
    }

    fun writeTripCardFile(
        context: Context,
        userName: String,
        reading: LocationReading,
        friendReport: FriendCompatibilityReport? = null
    ): File {
        val bitmap = renderTripCardBitmap(userName, reading, friendReport)
        val suffix = friendReport?.let { "_with_${slug(it.friendName)}" } ?: ""
        val file = File(exportsDir(context), "gtrippin_${slug(reading.locationName)}$suffix.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()
        return file
    }

    fun shareTripCardImage(
        context: Context,
        userName: String,
        reading: LocationReading,
        friendReport: FriendCompatibilityReport? = null
    ) {
        val file = writeTripCardFile(context, userName, reading, friendReport)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareText = if (friendReport != null) {
            "✨ Our G Trippin' Cosmic Trip Card for ${reading.locationName}: ${friendReport.combinedScore}/100! ${friendReport.brunchVerdict}"
        } else {
            "✨ My G Trippin' Cosmic Trip Card for ${reading.locationName}: ${reading.overallResonanceScore}/100 under ${reading.dominantLines.firstOrNull()?.line?.label ?: "Open Sky"}!"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Cosmic Trip Card"))
    }

    fun writeLocationPdfDossierFile(
        context: Context,
        profileData: DetailedLocationProfile,
        userNotes: String,
        vibeChecks: List<String>,
        auspiciousWindows: List<AuspiciousTravelWindow>
    ): File {
        val file = File(exportsDir(context), "gtrippin_dossier_${slug(profileData.reading.locationName)}.pdf")
        var pdf: PdfDocument? = null
        try {
            pdf = PdfDocument()
            val pageWidth = 595 // A4 points
            val pageHeight = 842
            val margin = 42f
            val contentWidth = (pageWidth - margin * 2).toInt()

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var page = pdf.startPage(pageInfo)
            var canvas = page.canvas
            var y = 52f

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0F172A.toInt()
                textSize = 22f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFB45309.toInt()
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF4C1D95.toInt()
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF1E293B.toInt()
                textSize = 10.5f
            }

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > pageHeight - 44f) {
                    pdf.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = pdf.startPage(pageInfo)
                    canvas = page.canvas
                    y = 48f
                }
            }

            fun drawWrapped(text: String, paint: TextPaint, spacingAfter: Float = 8f) {
                val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
                    .setLineSpacing(3f, 1f)
                    .build()
                ensureSpace(layout.height + spacingAfter)
                canvas.save()
                canvas.translate(margin, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + spacingAfter
            }

            drawWrapped("G TRIPPIN' • OFFLINE COSMIC TRIP DOSSIER", subtitlePaint, 4f)
            drawWrapped("${profileData.reading.locationName} (${profileData.cityInfo?.country ?: "Destination"})", titlePaint, 6f)
            drawWrapped(
                "Coordinates: ${"%.3f".format(profileData.reading.latitude)}°, ${"%.3f".format(profileData.reading.longitude)}°  •  Resonance: ${profileData.reading.overallResonanceScore}/100  •  HD Match: ${profileData.reading.humanDesignScore}/100",
                bodyPaint,
                12f
            )

            drawWrapped("THE BRUNCH VERDICT", sectionPaint, 4f)
            drawWrapped(profileData.brunchVerdict, bodyPaint, 12f)

            drawWrapped("DOMINANT & HISTORICAL PLANETARY LINES", sectionPaint, 4f)
            profileData.historicalPlanetaryLines.take(4).forEach { line ->
                drawWrapped("• ${line.eraLabel} (${line.yearRange}) — ${line.planet.displayName} ${line.angle.code} (${line.intensity}%): ${line.storySummary}", bodyPaint, 6f)
            }

            y += 6f
            drawWrapped("BIRTH CHART GREEN FLAGS (PROS)", sectionPaint, 4f)
            profileData.positiveInfluences.forEach { inf ->
                drawWrapped("✓ ${inf.title} [${inf.locationalLine}]: ${inf.explanation}", bodyPaint, 5f)
            }

            y += 6f
            drawWrapped("POTENTIAL WATCH-OUTS (CONS)", sectionPaint, 4f)
            profileData.negativeInfluences.forEach { inf ->
                drawWrapped("! ${inf.title} [${inf.locationalLine}]: ${inf.explanation}", bodyPaint, 5f)
            }

            if (auspiciousWindows.isNotEmpty()) {
                y += 6f
                drawWrapped("TOP AUSPICIOUS TRAVEL DATES", sectionPaint, 4f)
                auspiciousWindows.take(3).forEach { win ->
                    drawWrapped("★ ${win.dateRangeLabel} (${win.peakScore}%): ${win.windowTitle} — ${win.bestFor}", bodyPaint, 5f)
                }
            }

            if (userNotes.isNotBlank() || vibeChecks.isNotEmpty()) {
                y += 6f
                drawWrapped("PERSONAL NOTES & SAVED VIBE CHECKS", sectionPaint, 4f)
                if (userNotes.isNotBlank()) {
                    drawWrapped("Notes: $userNotes", bodyPaint, 6f)
                }
                vibeChecks.forEach { vc ->
                    drawWrapped("• $vc", bodyPaint, 4f)
                }
            }

            pdf.finishPage(page)
            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
            }
            if (file.length() > 0L) return file
        } catch (_: Throwable) {
            // Fall through to pure-Kotlin PDF-1.4 writer
        } finally {
            try {
                pdf?.close()
            } catch (_: Throwable) {
            }
        }

        val lines = buildList {
            add("G TRIPPIN' - OFFLINE COSMIC TRIP DOSSIER")
            add("${profileData.reading.locationName} (${profileData.cityInfo?.country ?: "Destination"})")
            add("Resonance: ${profileData.reading.overallResonanceScore}/100 | HD Match: ${profileData.reading.humanDesignScore}/100")
            add("Verdict: ${profileData.brunchVerdict}")
            profileData.positiveInfluences.take(3).forEach { add("+ ${it.title}: ${it.explanation}") }
            profileData.negativeInfluences.take(2).forEach { add("! ${it.title}: ${it.explanation}") }
            auspiciousWindows.take(3).forEach { add("* ${it.dateRangeLabel}: ${it.windowTitle} (${it.peakScore}%)") }
            if (userNotes.isNotBlank()) add("Notes: $userNotes")
            vibeChecks.forEach { add("Vibe: $it") }
        }
        writeMinimalTextPdf(file, lines)
        return file
    }

    private fun writeMinimalTextPdf(file: File, rawLines: List<String>) {
        fun escPdf(s: String): String = s
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .replace(Regex("[^\\x20-\\x7E]"), " ")

        val contentStream = buildString {
            appendLine("BT")
            appendLine("/F1 11 Tf")
            appendLine("42 790 Td")
            appendLine("15 TL")
            rawLines.take(40).forEachIndexed { idx, line ->
                val chunk = escPdf(line.take(92))
                if (idx == 0) appendLine("($chunk) Tj") else appendLine("T* ($chunk) Tj")
            }
            appendLine("ET")
        }
        val streamBytes = contentStream.toByteArray(Charsets.US_ASCII)

        val objs = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n$contentStream\nendstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        )

        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        objs.forEach { obj ->
            offsets.add(sb.length)
            sb.append(obj)
        }
        val xrefStart = sb.length
        sb.append("xref\n0 ${objs.size + 1}\n")
        sb.append("0000000000 65535 f \n")
        offsets.forEach { off ->
            sb.append(String.format(Locale.US, "%010d 00000 n \n", off))
        }
        sb.append("trailer\n<< /Size ${objs.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        file.writeBytes(sb.toString().toByteArray(Charsets.US_ASCII))
    }

    fun exportAndSharePdfDossier(
        context: Context,
        profileData: DetailedLocationProfile,
        userNotes: String,
        vibeChecks: List<String>,
        auspiciousWindows: List<AuspiciousTravelWindow>
    ) {
        val file = writeLocationPdfDossierFile(
            context = context,
            profileData = profileData,
            userNotes = userNotes,
            vibeChecks = vibeChecks,
            auspiciousWindows = auspiciousWindows
        )
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "G Trippin' Trip Guide: ${profileData.reading.locationName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export Trip Guide (PDF)"))
    }
}
