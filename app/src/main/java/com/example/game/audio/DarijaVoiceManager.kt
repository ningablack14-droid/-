package com.example.game.audio

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import com.example.game.model.SubtitleLine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * Handles Algerian Darija voice playback + subtitles.
 * Checks for custom recorded Darija audio files in `filesDir/darija_voices/<id>.ogg|.wav|.mp3` first.
 * Falls back to device Arabic TTS if installed, while always driving subtitles accurately without
 * claiming pre-recorded human audio files exist when they are absent.
 */
class DarijaVoiceManager(private val context: Context) {
    private val _subtitle = MutableStateFlow<SubtitleLine?>(null)
    val subtitle: StateFlow<SubtitleLine?> = _subtitle.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null
    private var hideJob: Job? = null
    private val spokenRecently = mutableMapOf<String, Long>()

    val voicePackDir: File
        get() = File(context.filesDir, "darija_voices").apply { mkdirs() }

    fun init() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val resDz = tts?.setLanguage(Locale("ar", "DZ"))
                if (resDz == TextToSpeech.LANG_MISSING_DATA || resDz == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val resAr = tts?.setLanguage(Locale("ar"))
                    ttsReady = resAr != TextToSpeech.LANG_MISSING_DATA && resAr != TextToSpeech.LANG_NOT_SUPPORTED
                } else {
                    ttsReady = true
                }
                tts?.setPitch(0.88f)
                tts?.setSpeechRate(0.92f)
            }
        }
    }

    fun speak(line: SubtitleLine, scope: CoroutineScope, volume: Float, subtitlesEnabled: Boolean, cooldownMs: Long = 10_000L) {
        val now = System.currentTimeMillis()
        val last = spokenRecently[line.id] ?: 0L
        if (now - last < cooldownMs) return
        spokenRecently[line.id] = now

        _isSpeaking.value = true
        if (subtitlesEnabled) {
            _subtitle.value = line
        }
        hideJob?.cancel()
        hideJob = scope.launch {
            delay((line.durationSec * 1000L).toLong())
            if (_subtitle.value?.id == line.id) {
                _subtitle.value = null
            }
            _isSpeaking.value = false
        }

        // 1. Check for user-provided human Algerian Darija voice clip
        val customClip = listOf("ogg", "wav", "mp3")
            .map { File(voicePackDir, "${line.id}.$it") }
            .firstOrNull { it.exists() && it.length() > 0 }

        if (customClip != null) {
            try {
                mediaPlayer?.release()
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(customClip.absolutePath)
                    setVolume(volume, volume)
                    prepare()
                    start()
                }
                return
            } catch (_: Throwable) {
            }
        }

        // 2. Fallback to device Arabic TTS if available
        if (ttsReady && volume > 0.05f) {
            try {
                tts?.speak(line.textAr, TextToSpeech.QUEUE_FLUSH, null, line.id)
            } catch (_: Throwable) {
            }
        }
    }

    fun clearSubtitle() {
        hideJob?.cancel()
        _subtitle.value = null
    }

    fun release() {
        try {
            mediaPlayer?.release()
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
    }
}

object DarijaLines {
    val CAR_BREAKDOWN = SubtitleLine(
        "car_breakdown",
        "واش صرا؟ علاش حبست الطوموبيل درك؟ ماكانش ريزو خلاص!",
        "What happened? Why did the car stall right here? No signal at all!",
        durationSec = 4.2f
    )
    val SEE_HOUSE = SubtitleLine(
        "see_house",
        "يا لطيف، واش هذا الدار المهجورة؟ الشتا راهي تصب... نبات هنا غير الليلة ونخرج الصباح.",
        "Good grief, what is this abandoned house? It's pouring... I'll shelter here just tonight.",
        durationSec = 4.8f
    )
    val WAKE_UP = SubtitleLine(
        "wake_up",
        "واش صرا؟ وين راني؟ الباب تسكّر وحدو!",
        "What happened? Where am I? The door just creaked behind me!",
        durationSec = 3.8f
    )
    val HEAR_FOOTSTEPS = SubtitleLine(
        "hear_footsteps",
        "شكون كاين؟ كاين شي واحد الفوق؟ يا ربي استر...",
        "Who's there? Is someone upstairs? God protect me...",
        durationSec = 3.8f
    )
    val HEAR_WHISPER = SubtitleLine(
        "hear_whisper",
        "يا ربي استر... راهم يعيطولي باسمي! واش هذا الصوت؟",
        "Lord protect me... something is whispering my name! What is that sound?",
        durationSec = 4.0f
    )
    val FOUND_KEY = SubtitleLine(
        "found_key",
        "آه، لقيت المفتاح! نشوف واش يفتح.",
        "Ah, I found a key! Let's see what it unlocks.",
        durationSec = 3.2f
    )
    val SEE_JINN = SubtitleLine(
        "see_jinn",
        "يا لطيف! واش هذا؟! لازم نهرب ولا نتخبّا!",
        "Oh God! What is that?! I have to run or hide!",
        durationSec = 3.5f
    )
    val DISCOVER_SECRET = SubtitleLine(
        "discover_secret",
        "استنى... هذي الصورة والرسالة عندهم علاقة بالقبو المخفي!",
        "Wait... this photograph and letter connect to the hidden basement!",
        durationSec = 4.2f
    )
    val PUZZLE_SOLVED = SubtitleLine(
        "puzzle_solved",
        "الحمد لله، لقيت الحل الصحيح!",
        "Thank God, I found the right solution!",
        durationSec = 3.0f
    )
    val ENTER_CEMETERY = SubtitleLine(
        "enter_cemetery",
        "الهواء بارد بزاف هنا... المقبرة هذي مخبية سر كبير.",
        "It's freezing out here... this cemetery hides a dark secret.",
        durationSec = 3.8f
    )
    val HIDING_BREATH = SubtitleLine(
        "hiding_breath",
        "اسكت... طفي المصباح وما تتنفسش، راهو قريب...",
        "Quiet... cut the light and hold still, it's right outside...",
        durationSec = 3.6f
    )
    val GENERATOR_ON = SubtitleLine(
        "generator_on",
        "مليح! المولد شعل والضو رجع للدار والقبو.",
        "Good! The generator is running—lights are back on.",
        durationSec = 3.5f
    )
}
