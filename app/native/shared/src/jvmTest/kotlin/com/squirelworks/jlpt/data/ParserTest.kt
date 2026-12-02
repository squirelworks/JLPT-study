package com.squirelworks.jlpt.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CsvTest {
    @Test
    fun keepsDashesDotsAndSpaces() {
        val rows = Csv.parse(
            "no,kanji,on-yomi,kun-yomi,explainer\n" +
                "1,日,ニチ ジツ -,ひ -び,太陽\n" +
                "2,一,イチ イツ ヒト.,おお.きい,一つ\n",
        )
        assertEquals("ニチ ジツ -", rows[1][2])
        assertEquals("ひ -び", rows[1][3])
        assertEquals("イチ イツ ヒト.", rows[2][2])
        assertEquals("おお.きい", rows[2][3])
    }

    @Test
    fun quotedCommaAndDoubledQuote() {
        val rows = Csv.parse("no,vocab,reading,explainer\n1,会う,あう,\"to meet, to \"\"see\"\"\"\n")
        assertEquals(listOf("1", "会う", "あう", "to meet, to \"see\""), rows[1])
    }

    @Test
    fun crlfAndBom() {
        val rows = Csv.parse("\uFEFFno,vocab,reading,explainer\r\n1,足,あし,foot\r\n")
        assertEquals(2, rows.size)
        assertEquals("foot", rows[1][3])
    }

    @Test
    fun emptyFieldStaysEmpty() {
        val rows = Csv.parse("no,vocab,reading,explainer\n2,一つ,ひとつ,\n")
        assertEquals("", rows[1][3])
    }
}

class TableTest {
    @Test
    fun kanjiCellsAreNotCleaned() {
        val text = resource("fixtures/mini/N5/kanji/kanji.csv")
        val rows = Tables.kanji(text, "kanji.csv")
        assertEquals("ニチ ジツ -", rows[0].onYomi)
        assertEquals("ひ -び", rows[0].kunYomi)
        assertEquals("イチ イツ ヒト.", rows[1].onYomi)
        assertEquals("ひと-", rows[1].kunYomi)
        assertEquals(1, rows[0].no)
        assertEquals(2, rows[1].no)
    }

    @Test
    fun vocabularyQuotedExplainer() {
        val text = resource("fixtures/mini/N5/vocabulary/english/vocabulary.csv")
        val rows = Tables.vocabulary(text, "vocabulary.csv")
        assertEquals("to meet, to see", rows[0].explainer)
        assertEquals("one item", rows[1].explainer)
    }

    @Test
    fun badHeaderFails() {
        assertFailsWith<IllegalArgumentException> {
            Tables.vocabulary("number,word\n1,会う\n", "bad.csv")
        }
    }
}

class ManifestGrammarTest {
    @Test
    fun manifestReadsDirectionAndNullFolder() {
        val manifest = ManifestParser.parse(resource("fixtures/mini/manifest.json"))
        assertEquals(1, manifest.schemaVersion)
        assertEquals(listOf(Level.N5, Level.N4, Level.N3, Level.N2, Level.N1), manifest.levels)
        val arabic = manifest.language("ar")!!
        assertEquals(ScriptDirection.Rtl, arabic.direction)
        assertEquals("العربية", arabic.nativeName)
        assertEquals("arabic", arabic.folder)
        val japanese = manifest.language("ja")!!
        assertNull(japanese.folder)
        assertEquals(ScriptDirection.Ltr, japanese.direction)
        val names = manifest.languagesForPicker().map { it.name }
        assertEquals(listOf("Arabic", "Chinese", "English", "Japanese"), names)
        assertEquals(2, manifest.entries.getValue(Section.Vocabulary).getValue(Level.N5))
    }

