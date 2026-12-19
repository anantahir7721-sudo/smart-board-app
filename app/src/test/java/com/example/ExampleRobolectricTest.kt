package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.BoardPageData
import com.example.data.PageSerializer
import com.example.data.TableElement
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
  fun `table element serializes and deserializes cleanly`() {
    val tbl = TableElement(
      id = "t1",
      x = 50f,
      y = 75f,
      rows = 2,
      cols = 2,
      cells = listOf(listOf("Formula", "Unit"), listOf("E=mc²", "J")),
      headerRow = true,
      scaleFactor = 1.2f,
    )
    val page = BoardPageData(tables = listOf(tbl))
    val json = PageSerializer.serializePage(page)
    val restored = PageSerializer.deserializePage("p1", 0, json)
    assertEquals(1, restored.tables.size)
    assertEquals("E=mc²", restored.tables.first().cells[1][0])
    assertEquals(2, restored.tables.first().cols)
    assertEquals(1.2f, restored.tables.first().scaleFactor, 0.05f)
  }
}
