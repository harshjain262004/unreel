package app.unreel.detect

import android.content.Context
import android.media.AudioManager

class MediaMute(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private var held = false

    fun hold() {
        if (held) return
        held = true
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
    }

    fun release() {
        if (!held) return
        held = false
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
    }
}
