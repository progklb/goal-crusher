package app.myjournal2.data

import androidx.room.TypeConverter
import org.json.JSONArray

class Converters {
    @TypeConverter
    fun checksToJson(list: List<Check>): String = JSONArray().apply {
        list.forEach { put(JSONArray().put(it.text).put(it.done)) }
    }.toString()

    @TypeConverter
    fun jsonToChecks(s: String): List<Check> {
        val a = JSONArray(s)
        return List(a.length()) { i -> a.getJSONArray(i).let { Check(it.getString(0), it.getBoolean(1)) } }
    }

    @TypeConverter
    fun stringsToJson(set: Set<String>): String = JSONArray(set.sorted()).toString()

    @TypeConverter
    fun jsonToStrings(s: String): Set<String> {
        val a = JSONArray(s)
        return (0 until a.length()).mapTo(mutableSetOf()) { a.getString(it) }
    }

    @TypeConverter
    fun intsToJson(set: Set<Int>): String = JSONArray(set.sorted()).toString()

    @TypeConverter
    fun jsonToInts(s: String): Set<Int> {
        val a = JSONArray(s)
        return (0 until a.length()).mapTo(mutableSetOf()) { a.getInt(it) }
    }
}
