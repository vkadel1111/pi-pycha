package ai.pi.jetbrains

import ai.pi.jetbrains.ide.PiFileRef
import ai.pi.jetbrains.ide.PiIdeContext
import ai.pi.jetbrains.ide.PiJson
import ai.pi.jetbrains.ide.PiSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PiIdeContextTest {

    private val file = PiFileRef("src/app.py", "/home/dev/proj/src/app.py", "Python")

    @Test
    fun `reference without selection points at the file`() {
        assertEquals("@src/app.py", context(selection = null).reference())
    }

    @Test
    fun `reference collapses a single line selection`() {
        assertEquals("@src/app.py#L12", context(PiSelection(12, 12, "x = 1")).reference())
    }

    @Test
    fun `reference keeps a multi line range`() {
        assertEquals("@src/app.py#L12-20", context(PiSelection(12, 20, "...")).reference())
    }

    @Test
    fun `reference is null without an open file`() {
        assertEquals(null, context(selection = null).copy(activeFile = null).reference())
    }

    @Test
    fun `json contains the active file and selection`() {
        val json = context(PiSelection(1, 2, "a\nb")).toJson()
        assertTrue(json, json.contains("\"path\":\"src/app.py\""))
        assertTrue(json, json.contains("\"startLine\":1"))
        assertTrue(json, json.contains("\"endLine\":2"))
        assertTrue(json, json.contains("\"text\":\"a\\nb\""))
        assertTrue(json, json.contains("\"openFiles\":[\"src/app.py\"]"))
    }

    @Test
    fun `json nulls out what is missing`() {
        val json = PiIdeContext("proj", null, null, null, emptyList()).toJson()
        assertEquals(
            "{\"project\":{\"name\":\"proj\",\"root\":null},\"activeFile\":null,\"selection\":null,\"openFiles\":[]}",
            json,
        )
    }

    @Test
    fun `strings escape quotes backslashes and control characters`() {
        assertEquals("\"a\\\"b\"", PiJson.str("a\"b"))
        assertEquals("\"a\\\\b\"", PiJson.str("a\\b"))
        assertEquals("\"\\u0000\"", PiJson.str("\u0000"))
        assertEquals("\"\\u2028\"", PiJson.str("\u2028"))
        assertEquals("\"tab\\there\"", PiJson.str("tab\there"))
    }

    private fun context(selection: PiSelection?) = PiIdeContext(
        projectName = "proj",
        projectRoot = "/home/dev/proj",
        activeFile = file,
        selection = selection,
        openFiles = listOf("src/app.py"),
    )
}
