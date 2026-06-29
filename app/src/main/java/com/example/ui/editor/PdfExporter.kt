package com.example.ui.editor

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.Document
import java.io.File
import java.io.FileOutputStream

object PdfExporter {

    fun exportToPdfAndShare(context: Context, document: Document) {
        try {
            val pdfDocument = PdfDocument()
            
            // Page Configuration: A4 is 595 x 842 points (1/72 inch)
            val pageWidth = 595
            val pageHeight = 842
            val margin = 50
            val contentWidth = pageWidth - (margin * 2)

            // Setup paints
            val titlePaint = TextPaint().apply {
                color = Color.BLACK
                textSize = 24f
                isAntiAlias = true
                isUnderlineText = false
                strokeWidth = 2f
            }

            val bodyPaint = TextPaint().apply {
                color = Color.DKGRAY
                textSize = 12f
                isAntiAlias = true
            }

            val headingPaint = TextPaint().apply {
                color = Color.rgb(2, 136, 209) // Primary Blue
                textSize = 16f
                isAntiAlias = true
            }

            // Create pages sequentially
            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas
            var currentY = margin.toFloat()

            // Draw Document Title
            val titleLayout = createStaticLayout(document.title, titlePaint, contentWidth)
            titleLayout.draw(canvas, margin.toFloat(), currentY)
            currentY += titleLayout.height + 24f

            // Parse document content line-by-line and render
            val lines = document.content.split("\n")
            for (line in lines) {
                if (line.isBlank()) {
                    currentY += 12f
                    continue
                }

                // Decide style
                val paintToUse: TextPaint
                val textToDraw: String
                val topPadding: Float

                if (line.startsWith("#")) {
                    val hLevel = line.takeWhile { it == '#' }.length
                    if (hLevel in 1..6 && line.length > hLevel && line[hLevel] == ' ') {
                        paintToUse = headingPaint.apply {
                            textSize = when (hLevel) {
                                1 -> 20f
                                2 -> 16f
                                else -> 14f
                            }
                        }
                        textToDraw = line.drop(hLevel + 1)
                        topPadding = 18f
                    } else {
                        paintToUse = bodyPaint
                        textToDraw = line
                        topPadding = 6f
                    }
                } else if (line.startsWith(">")) {
                    paintToUse = TextPaint(bodyPaint).apply {
                        color = Color.rgb(46, 125, 50) // Green
                        textSkewX = -0.25f
                    }
                    textToDraw = line.drop(1).trim()
                    topPadding = 8f
                } else {
                    paintToUse = bodyPaint
                    textToDraw = line
                    topPadding = 6f
                }

                val layout = createStaticLayout(textToDraw, paintToUse, contentWidth)
                
                // Page-break check
                if (currentY + layout.height + topPadding + margin > pageHeight) {
                    pdfDocument.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    currentY = margin.toFloat()
                } else {
                    currentY += topPadding
                }

                layout.draw(canvas, margin.toFloat(), currentY)
                currentY += layout.height
            }

            pdfDocument.finishPage(page)

            // Save file in app caches so we can share it easily via FileProvider
            val cacheFile = File(context.cacheDir, "${document.title.replace(" ", "_")}.pdf")
            val outputStream = FileOutputStream(cacheFile)
            pdfDocument.writeTo(outputStream)
            pdfDocument.close()
            outputStream.close()

            // Trigger Share Intent
            sharePdfFile(context, cacheFile)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "导出PDF失败: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun createStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.25f)
                .setIncludePad(false)
                .build()
        } else {
            @Suppress("DEPRECATION")
            StaticLayout(
                text,
                paint,
                width,
                Layout.Alignment.ALIGN_NORMAL,
                1.25f,
                0f,
                false
            )
        }
    }

    private fun StaticLayout.draw(canvas: Canvas, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        this.draw(canvas)
        canvas.restore()
    }

    private fun sharePdfFile(context: Context, file: File) {
        val uri: Uri = try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: IllegalArgumentException) {
            Uri.fromFile(file)
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "导出并分享 Markdown 文档"))
    }
}
