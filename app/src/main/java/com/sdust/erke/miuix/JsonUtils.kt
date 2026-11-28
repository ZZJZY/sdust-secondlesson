package com.sdust.erke.miuix

import org.json.JSONArray
import org.json.JSONObject

internal fun JSONArray?.toJsonList(): List<JSONObject> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optJSONObject(it) }
}

internal fun List<JSONObject>.distinctOf(field: String): List<String> {
    val set = LinkedHashSet<String>()
    forEach { o ->
        val v = o.optString(field)
        if (v.isNotEmpty()) set.add(v)
    }
    return set.toList()
}
