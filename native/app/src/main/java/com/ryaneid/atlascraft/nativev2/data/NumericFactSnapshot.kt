package com.ryaneid.atlascraft.nativev2.data

import com.ryaneid.atlascraft.nativev2.domain.NumericFactOperand
import com.ryaneid.atlascraft.nativev2.domain.NumericFactSource
import org.json.JSONArray
import org.json.JSONObject

private const val NUMERIC_FACTS = "numericFacts"

internal fun JSONObject.putNumericFacts(operands: List<NumericFactOperand>) {
    val rows = operands.take(3).filter { it.referenceValue.isFinite() }
    if (rows.isEmpty()) return
    put(NUMERIC_FACTS, JSONArray().apply {
        rows.forEach { operand ->
            val source = operand.source
            put(JSONObject().apply {
                put("subjectId", operand.subjectId)
                put("subjectName", operand.subjectName)
                put("referenceValue", operand.referenceValue)
                put("displayedValue", operand.displayedValue)
                put("sourceId", source.id)
                put("sourceName", source.name)
                put("edition", source.edition)
                put("unit", source.unit)
                put("definition", source.definition)
                put("limitation", source.limitation)
                put("url", source.url)
            })
        }
    })
}

internal fun JSONObject.readNumericFacts(): List<NumericFactOperand> {
    val rows = optJSONArray(NUMERIC_FACTS) ?: return emptyList()
    return (0 until rows.length().coerceAtMost(3)).mapNotNull { index ->
        val row = rows.optJSONObject(index) ?: return@mapNotNull null
        val value = (row.opt("referenceValue") as? Number)?.toDouble()?.takeIf(Double::isFinite)
            ?: return@mapNotNull null
        NumericFactOperand(
            subjectId = row.bounded("subjectId", 96) ?: return@mapNotNull null,
            subjectName = row.bounded("subjectName", 256) ?: return@mapNotNull null,
            referenceValue = value,
            displayedValue = row.bounded("displayedValue", 64) ?: return@mapNotNull null,
            source = NumericFactSource(
                id = row.bounded("sourceId", 96) ?: return@mapNotNull null,
                name = row.bounded("sourceName", 192) ?: return@mapNotNull null,
                edition = row.bounded("edition", 96),
                unit = row.bounded("unit", 32) ?: return@mapNotNull null,
                definition = row.bounded("definition", 512) ?: return@mapNotNull null,
                limitation = row.bounded("limitation", 512) ?: return@mapNotNull null,
                url = row.bounded("url", 512)?.takeIf { it.startsWith("https://") },
            ),
        )
    }.distinctBy { it.subjectId }
}

private fun JSONObject.bounded(key: String, max: Int): String? =
    (opt(key) as? String)?.takeIf { it.isNotBlank() && it.length <= max }
