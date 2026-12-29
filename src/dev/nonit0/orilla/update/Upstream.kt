package dev.nonit0.orilla.update

import android.content.Context
import dev.nonit0.orilla.weather.Weather
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject

/** The original project, in Java. Its changes are ported to this one by hand: this tells how many are left to port. */
object Upstream {
    /** Last commit of its main branch that is already in this app. It has to be changed with every port. */
    private const val PORTED = "05fb7763055050fd06a19f04a07630dd3a5eb8ce"

    /** Web page with everything that is left to port. */
    const val CHANGES = "https://github.com/Nonit0/orilla/compare/$PORTED...main"

    /** One commit per page is enough, because the count comes in all of them; only the first page brings the changed files. */
    private const val COUNT = "https://api.github.com/repos/Nonit0/orilla/compare/$PORTED...main?per_page=1&page=2"

    fun isWatched(c: Context): Boolean = AppUpdater.prefs(c).getBoolean("upstream", true)
    fun setWatched(c: Context, on: Boolean) { AppUpdater.prefs(c).edit().putBoolean("upstream", on).commit() }

    /** What was saved is of no use after a port, which starts counting from another commit. */
    private fun isCounted(c: Context) = AppUpdater.prefs(c).getString("upstreamPorted", null) == PORTED

    /** How many commits are left to port, as far as is known; 0 if nobody wants to know. */
    fun pending(c: Context): Int = if (isWatched(c) && isCounted(c)) AppUpdater.prefs(c).getInt("upstreamPending", 0) else 0

    /** When the app opens, it checks at most once an hour. */
    fun shouldCheck(c: Context): Boolean {
        val age = System.currentTimeMillis() - AppUpdater.prefs(c).getLong("upstreamChecked", 0)
        return isWatched(c) && (!isCounted(c) || age < 0 || age > Weather.HOUR)
    }

    /** Asks GitHub. If it fails, what was known stays. */
    fun check(c: Context) {
        try {
            val pending = JSONObject(Weather.fetch(COUNT)).getInt("ahead_by")
            AppUpdater.prefs(c).edit().putInt("upstreamPending", pending).putString("upstreamPorted", PORTED)
                .putLong("upstreamChecked", System.currentTimeMillis()).commit()
        } catch (e: IOException) {
            // no connection, or too many questions from this network
        } catch (e: JSONException) {
            // not the usual answer
        }
    }
}
