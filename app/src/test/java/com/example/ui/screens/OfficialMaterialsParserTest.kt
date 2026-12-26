package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfficialMaterialsParserTest {
    @Test
    fun readsFileLinksFromPracticePage() {
        val html = """<a href="/x/a1.pdf">Set <b>A1</b></a> <a href="//cdn.example/h.mp3?v=1">Audio</a> <a href="/page.html">No</a>"""
        val urls = parsePage(html).map { it.url }
        assertEquals(listOf("https://www.goethe.de/x/a1.pdf", "https://cdn.example/h.mp3?v=1"), urls)
    }
}
