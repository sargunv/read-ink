package dev.sargunv.ink

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class InkWebFontsTest {
  private val context = RuntimeEnvironment.getApplication()

  @Test
  fun everyFaceOpensByItsFileName() {
    assertEquals(18, InkWebFonts.faces.size)
    for (face in InkWebFonts.faces) {
      val stream = InkWebFonts.open(context, "/ink/fonts/${face.fileName}")
      assertNotNull(face.fileName, stream)
      stream!!.use { assertTrue(face.fileName, it.read() >= 0) }
    }
  }

  @Test
  fun otherNamesDoNotOpen() {
    assertNull(InkWebFonts.open(context, "/ink/fonts/../secrets.txt"))
    assertNull(InkWebFonts.open(context, "ink_literata_text_regular"))
  }

  @Test
  fun fontFaceRulesPointAtThePrefix() {
    val css = InkWebFonts.fontFaceCss("https://appassets.androidplatform.net/ink/fonts/")
    assertTrue(
      css.contains(
        "font-family: 'Literata'; " +
          "src: url('https://appassets.androidplatform.net/ink/fonts/literata-text-italic.ttf') " +
          "format('truetype'); font-weight: 400; font-style: italic;",
      ),
    )
  }
}
