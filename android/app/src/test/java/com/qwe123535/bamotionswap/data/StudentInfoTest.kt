package com.qwe123535.bamotionswap.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parsing and lookup tests for the SchaleDB category table used by the school/club filters. */
class StudentInfoTest {

    private val sample = """
        {
          "categories": ["school", "club", "role"],
          "values": {
            "school": { "Gehenna": ["gehenna", "ゲヘナ", "格黑娜"] },
            "club": { "Kohshinjo68": ["kohshinjo68", "kohshinjo 68", "便利屋68"] },
            "role": { "Healer": ["healer", "治疗"] }
          },
          "students": { "10000": ["Gehenna", "Kohshinjo68", "Healer"] },
          "npcs": { "Ayame": "npc:Ayame" }
        }
    """.trimIndent()

    private fun entry(name: String, iconId: Int, iconName: String? = null) =
        ModelEntry(name, name, "", "$name.glb", 0L, "", iconId, iconName)

    @Test
    fun parsesCategoriesAndValues() {
        val info = StudentInfo.parse(sample)
        assertEquals(3L, info.categories.size.toLong())
        assertEquals(listOf("Gehenna"), info.codes("school"))
        assertEquals(listOf("Kohshinjo68"), info.codes("club"))
    }

    @Test
    fun mapsModelToCategoryCodesByIconId() {
        val info = StudentInfo.parse(sample)
        val aru = entry("Aru", 10000)
        assertEquals("Gehenna", info.code(aru, "school"))
        assertEquals("Kohshinjo68", info.code(aru, "club"))
        assertEquals("Healer", info.code(aru, "role"))
    }

    @Test
    fun npcModelsHaveNoCategoryCodes() {
        val info = StudentInfo.parse(sample)
        val npc = entry("Ayame", 0, "npc_ayame")
        assertTrue(info.codesFor(npc).isEmpty())
        assertTrue(info.tagNames(npc).isEmpty())
    }

    @Test
    fun unknownIdHasNoCategoryCodes() {
        val info = StudentInfo.parse(sample)
        assertTrue(info.codesFor(entry("Mystery", 424242)).isEmpty())
    }

    @Test
    fun tagNamesIncludeEveryLanguage() {
        val info = StudentInfo.parse(sample)
        val tags = info.tagNames(entry("Aru", 10000))
        assertTrue(tags.contains("gehenna"))
        assertTrue(tags.contains("格黑娜"))
        assertTrue(tags.contains("便利屋68"))
    }

    @Test
    fun labelPrefersTheChineseName() {
        val info = StudentInfo.parse(sample)
        assertEquals("格黑娜", info.label("school", "Gehenna"))
        assertEquals("便利屋68", info.label("club", "Kohshinjo68"))
    }

    @Test
    fun labelFallsBackToTitleCaseEnglish() {
        val info = StudentInfo.parse(
            """{"categories":["school"],"values":{"school":{"Abydos":["abydos high school"]}},"students":{},"npcs":{}}"""
        )
        assertEquals("Abydos High School", info.label("school", "Abydos"))
    }

    /** Japanese club names are kanji-only, so they sit in the same block as the Chinese ones. */
    @Test
    fun labelSkipsJapaneseKanjiOnlyNames() {
        val info = StudentInfo.parse(
            """{"categories":["club"],"values":{"club":{"BookClub":["bookclub","図書委員会","도서부","圖書委員會","图书委员会"]}},"students":{},"npcs":{}}"""
        )
        assertEquals("图书委员会", info.label("club", "BookClub"))
    }

    @Test
    fun emptyTableIsHarmless() {
        val info = StudentInfo.EMPTY
        assertTrue(info.codes("school").isEmpty())
        assertTrue(info.codesFor(entry("Aru", 10000)).isEmpty())
        assertEquals("Gehenna", info.label("school", "Gehenna"))
    }
}
