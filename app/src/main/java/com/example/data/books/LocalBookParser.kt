package com.example.data.books

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

data class ParsedLocalBook(
    val title: String,
    val author: String,
    val text: String,
    val formatLabel: String,
)

object LocalBookParser {

    private const val MAX_ENTRY_BYTES = 8 * 1024 * 1024
    private const val MAX_TOTAL_EPUB_BYTES = 32 * 1024 * 1024

    fun parseEpub(input: InputStream, fallbackTitle: String = "Imported EPUB"): Result<ParsedLocalBook> = runCatching {
        val entries = linkedMapOf<String, ByteArray>()
        var totalRead = 0
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name.replace('\\', '/').trimStart('/')
                if (!entry.isDirectory && name.isNotBlank()) {
                    val lower = name.lowercase()
                    val isUseful = lower.endsWith(".xml") || lower.endsWith(".opf") ||
                        lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")
                    if (isUseful && totalRead < MAX_TOTAL_EPUB_BYTES) {
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var entryBytes = 0
                        while (true) {
                            val r = zip.read(buf)
                            if (r == -1) break
                            entryBytes += r
                            if (entryBytes > MAX_ENTRY_BYTES) break
                            out.write(buf, 0, r)
                        }
                        totalRead += entryBytes
                        entries[name] = out.toByteArray()
                    }
                }
                zip.closeEntry()
            }
        }
        require(entries.isNotEmpty()) { "EPUB archive did not contain readable text chapters." }

        val containerXml = entries.entries.firstOrNull {
            it.key.equals("META-INF/container.xml", ignoreCase = true)
        }?.value?.toString(Charsets.UTF_8).orEmpty()

        val opfPath = Regex("""full-path\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(containerXml)?.groupValues?.get(1)?.trimStart('/')
            ?: entries.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }

        val opfDir = opfPath?.substringBeforeLast('/', missingDelimiterValue = "").orEmpty()
        val opfXml = opfPath?.let { p ->
            entries.entries.firstOrNull { it.key.equals(p, ignoreCase = true) }?.value?.toString(Charsets.UTF_8)
        }.orEmpty()

        val extractedTitle = decodeHtmlEntities(
            Regex("""<dc:title[^>]*>(.*?)</dc:title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .find(opfXml)?.groupValues?.get(1).orEmpty()
        ).replace(Regex("<[^>]+>"), "").trim().ifBlank { fallbackTitle }

        val extractedAuthor = decodeHtmlEntities(
            Regex("""<dc:creator[^>]*>(.*?)</dc:creator>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .find(opfXml)?.groupValues?.get(1).orEmpty()
        ).replace(Regex("<[^>]+>"), "").trim().ifBlank { "Local EPUB" }

        val orderedHtmlPaths = extractEpubSpinePaths(opfXml, opfDir, entries.keys)
        val sections = orderedHtmlPaths.mapNotNull { path ->
            val bytes = entries[path]
                ?: entries.entries.firstOrNull { it.key.equals(path, ignoreCase = true) }?.value
                ?: return@mapNotNull null
            val plain = stripHtmlToPlainText(bytes.toString(Charsets.UTF_8))
            plain.takeIf { it.length >= 20 }
        }

        val combined = sections.joinToString("\n\n").trim()
        require(combined.isNotBlank()) { "Could not extract readable text from this EPUB (it may be DRM-protected or image-only)." }

        ParsedLocalBook(
            title = extractedTitle,
            author = extractedAuthor,
            text = combined,
            formatLabel = "Local EPUB",
        )
    }

    private fun extractEpubSpinePaths(
        opfXml: String,
        opfDir: String,
        allKeys: Set<String>,
    ): List<String> {
        if (opfXml.isNotBlank()) {
            val manifest = linkedMapOf<String, String>()
            val itemRegex = Regex("""<item\b[^>]*>""", RegexOption.IGNORE_CASE)
            val idAttr = Regex("""\bid\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            val hrefAttr = Regex("""\bhref\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            val mediaAttr = Regex("""\bmedia-type\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

            for (m in itemRegex.findAll(opfXml)) {
                val tag = m.value
                val id = idAttr.find(tag)?.groupValues?.get(1) ?: continue
                val href = hrefAttr.find(tag)?.groupValues?.get(1)?.substringBefore('#') ?: continue
                val media = mediaAttr.find(tag)?.groupValues?.get(1).orEmpty().lowercase()
                if (media.isBlank() || media.contains("html") || media.contains("xml")) {
                    val resolved = if (opfDir.isBlank()) href else "$opfDir/$href"
                    manifest[id] = resolved.replace("//", "/").trimStart('/')
                }
            }

            val idrefRegex = Regex("""<itemref\b[^>]*\bidref\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            val spinePaths = idrefRegex.findAll(opfXml).mapNotNull { manifest[it.groupValues[1]] }.toList()
            if (spinePaths.isNotEmpty()) return spinePaths
        }
        return allKeys.filter {
            val l = it.lowercase()
            (l.endsWith(".xhtml") || l.endsWith(".html") || l.endsWith(".htm")) && !l.contains("toc")
        }.sorted()
    }

    fun parsePdf(
        context: Context,
        input: InputStream,
        fallbackTitle: String = "Imported PDF",
    ): Result<ParsedLocalBook> = runCatching {
        PDFBoxResourceLoader.init(context.applicationContext)
        PDDocument.load(input).use { doc ->
            require(!doc.isEncrypted) { "This PDF is password-protected or encrypted." }
            val stripper = PDFTextStripper().apply {
                sortByPosition = true
                startPage = 1
                endPage = minOf(doc.numberOfPages, 600)
            }
            val raw = stripper.getText(doc).orEmpty()
            val cleaned = raw.replace("\r\n", "\n")
                .replace(Regex("""[ \t]+\n"""), "\n")
                .replace(Regex("""\n{3,}"""), "\n\n")
                .trim()
            require(cleaned.length >= 20) {
                "Could not extract text from this PDF (it may contain scanned images instead of selectable text)."
            }
            val info = doc.documentInformation
            val title = info?.title?.trim().orEmpty().ifBlank { fallbackTitle }
            val author = info?.author?.trim().orEmpty().ifBlank { "Local PDF" }
            ParsedLocalBook(
                title = title,
                author = author,
                text = cleaned,
                formatLabel = "Local PDF (${doc.numberOfPages}p)",
            )
        }
    }

    fun stripHtmlToPlainText(rawHtml: String): String {
        if (rawHtml.isBlank()) return ""
        var text = rawHtml
            .replace(Regex("""<head\b[^>]*>.*?</head>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
            .replace(Regex("""<style\b[^>]*>.*?</style>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
            .replace(Regex("""<script\b[^>]*>.*?</script>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
            .replace(Regex("""<div[^>]*id\s*=\s*["']textdaten["'][^>]*>.*?</table>\s*</div>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
            .replace(Regex("""<table[^>]*class\s*=\s*["'][^"']*ws-noexport[^"']*["'][^>]*>.*?</table>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""</?(p|div|h[1-6]|li|tr|blockquote|section|article)\b[^>]*>""", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("""<[^>]+>"""), "")
        text = decodeHtmlEntities(text)
        return text
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(Regex("""[ \t\u00A0]+"""), " ")
            .replace(Regex(""" *\n *"""), "\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&nbsp;", " ")
            .replace("&#160;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&auml;", "ä").replace("&Auml;", "Ä")
            .replace("&ouml;", "ö").replace("&Ouml;", "Ö")
            .replace("&uuml;", "ü").replace("&Uuml;", "Ü")
            .replace("&szlig;", "ß")
            .replace("&bdquo;", "„").replace("&ldquo;", "“").replace("&rdquo;", "”")
            .replace("&ndash;", "–").replace("&mdash;", "—").replace("&hellip;", "…")
            .replace("&laquo;", "«").replace("&raquo;", "»")
            .replace(Regex("""&#x([0-9a-fA-F]+);""")) { m ->
                m.groupValues[1].toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
            }
            .replace(Regex("""&#(\d+);""")) { m ->
                m.groupValues[1].toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
            }
    }
}
