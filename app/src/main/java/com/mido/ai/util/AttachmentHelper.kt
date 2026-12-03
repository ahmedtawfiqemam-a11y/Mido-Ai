package com.mido.ai.util

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import androidx.core.content.FileProvider
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.Locale
import java.util.zip.ZipInputStream

data class ImagePinComment(
    val number: Int,
    val xNorm: Float,
    val yNorm: Float,
    val comment: String
)

data class PendingAttachment(
    val type: Type,
    val displayName: String,
    val localImagePath: String? = null,
    val extractedText: String? = null,
    val originalImagePath: String? = null,
    val imagePins: List<ImagePinComment> = emptyList()
) {
    enum class Type { IMAGE, VIDEO, FILE }
}

object AttachmentHelper {

    private const val MAX_IMAGE_DIM = 1280
    private const val MAX_TEXT_CHARS = 24_000
    private const val MAX_BINARY_COPY_BYTES = 50L * 1024L * 1024L
    private const val MAX_AUDIO_WHISPER_BYTES = 18L * 1024L * 1024L

    fun readImageUriFromClipboard(context: Context): Uri? {
        return try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
            val clip = cm.primaryClip ?: return null
            val desc = cm.primaryClipDescription
            for (i in 0 until clip.itemCount) {
                val uri = clip.getItemAt(i).uri ?: continue
                val mime = context.contentResolver.getType(uri).orEmpty()
                if (mime.startsWith("image/") || (desc != null && desc.hasMimeType("image/*"))) {
                    return uri
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    /** Routes any picked/pasted URI (Image, Video, Audio, PDF, Office, Code/Text, Archive) cleanly. */
    suspend fun processAnyAttachment(
        context: Context,
        uri: Uri,
        transcribeAudio: (suspend (File) -> Result<String>)? = null
    ): PendingAttachment? {
        val name = getDisplayName(context, uri) ?: "ملف مرفق"
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.US)

        return when {
            mime.startsWith("image/") || ext in IMAGE_EXTS ->
                saveImageFromUri(context, uri)

            mime.startsWith("video/") || ext in VIDEO_EXTS ->
                processVideoFromUri(context, uri, name, transcribeAudio)

            mime.startsWith("audio/") || ext in AUDIO_EXTS ->
                processAudioFileFromUri(context, uri, name, ext, transcribeAudio)

            mime == "application/pdf" || ext == "pdf" ->
                processPdfFromUri(context, uri, name)

            ext in OFFICE_AND_DOC_ZIP_EXTS ->
                processOfficeOrArchiveFromUri(context, uri, name, ext)

            mime == "application/zip" || ext == "zip" ->
                processGenericZipFromUri(context, uri, name)

            else ->
                readTextOrMetadataFromUri(context, uri, name, mime)
        }
    }

    fun saveImageFromUri(context: Context, uri: Uri): PendingAttachment? {
        return try {
            val dir = File(context.filesDir, "attachments").apply { mkdirs() }
            val outFile = File(dir, "img_${System.currentTimeMillis()}.jpg")

            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val rawBytes = inputStream.use { it.readBytes() }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > MAX_IMAGE_DIM * 2 ||
                bounds.outHeight / sampleSize > MAX_IMAGE_DIM * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return null

            val rotated = rotateIfNeeded(decoded, rawBytes)
            val scaled = scaleDown(rotated, MAX_IMAGE_DIM)

            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos)
            }
            if (scaled != rotated) scaled.recycle()
            if (rotated != decoded) rotated.recycle()
            decoded.recycle()

            val name = getDisplayName(context, uri) ?: "صورة مرفقة"
            PendingAttachment(
                type = PendingAttachment.Type.IMAGE,
                displayName = name,
                localImagePath = outFile.absolutePath,
                originalImagePath = outFile.absolutePath
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun processPdfFromUri(context: Context, uri: Uri, name: String): PendingAttachment? {
        val tempPdf = copyUriToTempFile(context, uri, "doc_tmp.pdf", MAX_BINARY_COPY_BYTES) ?: return null
        return try {
            PDFBoxResourceLoader.init(context.applicationContext)
            var pageCount = 0
            val extracted = PDDocument.load(tempPdf).use { doc ->
                pageCount = doc.numberOfPages
                if (doc.isEncrypted) {
                    ""
                } else {
                    val stripper = PDFTextStripper().apply {
                        startPage = 1
                        endPage = minOf(pageCount, 40)
                    }
                    stripper.getText(doc).orEmpty().trim()
                }
            }

            if (extracted.length >= 25) {
                PendingAttachment(
                    type = PendingAttachment.Type.FILE,
                    displayName = name,
                    extractedText = buildString {
                        append("[ملف PDF: $name | عدد الصفحات: $pageCount]\n\n")
                        append(trimToCap(extracted))
                    }
                )
            } else {
                // Scanned or image-only PDF: render first up to 4 pages into a single crisp Vision grid.
                val rendered = renderScannedPdfGrid(context, uri)
                if (rendered != null) {
                    PendingAttachment(
                        type = PendingAttachment.Type.IMAGE,
                        displayName = name,
                        localImagePath = rendered.first.absolutePath,
                        extractedText = "[ملف PDF مصور ($pageCount صفحة) - تم عرض أول ${rendered.second} صفحات للقراءة البصرية]"
                    )
                } else {
                    PendingAttachment(
                        type = PendingAttachment.Type.FILE,
                        displayName = name,
                        extractedText = "[ملف PDF: $name | $pageCount صفحة]\nتعذر استخراج النص (قد يكون الملف محميا بكلمة مرور)."
                    )
                }
            }
        } catch (_: Exception) {
            null
        } finally {
            tempPdf.delete()
        }
    }

    private fun renderScannedPdfGrid(context: Context, uri: Uri): Pair<File, Int>? {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        val bitmaps = mutableListOf<Bitmap>()
        return try {
            val renderer = PdfRenderer(pfd)
            try {
                val pagesToRender = minOf(renderer.pageCount, 4)
                for (i in 0 until pagesToRender) {
                    val page = renderer.openPage(i)
                    try {
                        val bmp = Bitmap.createBitmap(620, 820, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    } finally {
                        page.close()
                    }
                }
            } finally {
                renderer.close()
            }
            if (bitmaps.isEmpty()) return null
            val labels = bitmaps.indices.map { "ص ${it + 1}" }
            val outFile = buildStoryboardGrid(context, bitmaps, labels, "pdf_scan") ?: return null
            outFile to bitmaps.size
        } catch (_: Exception) {
            null
        } finally {
            bitmaps.forEach { it.recycle() }
            runCatching { pfd.close() }
        }
    }

    private suspend fun processVideoFromUri(
        context: Context,
        uri: Uri,
        name: String,
        transcribeAudio: (suspend (File) -> Result<String>)?
    ): PendingAttachment? {
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        val labels = mutableListOf<String>()
        var durationMs = 0L

        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L

            val samplePercents = if (durationMs > 0L) {
                listOf(0.08, 0.33, 0.60, 0.86)
            } else {
                listOf(0.0)
            }
            for (pct in samplePercents) {
                val timeUs = (durationMs * pct).toLong() * 1000L
                val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    frames.add(scaleDown(frame, 640))
                    labels.add(formatTimestamp((durationMs * pct).toLong()))
                }
            }
        } catch (_: Exception) {
            // Best-effort extraction
        } finally {
            runCatching { retriever.release() }
        }

        val storyboard = if (frames.isNotEmpty()) {
            buildStoryboardGrid(context, frames, labels, "vid")
        } else {
            null
        }
        frames.forEach { it.recycle() }

        var transcriptText = ""
        if (transcribeAudio != null) {
            val tempAudio = File(context.cacheDir, "vid_audio_${System.currentTimeMillis()}.m4a")
            try {
                if (extractAudioToM4a(context, uri, tempAudio.absolutePath)) {
                    val res = transcribeAudio(tempAudio)
                    transcriptText = res.getOrNull()?.trim().orEmpty()
                }
            } finally {
                tempAudio.delete()
            }
        }

        if (storyboard == null && transcriptText.isBlank()) return null

        val durationLabel = if (durationMs > 0L) formatTimestamp(durationMs) else "غير محددة"
        val summary = buildString {
            append("[فيديو مرفق: $name | المدة: $durationLabel]\n")
            if (storyboard != null) {
                append("الصورة المرفقة تحتوي على 4 لقطات موزعة زمنيا من الفيديو.\n")
            }
            if (transcriptText.isNotBlank()) {
                append("\n[تفريغ الصوت المسموع داخل الفيديو]:\n")
                append(trimToCap(transcriptText))
            }
        }

        return PendingAttachment(
            type = if (storyboard != null) PendingAttachment.Type.VIDEO else PendingAttachment.Type.FILE,
            displayName = name,
            localImagePath = storyboard?.absolutePath,
            extractedText = summary
        )
    }

    private fun extractAudioToM4a(context: Context, videoUri: Uri, dstPath: String): Boolean {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        return try {
            extractor.setDataSource(context, videoUri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return false

            extractor.selectTrack(audioTrackIndex)
            muxer = MediaMuxer(dstPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val dstTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val maxInput = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceIn(65_536, 1_048_576)
            } else {
                512 * 1024
            }
            val buffer = ByteBuffer.allocate(maxInput)
            val info = MediaCodec.BufferInfo()
            var writtenBytes = 0L

            while (writtenBytes < MAX_AUDIO_WHISPER_BYTES) {
                info.offset = 0
                info.size = extractor.readSampleData(buffer, 0)
                if (info.size < 0) break
                info.presentationTimeUs = extractor.sampleTime
                info.flags = extractor.sampleFlags
                muxer.writeSampleData(dstTrack, buffer, info)
                writtenBytes += info.size
                extractor.advance()
            }
            writtenBytes > 0L
        } catch (_: Exception) {
            false
        } finally {
            runCatching { extractor.release() }
            runCatching {
                muxer?.stop()
                muxer?.release()
            }
        }
    }

    private suspend fun processAudioFileFromUri(
        context: Context,
        uri: Uri,
        name: String,
        ext: String,
        transcribeAudio: (suspend (File) -> Result<String>)?
    ): PendingAttachment? {
        if (transcribeAudio == null) return null
        val safeExt = ext.ifBlank { "m4a" }
        val tempAudio = copyUriToTempFile(context, uri, "audio_tmp.$safeExt", MAX_AUDIO_WHISPER_BYTES)
            ?: return null
        return try {
            val res = transcribeAudio(tempAudio)
            val text = res.getOrNull()?.trim().orEmpty()
            if (text.isBlank()) {
                val err = res.exceptionOrNull()?.localizedMessage ?: "تعذر تفريغ الملف الصوتي"
                PendingAttachment(
                    type = PendingAttachment.Type.FILE,
                    displayName = name,
                    extractedText = "[ملف صوتي: $name]\nملاحظة: $err"
                )
            } else {
                PendingAttachment(
                    type = PendingAttachment.Type.FILE,
                    displayName = name,
                    extractedText = "[تفريغ الملف الصوتي ($name)]:\n${trimToCap(text)}"
                )
            }
        } finally {
            tempAudio.delete()
        }
    }

    private fun processOfficeOrArchiveFromUri(
        context: Context,
        uri: Uri,
        name: String,
        ext: String
    ): PendingAttachment? {
        return try {
            val sharedStrings = mutableListOf<String>()
            val sheets = linkedMapOf<String, ByteArray>()
            val textChunks = StringBuilder()

            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        if (entry.isDirectory) continue
                        val entryName = entry.name.lowercase(Locale.US)
                        val bytes = zis.readBytes()

                        when {
                            ext == "docx" && (entryName == "word/document.xml" || entryName.startsWith("word/header") || entryName.startsWith("word/footer")) ->
                                textChunks.append(extractXmlText(bytes, newlineTags = setOf("p", "tr"), tabTags = setOf("tc"))).append('\n')

                            ext == "pptx" && entryName.startsWith("ppt/slides/slide") && entryName.endsWith(".xml") -> {
                                textChunks.append("\n--- $entryName ---\n")
                                textChunks.append(extractXmlText(bytes, newlineTags = setOf("p"), tabTags = emptySet())).append('\n')
                            }

                            ext == "xlsx" && entryName == "xl/sharedstrings.xml" ->
                                sharedStrings.addAll(parseXlsxSharedStrings(bytes))

                            ext == "xlsx" && entryName.startsWith("xl/worksheets/sheet") && entryName.endsWith(".xml") ->
                                sheets[entryName] = bytes

                            ext in setOf("odt", "ods", "odp") && entryName == "content.xml" ->
                                textChunks.append(extractXmlText(bytes, newlineTags = setOf("p", "h", "table-row"), tabTags = setOf("table-cell"))).append('\n')

                            ext == "epub" && (entryName.endsWith(".xhtml") || entryName.endsWith(".html")) ->
                                textChunks.append(extractXmlText(bytes, newlineTags = setOf("p", "div", "li", "h1", "h2", "h3"), tabTags = emptySet())).append('\n')
                        }
                        zis.closeEntry()
                    }
                }
            } ?: return null

            if (ext == "xlsx" && sheets.isNotEmpty()) {
                for ((sheetName, bytes) in sheets) {
                    textChunks.append("\n--- $sheetName ---\n")
                    textChunks.append(parseXlsxSheet(bytes, sharedStrings)).append('\n')
                }
            }

            val clean = trimToCap(textChunks.toString().trim())
            if (clean.isBlank()) return null

            PendingAttachment(
                type = PendingAttachment.Type.FILE,
                displayName = name,
                extractedText = "[محتوى مستند ${ext.uppercase(Locale.US)}: $name]\n\n$clean"
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun processGenericZipFromUri(context: Context, uri: Uri, name: String): PendingAttachment? {
        return try {
            val summary = StringBuilder("[أرشيف ZIP: $name]\nالملفات الداخلية:\n")
            var count = 0
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        if (!entry.isDirectory) {
                            count++
                            if (count <= 60) {
                                summary.append("- ${entry.name}\n")
                            }
                        }
                        zis.closeEntry()
                    }
                }
            } ?: return null
            if (count > 60) summary.append("... و${count - 60} ملفات أخرى\n")

            PendingAttachment(
                type = PendingAttachment.Type.FILE,
                displayName = name,
                extractedText = trimToCap(summary.toString())
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun readTextOrMetadataFromUri(
        context: Context,
        uri: Uri,
        name: String,
        mime: String
    ): PendingAttachment? {
        return try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val buf = ByteArray(131_072)
                val out = mutableListOf<ByteArray>()
                var total = 0
                while (total < MAX_TEXT_CHARS * 4) {
                    val r = input.read(buf)
                    if (r <= 0) break
                    out.add(buf.copyOf(r))
                    total += r
                }
                val combined = ByteArray(total)
                var pos = 0
                for (chunk in out) {
                    System.arraycopy(chunk, 0, combined, pos, chunk.size)
                    pos += chunk.size
                }
                combined
            } ?: return null

            if (rawBytes.isEmpty()) return null

            if (looksLikeBinary(rawBytes)) {
                return PendingAttachment(
                    type = PendingAttachment.Type.FILE,
                    displayName = name,
                    extractedText = "[ملف مرفق: $name | النوع: ${mime.ifBlank { "binary" }} | الحجم المقروء: ${rawBytes.size / 1024} KB]\nملاحظة: هذا الملف بصيغة ثنائية غير نصية ولا يحتوي على نص مباشر قابل للقراءة."
                )
            }

            val text = trimToCap(String(rawBytes, Charsets.UTF_8).trim())
            if (text.isBlank()) return null

            PendingAttachment(
                type = PendingAttachment.Type.FILE,
                displayName = name,
                extractedText = text
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun extractXmlText(
        xmlBytes: ByteArray,
        newlineTags: Set<String>,
        tabTags: Set<String>
    ): String {
        val sb = StringBuilder()
        val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
        parser.setInput(xmlBytes.inputStream(), "UTF-8")
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.TEXT -> sb.append(parser.text)
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase(Locale.US)
                    if (tag in newlineTags && sb.isNotEmpty() && sb.last() != '\n') {
                        sb.append('\n')
                    } else if (tag in tabTags && sb.isNotEmpty()) {
                        sb.append(" | ")
                    }
                }
            }
            event = parser.next()
        }
        return sb.toString()
    }

    private fun parseXlsxSharedStrings(xmlBytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
        parser.setInput(xmlBytes.inputStream(), "UTF-8")
        var inSi = false
        val current = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> if (parser.name == "si") {
                    inSi = true
                    current.clear()
                }
                XmlPullParser.TEXT -> if (inSi) current.append(parser.text)
                XmlPullParser.END_TAG -> if (parser.name == "si") {
                    result.add(current.toString())
                    inSi = false
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseXlsxSheet(xmlBytes: ByteArray, sharedStrings: List<String>): String {
        val sb = StringBuilder()
        val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
        parser.setInput(xmlBytes.inputStream(), "UTF-8")
        var cellType = ""
        var inVal = false
        val valBuf = StringBuilder()
        var rowHasData = false
        var event = parser.eventType

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> rowHasData = false
                    "c" -> cellType = parser.getAttributeValue(null, "t").orEmpty()
                    "v", "t" -> {
                        inVal = true
                        valBuf.clear()
                    }
                }
                XmlPullParser.TEXT -> if (inVal) valBuf.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v", "t" -> {
                        inVal = false
                        val raw = valBuf.toString().trim()
                        val text = if (cellType == "s") {
                            raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: raw
                        } else {
                            raw
                        }
                        if (text.isNotEmpty()) {
                            if (rowHasData) sb.append(" | ")
                            sb.append(text)
                            rowHasData = true
                        }
                    }
                    "row" -> if (rowHasData) sb.append('\n')
                }
            }
            event = parser.next()
        }
        return sb.toString()
    }

    private fun buildStoryboardGrid(
        context: Context,
        tiles: List<Bitmap>,
        labels: List<String>,
        prefix: String
    ): File? {
        if (tiles.isEmpty()) return null
        val cols = if (tiles.size == 1) 1 else 2
        val rows = (tiles.size + cols - 1) / cols
        val tileW = 620
        val tileH = 440
        val pad = 12
        val totalW = cols * tileW + (cols + 1) * pad
        val totalH = rows * tileH + (rows + 1) * pad

        val outBmp = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBmp)
        canvas.drawColor(Color.rgb(16, 16, 20))

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 0, 0, 0) }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            isFakeBoldText = true
        }

        tiles.forEachIndexed { idx, tile ->
            val col = idx % cols
            val row = idx / cols
            val left = pad + col * (tileW + pad)
            val top = pad + row * (tileH + pad)
            val dst = Rect(left, top, left + tileW, top + tileH)
            canvas.drawBitmap(tile, null, dst, null)

            val label = labels.getOrNull(idx).orEmpty()
            if (label.isNotEmpty()) {
                val tw = textPaint.measureText(label)
                canvas.drawRoundRect(
                    left + 10f,
                    top + 10f,
                    left + tw + 28f,
                    top + 48f,
                    12f,
                    12f,
                    badgePaint
                )
                canvas.drawText(label, left + 19f, top + 38f, textPaint)
            }
        }

        val dir = File(context.filesDir, "attachments").apply { mkdirs() }
        val outFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            outBmp.compress(Bitmap.CompressFormat.JPEG, 85, fos)
        }
        outBmp.recycle()
        return outFile
    }

    private fun copyUriToTempFile(
        context: Context,
        uri: Uri,
        fileName: String,
        maxBytes: Long
    ): File? {
        val outFile = File(context.cacheDir, "${System.currentTimeMillis()}_$fileName")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16_384)
                    var total = 0L
                    while (total < maxBytes) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        output.write(buf, 0, read)
                    }
                }
            } ?: return null
            outFile
        } catch (_: Exception) {
            outFile.delete()
            null
        }
    }

    private fun looksLikeBinary(bytes: ByteArray): Boolean {
        val sampleLen = minOf(bytes.size, 2048)
        var nonPrintable = 0
        for (i in 0 until sampleLen) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return true
            if (b < 0x09 || (b in 0x0E..0x1F)) nonPrintable++
        }
        return nonPrintable > sampleLen * 0.15
    }

    private fun trimToCap(text: String): String =
        if (text.length > MAX_TEXT_CHARS) {
            text.take(MAX_TEXT_CHARS) + "\n\n[... تم اقتطاع باقي المحتوى لتوافق الحدود المجانية ...]"
        } else {
            text
        }

    private fun formatTimestamp(ms: Long): String {
        val secTotal = (ms / 1000L).coerceAtLeast(0L)
        val mins = secTotal / 60L
        val secs = secTotal % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun encodeImageFileToDataUrl(path: String): String? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val bytes = file.readBytes()
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:image/jpeg;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    fun getDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    return cursor.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun rotateIfNeeded(bitmap: Bitmap, rawBytes: ByteArray): Bitmap {
        return try {
            val exif = ExifInterface(rawBytes.inputStream())
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) return bitmap
            val matrix = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    fun renderEditedAndPinnedImage(
        context: Context,
        sourcePath: String,
        cropLeft: Float = 0f,
        cropTop: Float = 0f,
        cropRight: Float = 1f,
        cropBottom: Float = 1f,
        rotationDegrees: Int = 0,
        pins: List<ImagePinComment> = emptyList(),
        accentArgb: Int = Color.rgb(168, 85, 247),
        onAccentArgb: Int = Color.WHITE
    ): String? {
        return try {
            val raw = BitmapFactory.decodeFile(sourcePath) ?: return null
            val rotated = if (rotationDegrees % 360 != 0) {
                val matrix = Matrix().apply { postRotate((rotationDegrees % 360).toFloat()) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else {
                raw
            }

            val l = (cropLeft.coerceIn(0f, 0.95f) * rotated.width).toInt()
            val t = (cropTop.coerceIn(0f, 0.95f) * rotated.height).toInt()
            val r = (cropRight.coerceIn(cropLeft + 0.05f, 1f) * rotated.width).toInt()
            val b = (cropBottom.coerceIn(cropTop + 0.05f, 1f) * rotated.height).toInt()
            val cw = (r - l).coerceAtLeast(16)
            val ch = (b - t).coerceAtLeast(16)

            val cropped = if (l > 0 || t > 0 || cw < rotated.width || ch < rotated.height) {
                Bitmap.createBitmap(rotated, l, t, cw, ch).also {
                    if (it !== rotated) rotated.recycle()
                }
            } else {
                rotated
            }

            val scaled = scaleDown(cropped, MAX_IMAGE_DIM).also {
                if (it !== cropped) cropped.recycle()
            }

            val finalBitmap = if (pins.isNotEmpty()) {
                val mutable = scaled.copy(Bitmap.Config.ARGB_8888, true)
                if (mutable !== scaled) scaled.recycle()
                val canvas = Canvas(mutable)
                val minSide = minOf(mutable.width, mutable.height).toFloat().coerceAtLeast(200f)
                val badgeRadius = (minSide * 0.038f).coerceIn(20f, 44f)

                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(140, 0, 0, 0)
                    style = Paint.Style.FILL
                }
                val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.FILL
                }
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentArgb
                    style = Paint.Style.FILL
                }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = onAccentArgb
                    textAlign = Paint.Align.CENTER
                    textSize = badgeRadius * 1.15f
                    typeface = Typeface.DEFAULT_BOLD
                }

                pins.forEachIndexed { idx, pin ->
                    val cx = pin.xNorm.coerceIn(0.02f, 0.98f) * mutable.width
                    val cy = pin.yNorm.coerceIn(0.02f, 0.98f) * mutable.height
                    canvas.drawCircle(cx, cy + badgeRadius * 0.14f, badgeRadius * 1.18f, shadowPaint)
                    canvas.drawCircle(cx, cy, badgeRadius * 1.15f, outerRingPaint)
                    canvas.drawCircle(cx, cy, badgeRadius, fillPaint)
                    val label = (idx + 1).toString()
                    val yOffset = -(textPaint.descent() + textPaint.ascent()) / 2f
                    canvas.drawText(label, cx, cy + yOffset, textPaint)
                }
                mutable
            } else {
                scaled
            }

            val dir = File(context.filesDir, "attachments").apply { mkdirs() }
            val outFile = File(dir, "edited_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            finalBitmap.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun createArtifactShareIntent(
        context: Context,
        fileName: String,
        content: String
    ): Intent? {
        return try {
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "artifact.txt" }
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val outFile = File(dir, safeName)
            outFile.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val mime = when (safeName.substringAfterLast('.', "").lowercase(Locale.US)) {
                "html", "htm" -> "text/html"
                "json" -> "application/json"
                "py", "kt", "js", "ts", "css", "md", "txt", "csv" -> "text/plain"
                else -> "application/octet-stream"
            }
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, safeName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true)
    }

    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "bmp", "gif", "heic", "heif")
    private val VIDEO_EXTS = setOf("mp4", "mov", "mkv", "webm", "3gp", "avi", "m4v")
    private val AUDIO_EXTS = setOf("mp3", "m4a", "wav", "ogg", "aac", "flac", "opus")
    private val OFFICE_AND_DOC_ZIP_EXTS = setOf("docx", "xlsx", "pptx", "odt", "ods", "odp", "epub")
}
