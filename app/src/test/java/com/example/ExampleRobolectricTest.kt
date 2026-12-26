package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.exams.ExamPackCodec
import com.example.data.exams.SeedExamBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `exam pack codec round trips all downloadable exam packs`() {
    assertEquals(6, SeedExamBank.downloadablePacks.size)
    val boards = SeedExamBank.downloadablePacks.flatMap { it.questions }.map { it.board }.toSet()
    assertTrue(boards.containsAll(listOf("Goethe", "TELC", "DTZ", "ÖSD", "TestDaF")))
    SeedExamBank.downloadablePacks.forEach { pack ->
      val json = ExamPackCodec.toJsonPack(pack.id, pack.title, pack.cefrLevel, pack.questions)
      val parsed = ExamPackCodec.parseJsonPack(json, "Fallback").getOrThrow()
      assertEquals(pack.questions.size, parsed.size)
      assertEquals(pack.questions.first().prompt, parsed.first().prompt)
      assertEquals(pack.title, parsed.first().packTitle)
    }
  }

  @Test
  fun `local course pack codec parses object and array json`() {
    val rawObject = """
      {
        "title": "My Custom Pack",
        "cefrLevel": "A2",
        "vocab": [
          { "german": "Kaffee", "article": "der", "meaningEn": "coffee", "meaningAz": "qəhvə", "meaningTr": "kahve" }
        ],
        "lessons": [
          {
            "id": "cafe",
            "titleDe": "Im Café",
            "titleEn": "At the Café",
            "introEn": "Order drinks politely.",
            "quizQuestion": "How to order politely?",
            "quizOptions": ["Gib Kaffee!", "Einen Kaffee, bitte."],
            "quizCorrectIndex": 1
          }
        ]
      }
    """.trimIndent()
    val parsedObj = com.example.data.downloads.LocalCoursePackCodec.parseJson(rawObject, "Fallback", packStamp = 42L).getOrThrow()
    assertEquals("My Custom Pack", parsedObj.title)
    assertEquals("A2", parsedObj.cefrLevel)
    assertEquals("lc_42_", parsedObj.lessonIdPrefix)
    assertEquals(1, parsedObj.vocab.size)
    assertEquals(1, parsedObj.lessons.size)
    assertEquals("lc_42_cafe", parsedObj.lessons[0].id)
    assertEquals(1, parsedObj.lessons[0].quizCorrectIndex)

    val rawArray = """
      [
        { "titleDe": "Hallo", "titleEn": "Hello", "quizOptions": ["Hallo", "Tschüss"], "quizCorrectIndex": 0 }
      ]
    """.trimIndent()
    val parsedArr = com.example.data.downloads.LocalCoursePackCodec.parseJson(rawArray, "Quick Pack", packStamp = 99L).getOrThrow()
    assertEquals("Quick Pack", parsedArr.title)
    assertEquals(1, parsedArr.lessons.size)
    assertEquals("lc_99_l_0", parsedArr.lessons[0].id)
  }

  @Test
  fun `gutendex json parser extracts german book metadata and infers tier`() {
    val gutendexSample = """
      {
        "results": [
          {
            "id": 22367,
            "title": "Die Verwandlung",
            "authors": [{"name": "Kafka, Franz"}],
            "subjects": ["Novels", "Psychological fiction"],
            "download_count": 4200,
            "formats": {
              "text/plain; charset=utf-8": "http://www.gutenberg.org/ebooks/22367.txt.utf-8"
            }
          }
        ]
      }
    """.trimIndent()
    val parsed = com.example.data.books.BookLibraryRepository.parseGutendexJson(gutendexSample, "B1")
    assertEquals(1, parsed.size)
    assertEquals("gutenberg_22367", parsed.first().id)
    assertEquals("Die Verwandlung", parsed.first().title)
    assertEquals("Kafka, Franz", parsed.first().author)
    assertEquals("B2", parsed.first().cefrLevel)
    assertTrue(parsed.first().downloadUrl.startsWith("https://"))
  }

  @Test
  fun `external book sources parse archive openlibrary and wikisource cleanly`() {
    val iaJson = """
      {
        "response": {
          "docs": [
            {"identifier": "dieverwandlung22367gut", "title": "Die Verwandlung", "creator": "Kafka, Franz", "downloads": 11460}
          ]
        }
      }
    """.trimIndent()
    val iaBooks = com.example.data.books.ExternalBookSources.parseInternetArchiveJson(iaJson)
    assertEquals(1, iaBooks.size)
    assertEquals("ia_dieverwandlung22367gut", iaBooks[0].id)
    assertEquals("ia_resolve://dieverwandlung22367gut", iaBooks[0].downloadUrl)
    assertEquals("https://archive.org/services/img/dieverwandlung22367gut", iaBooks[0].coverUrl)
    assertEquals("B2", iaBooks[0].cefrLevel)

    val iaFilesJson = """
      {
        "result": [
          {"name": "22367-8.txt_meta.txt"},
          {"name": "22367-8.txt"},
          {"name": "book_djvu.txt"}
        ]
      }
    """.trimIndent()
    assertEquals(
      "https://archive.org/download/dieverwandlung22367gut/22367-8.txt",
      com.example.data.books.ExternalBookSources.pickBestInternetArchiveTxtUrl("dieverwandlung22367gut", iaFilesJson),
    )

    val olJson = """
      {
        "docs": [
          {"key": "/works/OL498556W", "title": "Die Verwandlung", "author_name": ["Franz Kafka"], "cover_i": 12820198, "ebook_access": "public", "ia": ["isbn_999", "dieverwandlung0000unse"]},
          {"key": "/works/OL999W", "title": "Locked Book", "author_name": ["Someone"], "ebook_access": "borrowable", "ia": ["locked123"]}
        ]
      }
    """.trimIndent()
    val olBooks = com.example.data.books.ExternalBookSources.parseOpenLibraryJson(olJson)
    assertEquals(1, olBooks.size)
    assertEquals("ia_resolve://dieverwandlung0000unse", olBooks[0].downloadUrl)
    assertEquals("https://covers.openlibrary.org/b/id/12820198-M.jpg", olBooks[0].coverUrl)

    val wsJson = """
      {
        "query": {
          "search": [
            {"ns": 0, "title": "Der Prozess", "pageid": 1834, "wordcount": 57, "snippet": "FRANZ <span class=\"searchmatch\">KAFKA</span> Der Prozess"}
          ]
        }
      }
    """.trimIndent()
    val wsBooks = com.example.data.books.ExternalBookSources.parseWikisourceSearchJson(wsJson)
    assertEquals(1, wsBooks.size)
    assertEquals("ws_1834", wsBooks[0].id)
    assertTrue(wsBooks[0].downloadUrl.startsWith("wikisource_parse://"))
    assertEquals("FRANZ KAFKA Der Prozess", wsBooks[0].summaryEn)
  }

  @Test
  fun `wiktionary news rss and custom opds parsers extract structured entries`() {
    val wikiJson = """
      {
        "de": [
          {
            "partOfSpeech": "Noun",
            "definitions": [
              {"definition": "A <a href=\"/wiki/book\">book</a>, bound pages", "examples": ["Das Buch ist neu."]}
            ]
          }
        ]
      }
    """.trimIndent()
    val entry = com.example.data.dictionary.GermanDictionaryClient.parseWiktionaryJson("Buch", wikiJson)
    assertEquals("Noun", entry?.partOfSpeech)
    assertTrue(entry?.definitions?.firstOrNull()?.contains("book") == true)
    assertTrue(entry?.definitions?.firstOrNull()?.contains("<a") == false)

    val rssXml = """
      <rss version="2.0"><channel>
        <item>
          <title>Nachrichten aus Berlin</title>
          <description><![CDATA[<p>Heute scheint die Sonne &amp; es ist warm.</p>]]></description>
          <link>https://www.tagesschau.de/berlin</link>
          <pubDate>Mon, 21 Dec 2026 10:00:00 GMT</pubDate>
        </item>
      </channel></rss>
    """.trimIndent()
    val articles = com.example.data.news.GermanNewsRepository.parseRssOrRdfXml(rssXml, com.example.data.news.NewsFeedSource.TAGESSCHAU)
    assertEquals(1, articles.size)
    assertEquals("Nachrichten aus Berlin", articles[0].title)
    assertTrue(articles[0].summary.contains("Sonne & es ist warm"))
    assertEquals("https://www.tagesschau.de/berlin", articles[0].link)

    val opdsXml = """
      <feed>
        <entry>
          <title>Effi Briest</title>
          <author><name>Theodor Fontane</name></author>
          <summary>Ein klassischer Gesellschaftsroman.</summary>
          <link type="text/plain" href="/books/effi.txt"/>
        </entry>
      </feed>
    """.trimIndent()
    val opdsBooks = com.example.data.books.ReaderStateStore.parseGenericOpdsXml(opdsXml, "https://example.org/opds/feed.xml")
    assertEquals(1, opdsBooks.size)
    assertEquals("Effi Briest", opdsBooks[0].title)
    assertEquals("https://example.org/books/effi.txt", opdsBooks[0].downloadUrl)
  }

  @Test
  fun `librivox parser and custom deck csv round trip work cleanly`() {
    val archiveJson = """
      {"response":{"docs":[{"identifier":"maerchen_de","title":"Grimms Märchen","creator":["Gebrüder Grimm"],"downloads":9200}]}}
    """.trimIndent()
    val items = com.example.data.audio.LibriVoxRepository.parseArchiveAudiobooksJson(archiveJson)
    assertEquals(1, items.size)
    assertEquals("Grimms Märchen", items[0].title)
    assertEquals("Gebrüder Grimm", items[0].author)

    val tracksJson = """
      {"result":[{"name":"ch1_64kb.mp3","size":500},{"name":"01_froschkoenig.mp3","title":"Der Froschkönig","size":12000}]}
    """.trimIndent()
    val tracks = com.example.data.audio.LibriVoxRepository.parseArchiveAudioTracks("maerchen_de", tracksJson)
    assertEquals(1, tracks.size)
    assertEquals("Der Froschkönig", tracks[0].title)

    val deck = com.example.data.extras.CustomFlashcardDeck(
      id = "d1",
      name = "Work",
      description = "Office",
      cards = listOf(com.example.data.extras.CustomDeckCard("c1", "Besprechung", "die", "meeting", "Die Besprechung beginnt um zehn.")),
    )
    val csv = com.example.data.extras.LearnerExtrasStore.exportDeckToCsv(deck)
    val parsed = com.example.data.extras.LearnerExtrasStore.parseCsvToCards(csv)
    assertEquals(1, parsed.size)
    assertEquals("Besprechung", parsed[0].german)
    assertEquals("die", parsed[0].article)
    assertEquals("meeting", parsed[0].meaning)
  }
}


