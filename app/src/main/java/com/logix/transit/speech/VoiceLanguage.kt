package com.logix.transit.speech

import android.content.Context
import com.logix.transit.domain.AppLanguage

/** Language the rider speaks, detected from speech. Separate from the screen language, which has no Hindi. */
enum class VoiceLanguage(val tag: String) {
    ENGLISH("en-IN"),
    HINDI("hi-IN"),
    MARATHI("mr-IN");

    companion object {
        fun fromCode(code: String?) = entries.firstOrNull { it.tag.substringBefore('-') == code?.lowercase()?.take(2) }
        fun matching(language: AppLanguage) = if (language == AppLanguage.MR) MARATHI else ENGLISH
    }
}

class VoiceLanguageStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("logix_voice", Context.MODE_PRIVATE)

    fun load(): VoiceLanguage? =
        prefs.getString(KEY, null)?.let { tag -> VoiceLanguage.entries.firstOrNull { it.tag == tag } }

    fun save(language: VoiceLanguage) = prefs.edit().putString(KEY, language.tag).apply()

    private companion object {
        const val KEY = "language_tag"
    }
}