    @Test
    fun grammarFallbackUsesJapaneseThenEnglish() {
        val japanese = GrammarParser.parse(resource("fixtures/mini/N5/grammar/grammar.json"))
        val english = GrammarParser.parse(resource("fixtures/mini/N5/grammar/english/grammar.json"))
        val arabic = GrammarParser.parse(resource("fixtures/mini/N5/grammar/arabic/grammar.json"))
        val byId = { list: List<GrammarEntry> -> list.associateBy { it.id } }
        val first = mergeGrammar(byId(arabic)["n5-001"], byId(japanese).getValue("n5-001"), byId(english)["n5-001"])
        assertEquals("رابطة مهذبة.", first.meaning)
        assertEquals("これは本です。", first.examples[0].ja)
        assertEquals("هذا كتاب.", first.examples[0].translation)
        assertEquals("これはほんです。", first.examples[0].reading)
        val second = mergeGrammar(byId(arabic)["n5-002"], byId(japanese).getValue("n5-002"), byId(english)["n5-002"])
        assertEquals("Also.", second.meaning)
        assertEquals("Noun + も", second.formation)
        assertEquals("I am a student too.", second.examples[0].translation)
        assertEquals("n5-002", second.id)
        assertEquals(Level.N5, second.level)
        assertEquals(2, second.no)
    }
}

class OrderingTest {
    @Test
    fun cumulativeOrderAndSingleLevel() {
        assertEquals(listOf(Level.N3, Level.N4, Level.N5), levelsFor(Level.N3, cumulative = true, easiestFirst = false))
        assertEquals(listOf(Level.N5, Level.N4, Level.N3), levelsFor(Level.N3, cumulative = true, easiestFirst = true))
        assertEquals(listOf(Level.N1, Level.N2, Level.N3, Level.N4, Level.N5), levelsFor(Level.N1, cumulative = true, easiestFirst = false))
        assertEquals(listOf(Level.N5), levelsFor(Level.N5, cumulative = true, easiestFirst = true))
        assertEquals(listOf(Level.N4), levelsFor(Level.N4, cumulative = false, easiestFirst = true))
    }

    @Test
    fun numbersAreNotRenumbered() {
        data class Row(val level: Level, val no: Int)
        val groups = mapOf(
            Level.N5 to listOf(Row(Level.N5, 1), Row(Level.N5, 2)),
            Level.N4 to listOf(Row(Level.N4, 1), Row(Level.N4, 2)),
            Level.N3 to listOf(Row(Level.N3, 7)),
        )
        val page = assembleByLevel(Level.N3, cumulative = true, easiestFirst = false, groups)
        assertEquals(listOf(7, 1, 2, 1, 2), page.map { it.no })
        assertEquals(
            listOf("N3 · 7", "N4 · 1", "N4 · 2", "N5 · 1", "N5 · 2"),
            page.map { displayNumber(it.level, it.no, cumulative = true) },
        )
        val only = assembleByLevel(Level.N4, cumulative = false, easiestFirst = false, groups)
        assertEquals(listOf("1", "2"), only.map { displayNumber(it.level, it.no, cumulative = false) })
        assertEquals(listOf(1, 2), only.map { it.no })
    }
}

class ErrataTest {
    @Test
    fun marksFollowThePdfRules() {
        val repo = fixtureRepository()
        val japanese = repo.page(Section.Vocabulary, Level.N5, "ja", cumulative = false, easiestFirst = false)
        assertEquals("*", japanese.entries[0].marks)
        assertEquals("", japanese.entries[1].marks)
        val arabic = repo.page(Section.Vocabulary, Level.N5, "ar", cumulative = false, easiestFirst = false)
        assertEquals("*\u2021", arabic.entries[0].marks)
        val kanjiJa = repo.page(Section.Kanji, Level.N5, "ja", cumulative = false, easiestFirst = false)
        assertEquals("*", kanjiJa.entries[0].marks)
        assertEquals("\u2020", kanjiJa.entries[1].marks)
        assertEquals("ニチ ジツ -", kanjiJa.entries[0].onYomi)
        assertEquals("ひと-", kanjiJa.entries[1].kunYomi)
        val kanjiAr = repo.page(Section.Kanji, Level.N5, "ar", cumulative = false, easiestFirst = false)
        assertEquals("\u2020\u2021", kanjiAr.entries[1].marks)
        assertEquals("واحد", kanjiAr.entries[1].body)
        val grammar = repo.page(Section.Grammar, Level.N5, "ar", cumulative = true, easiestFirst = false)
        assertTrue(grammar.entries.all { it.marks.isEmpty() })
    }
}

