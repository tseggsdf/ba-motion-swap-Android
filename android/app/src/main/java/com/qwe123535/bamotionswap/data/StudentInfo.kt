package com.qwe123535.bamotionswap.data

import android.content.Context
import com.qwe123535.bamotionswap.gltf.Json
import com.qwe123535.bamotionswap.gltf.arr
import com.qwe123535.bamotionswap.gltf.obj

/**
 * SchaleDB-style student metadata from `assets/student-info.json`: school, club, role, position,
 * attack/armor type, weapon and star rating for every student.
 *
 * The file is a compact table, not a per-student object:
 *
 * ```
 * { "categories": ["school", "club", ...],
 *   "values":     { "school": { "Gehenna": ["gehenna", "ゲヘナ", ..., "格黑娜"] }, ... },
 *   "students":   { "10000": ["Gehenna", "Kohshinjo68", ...] },      // codes, same order
 *   "npcs":       { "Ayame": "npc:Ayame" } }
 * ```
 *
 * A model is matched to a student by its SchaleDB icon id (`models.json` `icon`), which is the same
 * number the web viewer uses. NPC models have a string icon and no metadata.
 */
class StudentInfo(
    val categories: List<String>,
    private val values: Map<String, Map<String, List<String>>>,
    private val students: Map<String, List<String?>>,
    private val npcs: Map<String, String>,
) {
    private val codesCache = HashMap<String, Map<String, String>>()

    /** category -> code for one model; empty for models that have no metadata (NPCs, vehicles). */
    fun codesFor(entry: ModelEntry): Map<String, String> = synchronized(codesCache) {
        codesCache.getOrPut(entry.name) { lookupCodes(entry) }
    }

    private fun lookupCodes(entry: ModelEntry): Map<String, String> {
        val id = if (entry.iconName != null) npcs[entry.name] else entry.iconId.toString()
        val codes = id?.let { students[it] } ?: return emptyMap()
        val out = HashMap<String, String>()
        for ((i, c) in categories.withIndex()) {
            val code = codes.getOrNull(i) ?: continue
            out[c] = code
        }
        return out
    }

    fun code(entry: ModelEntry, category: String): String? = codesFor(entry)[category]

    /** Every name (any language) of the values this model belongs to, for the free-text search. */
    fun tagNames(entry: ModelEntry): List<String> {
        val codes = codesFor(entry)
        if (codes.isEmpty()) return emptyList()
        val out = ArrayList<String>(codes.size * 3)
        for ((category, code) in codes) {
            out.add(code)
            val names = values[category]?.get(code) ?: continue
            out.addAll(names)
        }
        return out
    }

    /** All codes of one category, in file order. */
    fun codes(category: String): List<String> = values[category]?.keys?.toList() ?: emptyList()

    /**
     * Human label for a category value. Prefers a Chinese name (the table carries English, Japanese,
     * Korean and two Chinese variants), falls back to the English one in title case.
     */
    /**
     * Human label for a category value. The table lists names as English, Japanese, Korean, then
     * Chinese (traditional before simplified); Japanese club names are often kanji-only and would
     * pass a naive "contains CJK" test, so only the block after the last Korean name is considered.
     * Among those, the shortest wins (ties go to the later, simplified one).
     */
    fun label(category: String, code: String): String {
        val names = values[category]?.get(code) ?: return code
        val afterKorean = names.drop(names.indexOfLast { n -> n.any { it.code in 0xAC00..0xD7AF } } + 1)
        val chinese = afterKorean.filter { n ->
            n.any { it.code in 0x4E00..0x9FFF } && n.none { it.code in 0x3040..0x30FF }
        }
        if (chinese.isNotEmpty()) {
            val shortest = chinese.minOf { it.length }
            return chinese.last { it.length == shortest }.replaceFirstChar { it.uppercaseChar() }
        }
        val first = names.firstOrNull { it.isNotEmpty() } ?: return code
        return first.split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
    }

    companion object {
        val EMPTY = StudentInfo(emptyList(), emptyMap(), emptyMap(), emptyMap())

        fun load(context: Context): StudentInfo = runCatching {
            val text = context.assets.open("student-info.json").bufferedReader().use { it.readText() }
            parse(text)
        }.getOrDefault(EMPTY)

        fun parse(text: String): StudentInfo {
            val root = Json.parse(text) as? Map<String, Any?> ?: error("student-info.json is not an object")
            val categories = root.arr("categories")?.mapNotNull { it as? String } ?: emptyList()

            val values = LinkedHashMap<String, Map<String, List<String>>>()
            root.obj("values")?.forEach { (category, raw) ->
                val perCode = raw as? Map<String, Any?> ?: return@forEach
                values[category] = perCode.mapValues { (_, names) ->
                    (names as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                }
            }

            val students = LinkedHashMap<String, List<String?>>()
            root.obj("students")?.forEach { (id, raw) ->
                students[id] = (raw as? List<*>)?.map { it as? String } ?: emptyList()
            }

            val npcs = LinkedHashMap<String, String>()
            root.obj("npcs")?.forEach { (name, raw) -> (raw as? String)?.let { npcs[name] = it } }

            return StudentInfo(categories, values, students, npcs)
        }
    }
}
