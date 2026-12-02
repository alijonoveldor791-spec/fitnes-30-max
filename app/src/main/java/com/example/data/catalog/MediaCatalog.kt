package com.example.data.catalog

import android.content.Context
import com.example.domain.model.MuscleGroup

data class ExerciseMediaEntry(
    val numericId: Int,
    val id: String,
    val slug: String,
    val nameUz: String,
    val nameEn: String,
    val animationAsset: String?,
    val startImageAsset: String?,
    val finishImageAsset: String?,
    val musclesFrontBase: String,
    val musclesBackBase: String,
    val primaryMuscleIds: List<Int>,
    val secondaryMuscleIds: List<Int>,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val sources: List<String>,
    val licenses: List<String>,
    val attributions: List<String>,
    val verified: Boolean
) {
    val hasVideoAnimation: Boolean
        get() = !animationAsset.isNullOrBlank()

    val hasStartPhoto: Boolean
        get() = !startImageAsset.isNullOrBlank()

    val hasFinishPhoto: Boolean
        get() = !finishImageAsset.isNullOrBlank()
}

object MediaCatalog {

    @Volatile
    private var cachedMap: Map<String, ExerciseMediaEntry>? = null

    fun getForExercise(context: Context, exerciseId: String): ExerciseMediaEntry? {
        return getAll(context)[exerciseId]
    }

    fun getAll(context: Context): Map<String, ExerciseMediaEntry> {
        cachedMap?.let { return it }
        synchronized(this) {
            cachedMap?.let { return it }
            val loaded = runCatching {
                context.assets.open("exercises/media_catalog.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { parseCatalogMap(it.readText()) }
            }.getOrDefault(emptyMap())
            cachedMap = loaded
            return loaded
        }
    }

    fun parseCatalogMap(jsonText: String): Map<String, ExerciseMediaEntry> {
        val root = PureJsonParser(jsonText).parseValue() as? List<*> ?: return emptyMap()
        val result = LinkedHashMap<String, ExerciseMediaEntry>(root.size)
        for (item in root) {
            val obj = item as? Map<*, *> ?: continue
            val entry = parseEntry(obj)
            if (entry.id.isNotBlank()) {
                result[entry.id] = entry
            }
        }
        return result
    }

    private fun parseEntry(obj: Map<*, *>): ExerciseMediaEntry {
        fun optNullableString(key: String): String? {
            val v = obj[key] as? String ?: return null
            return v.takeIf { it.isNotBlank() && it != "null" }
        }

        fun intList(key: String): List<Int> {
            val list = obj[key] as? List<*> ?: return emptyList()
            return list.mapNotNull { (it as? Number)?.toInt() }
        }

        fun strList(key: String): List<String> {
            val list = obj[key] as? List<*> ?: return emptyList()
            return list.mapNotNull { it as? String }
        }

        return ExerciseMediaEntry(
            numericId = (obj["numericId"] as? Number)?.toInt() ?: 0,
            id = (obj["id"] as? String).orEmpty(),
            slug = (obj["slug"] as? String).orEmpty(),
            nameUz = (obj["nameUz"] as? String).orEmpty(),
            nameEn = (obj["nameEn"] as? String).orEmpty(),
            animationAsset = optNullableString("animationAsset"),
            startImageAsset = optNullableString("startImageAsset"),
            finishImageAsset = optNullableString("finishImageAsset"),
            musclesFrontBase = (obj["musclesFrontBase"] as? String) ?: "muscles/muscular_system_front.svg",
            musclesBackBase = (obj["musclesBackBase"] as? String) ?: "muscles/muscular_system_back.svg",
            primaryMuscleIds = intList("primaryMuscleIds"),
            secondaryMuscleIds = intList("secondaryMuscleIds"),
            primaryMuscles = strList("primaryMuscles"),
            secondaryMuscles = strList("secondaryMuscles"),
            sources = strList("sources"),
            licenses = strList("licenses"),
            attributions = strList("attributions"),
            verified = (obj["verified"] as? Boolean) ?: false
        )
    }

    val frontMuscleIds: Set<Int> = setOf(1, 2, 3, 4, 6, 10, 13, 14)
    val backMuscleIds: Set<Int> = setOf(5, 7, 8, 9, 11, 12, 15)

    fun wgerIdsForMuscleGroup(group: MuscleGroup): List<Int> = when (group) {
        MuscleGroup.CHEST -> listOf(4)
        MuscleGroup.SHOULDERS -> listOf(2, 9)
        MuscleGroup.BICEPS -> listOf(1, 13)
        MuscleGroup.TRICEPS -> listOf(5)
        MuscleGroup.FOREARMS -> listOf(13)
        MuscleGroup.BACK -> listOf(12, 9)
        MuscleGroup.LOWER_BACK -> listOf(12, 8)
        MuscleGroup.ABS -> listOf(6, 14, 3)
        MuscleGroup.QUADS -> listOf(10)
        MuscleGroup.HAMSTRINGS -> listOf(11)
        MuscleGroup.GLUTES -> listOf(8)
        MuscleGroup.CALVES -> listOf(7, 15)
        MuscleGroup.FULL_BODY -> listOf(4, 10, 6, 12, 8)
        MuscleGroup.WARMUP_STRETCH -> emptyList()
    }
}

private class PureJsonParser(private val src: String) {
    private var pos = 0

    fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= src.length) return null
        return when (src[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            else -> parseNumber()
        }
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // '{'
        val map = LinkedHashMap<String, Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return map
        }
        while (pos < src.length) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            if (pos < src.length && src[pos] == ':') pos++
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (pos < src.length && src[pos] == ',') {
                pos++
            } else {
                if (pos < src.length && src[pos] == '}') pos++
                break
            }
        }
        return map
    }

    private fun parseArray(): List<Any?> {
        pos++ // '['
        val list = ArrayList<Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return list
        }
        while (pos < src.length) {
            list.add(parseValue())
            skipWhitespace()
            if (pos < src.length && src[pos] == ',') {
                pos++
            } else {
                if (pos < src.length && src[pos] == ']') pos++
                break
            }
        }
        return list
    }

    private fun parseString(): String {
        if (pos >= src.length || src[pos] != '"') return ""
        pos++ // '"'
        val sb = StringBuilder()
        while (pos < src.length) {
            val c = src[pos++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= src.length) break
                    val esc = src[pos++]
                    when (esc) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= src.length) {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun parseBoolean(): Boolean {
        return if (src.startsWith("true", pos)) {
            pos += 4
            true
        } else {
            pos += 5
            false
        }
    }

    private fun parseNull(): Any? {
        pos += 4
        return null
    }

    private fun parseNumber(): Number {
        val start = pos
        while (pos < src.length) {
            val c = src[pos]
            if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                pos++
            } else {
                break
            }
        }
        val raw = src.substring(start, pos)
        return raw.toLongOrNull() ?: raw.toDoubleOrNull() ?: 0
    }

    private fun skipWhitespace() {
        while (pos < src.length && src[pos].isWhitespace()) {
            pos++
        }
    }
}