class RepositoryTest {
    @Test
    fun cumulativeVocabularyKeepsTanosNumbers() {
        val repo = fixtureRepository()
        val page = repo.page(Section.Vocabulary, Level.N3, "en", cumulative = true, easiestFirst = false)
        assertEquals(listOf("N3 · 1", "N4 · 1", "N4 · 2", "N5 · 1", "N5 · 2"), page.entries.map { it.numberLabel })
        assertEquals(listOf(1, 1, 2, 1, 2), page.entries.map { it.no })
        assertEquals(listOf(Level.N3, Level.N4, Level.N4, Level.N5, Level.N5), page.entries.map { it.level })
        assertEquals("to handle", page.entries[0].body)
        assertEquals("あつかう", page.entries[0].reading)
        val easiest = repo.page(Section.Vocabulary, Level.N3, "en", cumulative = true, easiestFirst = true)
        assertEquals(listOf(Level.N5, Level.N5, Level.N4, Level.N4, Level.N3), easiest.entries.map { it.level })
        val only = repo.page(Section.Vocabulary, Level.N4, "en", cumulative = false, easiestFirst = true)
        assertEquals(listOf("1", "2"), only.entries.map { it.numberLabel })
        assertEquals(listOf(2), only.matching("give").map { it.no })
        assertEquals(only.entries, only.matching("  "))
    }

    @Test
    fun blankExplainerFallsBackAndSearchKeepsReadings() {
        val repo = fixtureRepository()
        val arabic = repo.page(Section.Vocabulary, Level.N5, "ar", cumulative = false, easiestFirst = false)
        assertEquals("يقابل", arabic.entries[0].body)
        assertEquals("one item", arabic.entries[1].body)
        assertEquals("ひとつ", arabic.entries[1].reading)
        val japanese = repo.page(Section.Vocabulary, Level.N5, "ja", cumulative = false, easiestFirst = false)
        assertEquals("", japanese.entries[1].body)
        val grammar = repo.page(Section.Grammar, Level.N5, "ar", cumulative = false, easiestFirst = false)
        assertEquals("n5-001", grammar.entries[0].numberLabel)
        assertEquals("n5-002", grammar.entries[1].numberLabel)
        assertEquals("Also.", grammar.entries[1].body)
        assertEquals("です", grammar.entries[0].title)
    }
}

class SettingsTest {
    @Test
    fun jsonRoundTripSortsKnownKeys() {
        val settings = com.squirelworks.jlpt.settings.StudySettings(
            languageChosen = true,
            languageCode = "ar",
            savedCumulative = mapOf("kanji" to true, "grammar" to false),
            easiestFirst = true,
            showErrataMarks = false,
            knownKeys = setOf("vocabulary/N4/2", "grammar/n5-001"),
            darkTheme = true,
        )
        val decoded = com.squirelworks.jlpt.settings.SettingsJson.decode(
            com.squirelworks.jlpt.settings.SettingsJson.encode(settings),
        )
        assertEquals(settings, decoded)
        val store = com.squirelworks.jlpt.settings.MemorySettingsStore()
        store.save(decoded.withKnown("kanji/N5/1", true))
        assertTrue(store.load().knownKeys.contains("kanji/N5/1"))
        store.save(store.load().withKnown("kanji/N5/1", false))
        assertTrue("kanji/N5/1" !in store.load().knownKeys)
        assertNull(store.load().cumulative("vocabulary"))
        assertEquals(true, store.load().cumulative("kanji"))
    }
}

class BundledDataTest {
    @Test
    fun copiedRepositoryDataParses() {
        val manifest = ManifestParser.parse(resource("manifest.json"))
        assertEquals(1, manifest.schemaVersion)
        assertEquals(13, manifest.languages.size)
        assertTrue(manifest.languages.any { it.direction == ScriptDirection.Rtl })
        val kanji = Tables.kanji(resource("N5/kanji/kanji.csv"), "N5/kanji/kanji.csv")
        assertTrue(kanji.isNotEmpty())
        assertTrue(kanji.any { "." in it.onYomi || "." in it.kunYomi || "-" in it.onYomi || "-" in it.kunYomi })
        assertEquals(1, kanji.first().no)
    }
}

private fun fixtureRepository(): StudyRepository = StudyRepository(ResourceStudySource("fixtures/mini"))

private class ResourceStudySource(private val root: String) : StudySource {
    override fun read(path: String): ByteArray? =
        javaClass.classLoader.getResourceAsStream("$root/$path")?.use { it.readBytes() }
}

private fun resource(path: String): String =
    ResourceStudySource::class.java.classLoader.getResourceAsStream(path)?.use { it.readBytes() }?.decodeToString()
        ?: error("Missing test resource $path")
