package com.example.domain

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure Kotlin single-replay JSON exporter and importer.
 */
object ReplayCodec {

    fun exportReplay(replay: BattleReplayModel): String {
        val obj = JSONObject()
        obj.put("schema", "dextactics-replay-v1")
        obj.put("title", replay.title)
        obj.put("format", replay.format)
        obj.put("sideALabel", replay.sideALabel)
        obj.put("sideBLabel", replay.sideBLabel)
        obj.put("winnerLabel", replay.winnerLabel)
        obj.put("turnCount", replay.turnCount)
        obj.put("createdAt", replay.createdAt)
        val arr = JSONArray()
        replay.events.forEach { ev ->
            arr.put(
                JSONObject()
                    .put("id", ev.id)
                    .put("turn", ev.turn)
                    .put("text", ev.text)
                    .put("tone", ev.tone.name)
            )
        }
        obj.put("events", arr)
        return obj.toString(2)
    }

    fun importReplay(json: String): Result<BattleReplayModel> = runCatching {
        val obj = JSONObject(json)
        val schema = obj.optString("schema", "")
        if (schema.isNotEmpty() && schema != "dextactics-replay-v1") {
            throw IllegalArgumentException("Unsupported replay schema: $schema")
        }
        val arr = obj.getJSONArray("events")
        val events = buildList {
            for (i in 0 until arr.length()) {
                val e = arr.getJSONObject(i)
                val toneName = e.optString("tone", BattleEventTone.NEUTRAL.name)
                val tone = BattleEventTone.entries.firstOrNull { it.name == toneName } ?: BattleEventTone.NEUTRAL
                add(
                    BattleNarrativeEvent(
                        id = e.optLong("id", (i + 1).toLong()),
                        turn = e.optInt("turn", 1),
                        text = e.optString("text", ""),
                        tone = tone
                    )
                )
            }
        }
        BattleReplayModel(
            id = 0L,
            title = obj.optString("title", "Imported Replay").ifBlank { "Imported Replay" },
            format = obj.optString("format", BattleFormat.SINGLES.name),
            sideALabel = obj.optString("sideALabel", "Blue"),
            sideBLabel = obj.optString("sideBLabel", "Red"),
            winnerLabel = obj.optString("winnerLabel", "—"),
            turnCount = obj.optInt("turnCount", events.maxOfOrNull { it.turn } ?: 1),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            events = events
        )
    }
}
