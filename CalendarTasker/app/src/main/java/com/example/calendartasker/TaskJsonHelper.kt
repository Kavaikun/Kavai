package com.example.calendartasker

import org.json.JSONArray
import org.json.JSONObject

object TaskJsonHelper {

    private const val MAX_REMIND_MINUTES = 60 * 24 * 30

    fun tasksToJson(tasks: List<Task>): String {
        val jsonArray = JSONArray()
        for (task in tasks) {
            val obj = JSONObject().apply {
                put("title", task.title)
                put("description", task.description)
                put("date", task.date)
                put("startTime", task.startTime)
                put("endTime", task.endTime)
                put("remindBefore", task.remindBefore)
                put("alarmStyle", task.alarmStyle)
                put("isDone", task.isDone)
                put("category", task.category)
                put("priority", task.priority)
            }
            jsonArray.put(obj)
        }
        return jsonArray.toString(2)
    }

    fun jsonToTasks(json: String): List<Task>? {
        return try {
            val jsonArray = JSONArray(json)
            val result = mutableListOf<Task>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val title = obj.optString("title", "").trim()
                val date = obj.optString("date", "").trim()
                if (title.isEmpty() || parseDateSafe(date) == null) continue

                val startTime = obj.optString("startTime", obj.optString("time", "09:00")).trim()
                    .ifBlank { "09:00" }
                val remindBefore = obj.optInt("remindBefore", -1).coerceIn(-1, MAX_REMIND_MINUTES)

                result.add(
                    Task(
                        id = 0,
                        title = title,
                        description = obj.optString("description", ""),
                        date = date,
                        startTime = startTime,
                        endTime = obj.optString("endTime", "").trim(),
                        remindBefore = remindBefore,
                        alarmStyle = obj.optBoolean("alarmStyle", false),
                        isDone = obj.optBoolean("isDone", false),
                        category = obj.optString("category", "Личное").ifBlank { "Личное" },
                        priority = obj.optInt("priority", 1).coerceIn(0, 2)
                    )
                )
            }
            result
        } catch (_: Exception) {
            null
        }
    }
}
