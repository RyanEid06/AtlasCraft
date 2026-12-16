package com.ryaneid.atlascraft.nativev2.data

import android.util.Base64
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import org.json.JSONArray

internal fun encodeQuestionSnapshot(json: String): String {
    if (json.length < 96_000) return json
    val bytes = ByteArrayOutputStream()
    GZIPOutputStream(bytes).use { it.write(json.toByteArray(Charsets.UTF_8)) }
    return "gz:" + Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
}

internal fun questionSnapshot(encoded: String): JSONArray {
    if (!encoded.startsWith("gz:")) return JSONArray(encoded)
    val compressed = Base64.decode(encoded.substringAfter(':'), Base64.NO_WRAP)
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    GZIPInputStream(compressed.inputStream()).use { input ->
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (output.size() + count > 12 * 1024 * 1024) throw org.json.JSONException("Practice session exceeds the supported size")
            output.write(buffer, 0, count)
        }
    }
    return JSONArray(output.toString(Charsets.UTF_8.name()))
}

internal fun isFeaturedPuzzleSnapshot(encoded: String): Boolean = runCatching {
    val questions = questionSnapshot(encoded)
    val first = questions.optJSONObject(0)
    questions.length() == 1 && first != null && first.optString("mode") == PracticeMode.FIND_COUNTRY.name &&
        first.optInt("guessLimit") == 5
}.getOrDefault(false)
