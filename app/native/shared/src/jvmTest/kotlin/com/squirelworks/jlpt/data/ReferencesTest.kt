package com.squirelworks.jlpt.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReferencesTest {
    @Test
    fun parsesAReferenceFile() {
        val text = """
            {"note":"x","entries":[{"title":"T","publisher":"P","description":"D","url":"https://example.test","licence":"L"}]}
        """.trimIndent()
        val entries = References.parse(text)
        assertEquals("T", entries.single().title)
        assertEquals("https://example.test", entries.single().url)
    }

    @Test
    fun blankTextIsAnEmptyList() {
        assertTrue(References.parse(null).isEmpty())
        assertTrue(References.parse("  ").isEmpty())
    }

    @Test
    fun bundledFileListsTheDocumentedPages() {
        val text = javaClass.classLoader.getResourceAsStream("references.json")?.use { it.readBytes().decodeToString() }
        check(text != null) { "references.json was not copied onto the test classpath" }
        val entries = References.parse(text)
        assertTrue(entries.size >= 5)
        entries.forEach { entry ->
            assertTrue(entry.title.isNotBlank(), entry.url)
            assertTrue(entry.publisher.isNotBlank(), entry.title)
            assertTrue(entry.description.isNotBlank(), entry.title)
            assertTrue(entry.licence.isNotBlank(), entry.title)
            assertTrue(entry.url.startsWith("http://") || entry.url.startsWith("https://"), entry.url)
        }
        assertTrue(entries.any { it.url == "https://www.tanos.co.uk/jlpt/" })
        assertTrue(entries.any { it.url.contains("web.archive.org") })
    }
}
