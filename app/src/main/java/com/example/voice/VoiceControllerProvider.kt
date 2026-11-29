package com.example.voice

import android.content.Context

object VoiceControllerProvider {
    @Volatile
    private var instance: VoiceController? = null

    fun get(context: Context): VoiceController = instance ?: synchronized(this) {
        instance ?: VoiceController(context.applicationContext).also { instance = it }
    }
}
