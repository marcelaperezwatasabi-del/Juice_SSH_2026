package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONObject

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val colorHex: String = "#10B981",
    val sortOrder: Int = 0
) {
    fun toJson(): JSONObject {
        val json = JSONObject()
        json.put("id", id)
        json.put("name", name)
        json.put("colorHex", colorHex)
        json.put("sortOrder", sortOrder)
        return json
    }

    companion object {
        const val ALL_CATEGORY_ID = -1L

        fun fromJson(json: JSONObject): Category {
            return Category(
                id = json.optLong("id", 0L),
                name = json.optString("name", "General"),
                colorHex = json.optString("colorHex", "#10B981"),
                sortOrder = json.optInt("sortOrder", 0)
            )
        }
    }
}
