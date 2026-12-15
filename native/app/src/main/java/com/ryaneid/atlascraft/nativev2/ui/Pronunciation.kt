package com.ryaneid.atlascraft.nativev2.ui

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.domain.Country
import java.util.Locale
import java.util.UUID

internal data class VoiceCapability(val language: String, val networkRequired: Boolean, val installed: Boolean)
internal fun canUseOfflineEnglish(voice: VoiceCapability) =
    voice.language == "en" && !voice.networkRequired && voice.installed

// User-initiated only; never invoke setLanguage, install voices, or fall back to a network voice.
@Suppress("DEPRECATION")
private class LocalSpeaker(context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private val manager = context.getSystemService(AudioManager::class.java)
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change < 0) stop()
    }
    private var active: String? = null
    private var disposed = false
    var ready by mutableStateOf(false)
        private set
    private var voice: Voice? = null
    var status by mutableStateOf("Checking for an offline English voice…")
        private set
    private val tts = TextToSpeech(context.applicationContext) { result ->
        handler.post { if (!disposed) setup(result) }
    }

    private fun setup(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            voice = runCatching { tts.voices.orEmpty()
                .filter { canUseOfflineEnglish(VoiceCapability(it.locale.language, it.isNetworkConnectionRequired,
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features)) }
                .sortedWith(compareByDescending<Voice> { it.locale.country == Locale.getDefault().country }
                    .thenByDescending { it.quality }.thenBy { it.name }).firstOrNull() }.getOrNull()
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = finish(utteranceId, false)
            @Deprecated("Legacy engine callback") override fun onError(utteranceId: String?) = finish(utteranceId, true)
            override fun onError(utteranceId: String?, errorCode: Int) = finish(utteranceId, true)
        })
        ready = voice != null
        status = if (ready) "Ready • offline English approximation"
            else "No offline English voice. You can enable one in Android text-to-speech settings."
    }

    private fun finish(id: String?, failed: Boolean) {
        handler.post {
            if (!disposed && id == active) {
                active = null
                manager?.abandonAudioFocus(focusListener)
                status = if (failed) "The offline voice could not play this name." else "Ready • offline English approximation"
            }
        }
    }

    fun speak(text: String) {
        val local = voice ?: return
        if (tts.setVoice(local) != TextToSpeech.SUCCESS || tts.voice?.name != local.name ||
            tts.voice?.isNetworkConnectionRequired != false) {
            status = "Offline voice unavailable. Nothing was sent to a network voice."
            return
        }
        val access = manager?.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        if (access != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            status = "Audio is unavailable right now."
            return
        }
        val id = UUID.randomUUID().toString()
        active = id
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.ERROR) finish(id, true)
        else status = "Playing • offline English approximation"
    }

    fun stop() {
        if (active == null) return
        active = null
        tts.stop()
        manager?.abandonAudioFocus(focusListener)
        status = "Ready • offline English approximation"
    }

    fun close() {
        disposed = true
        stop()
        tts.shutdown()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PronunciationActions(country: Country, enabled: Boolean) {
    if (!enabled) return
    val context = LocalContext.current.applicationContext
    var speaker by remember { mutableStateOf<LocalSpeaker?>(null) }
    DisposableEffect(Unit) { onDispose { speaker?.close() } }
    val current = speaker
    if (current == null) {
        TextButton(onClick = { speaker = LocalSpeaker(context) }) { Text("Enable offline pronunciation") }
    } else {
        Text(current.status)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(enabled = current.ready, onClick = { current.speak(country.name) }) { Text("Hear country name") }
            TextButton(enabled = current.ready, onClick = { current.speak(country.capital) }) { Text("Hear capital name") }
            TextButton(onClick = current::stop) { Text("Stop audio") }
        }
    }
}
