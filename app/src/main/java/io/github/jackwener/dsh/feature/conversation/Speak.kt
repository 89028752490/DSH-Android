package io.github.jackwener.dsh.feature.conversation

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Озвучка ответов системным TTS (русский).
 * Повторное нажатие останавливает речь. Если движок ещё инициализируется — текст запомнится и озвучится сразу после готовности.
 */
class Speaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching { tts?.language = Locale("ru", "RU") }
                ready = true
                pending?.let { text -> pending = null; speakNow(text) }
            }
        }
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (!ready) { pending = clean; return }
        val t = tts ?: return
        if (t.isSpeaking) { runCatching { t.stop() }; return }
        speakNow(clean)
    }

    private fun speakNow(text: String) {
        val t = tts ?: return
        runCatching { t.speak(text.take(4000), TextToSpeech.QUEUE_FLUSH, null, "dsh-reply") }
    }

    fun shutdown() {
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null; ready = false; pending = null
    }
}

/** Помнит Speaker и освобождает его вместе с экраном. */
@Composable
fun rememberSpeaker(): Speaker {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(speaker) { onDispose { speaker.shutdown() } }
    return speaker
}
