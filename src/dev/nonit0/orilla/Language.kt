package dev.nonit0.orilla

import java.util.Locale

/** Texts follow the phone's language: Spanish, or English for anything else. No Android dependencies. */
object Language {
    /** Catalan, Galician, Basque and Asturian speakers are better served by Spanish than by English. */
    @JvmStatic fun isSpanish(): Boolean = "es ca gl eu ast".contains(Locale.getDefault().language)
    @JvmStatic fun code(): String = if (isSpanish()) "es" else "en"
    @JvmStatic fun t(es: String, en: String): String = if (isSpanish()) es else en
}
