package me.rerere.rikkahub.utils

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

internal object AppLanguage {
    val supportedTags = listOf("fr", "en-US", "ar", "de", "ja", "ko-KR", "ru", "th", "zh", "zh-TW")

    private fun preferences(context: Context) =
        context.getSharedPreferences("maroni_language", Context.MODE_PRIVATE)

    fun selectedTag(context: Context): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales[0]?.toLanguageTag().orEmpty()
        } else {
            preferences(context).getString("language_tag", "").orEmpty()
        }

    fun select(activity: Activity, tag: String) {
        if (tag == selectedTag(activity)) return
        val locales = LocaleList.forLanguageTags(tag)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales = locales
        } else {
            preferences(activity).edit().putString("language_tag", tag).apply()
            activity.recreate()
        }
    }

    fun localizedContext(context: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return context
        val tag = selectedTag(context)
        if (tag.isEmpty()) return context
        val locales = LocaleList(Locale.forLanguageTag(tag))
        return context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            setLocales(locales)
        })
    }

    fun displayName(tag: String): String = Locale.forLanguageTag(tag).let { locale ->
        locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }
    }
}
