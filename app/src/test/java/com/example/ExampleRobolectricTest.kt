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
}
