package net.filltech.smsforwarder.data

import net.filltech.smsforwarder.core.Rule
import org.json.JSONArray
import org.json.JSONObject

object JsonCodec {
    fun rulesToJson(rules: List<Rule>): String = JSONArray(rules.map { rule ->
        JSONObject()
            .put("id", rule.id)
            .put("name", rule.name)
            .put("senderPattern", rule.senderPattern)
            .put("bodyKeyword", rule.bodyKeyword)
            .put("destinations", JSONArray(rule.destinations))
            .put("isActive", rule.isActive)
    }).toString()

    fun rulesFromJson(json: String): List<Rule> = objects(json).map { o ->
        Rule(
            id = o.getLong("id"),
            name = o.getString("name"),
            senderPattern = o.getString("senderPattern"),
            bodyKeyword = o.getString("bodyKeyword"),
            destinations = o.getJSONArray("destinations").let { a -> List(a.length()) { a.getString(it) } },
            isActive = o.getBoolean("isActive"),
        )
    }

    fun historyToJson(history: List<HistoryEntry>): String = JSONArray(history.map { entry ->
        JSONObject()
            .put("id", entry.id)
            .put("sender", entry.sender)
            .put("body", entry.body)
            .put("receivedAt", entry.receivedAt)
            .put("statuses", JSONObject().also { s -> entry.statuses.forEach { (phone, status) -> s.put(phone, status.name) } })
    }).toString()

    fun historyFromJson(json: String): List<HistoryEntry> = objects(json).map { o ->
        val s = o.getJSONObject("statuses")
        HistoryEntry(
            id = o.getLong("id"),
            sender = o.getString("sender"),
            body = o.getString("body"),
            receivedAt = o.getLong("receivedAt"),
            statuses = s.keys().asSequence().associateWith { DestinationStatus.valueOf(s.getString(it)) },
        )
    }

    private fun objects(json: String): List<JSONObject> = JSONArray(json).let { a -> List(a.length()) { a.getJSONObject(it) } }
}
