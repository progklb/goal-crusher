package app.myjournal2.data

import androidx.room.TypeConverter
import org.json.JSONArray
import org.json.JSONObject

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

    @TypeConverter
    fun scoresToJson(m: Map<String, Int>): String = JSONObject(m as Map<*, *>).toString()

    @TypeConverter
    fun jsonToScores(s: String): Map<String, Int> = JSONObject(s).let { o -> o.keys().asSequence().associateWith { o.getInt(it) } }

    @TypeConverter
    fun textListToJson(l: List<String>): String = JSONArray(l).toString()

    @TypeConverter
    fun jsonToTextList(s: String): List<String> = JSONArray(s).let { a -> List(a.length()) { a.getString(it) } }

    @TypeConverter
    fun checkMapToJson(m: Map<String, List<Check>>): String = JSONObject().apply {
        m.forEach { (k, v) -> put(k, JSONArray(checksToJson(v))) }
    }.toString()

    @TypeConverter
    fun jsonToCheckMap(s: String): Map<String, List<Check>> =
        JSONObject(s).let { o -> o.keys().asSequence().associateWith { jsonToChecks(o.getJSONArray(it).toString()) } }

    @TypeConverter
    fun thenRowsToJson(l: List<ThenRow>): String = JSONArray().apply {
        l.forEach { put(JSONObject().put("p", it.prompt).put("t", it.then).put("a", it.again)) }
    }.toString()

    @TypeConverter
    fun jsonToThenRows(s: String): List<ThenRow> = JSONArray(s).let { a ->
        List(a.length()) { i -> a.getJSONObject(i).let { ThenRow(it.optString("p"), it.optString("t"), it.optString("a")) } }
    }
}
