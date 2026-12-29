package dev.nonit0.orilla.update

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import dev.nonit0.orilla.R
import dev.nonit0.orilla.weather.Weather
import dev.nonit0.orilla.widget.Widget
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * New versions: looks up the latest one published on GitHub and installs it. From Android 12 on, with the
 * "Install unknown apps" permission, no confirmation is needed. Android only accepts an APK signed with the same key.
 */
class AppUpdater : BroadcastReceiver() {
    /** Result of the installation, or notice that this already is the new version. */
    override fun onReceive(c: Context, i: Intent) {
        // When the phone's language, its time or its 12 or 24 hour format changes, the widgets are repainted with the new one
        if (i.action == Intent.ACTION_LOCALE_CHANGED || i.action == Intent.ACTION_TIME_CHANGED) { Widget.runAsync(this, c, false); return }
        if (i.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            UpdateJob.scheduleVersionCheck(c)
            Widget.runAsync(this, c, true)
            return
        }
        if (!i.hasExtra(PackageInstaller.EXTRA_STATUS)) return
        val status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val manual = i.getBooleanExtra("manual", false)
        installing = false
        error = ""
        // If it could not install itself (or was rejected), that version is not tried again: the button remains
        if (status != PackageInstaller.STATUS_SUCCESS && !manual) prefs(c).edit().putString("fallida", i.getStringExtra("version")).commit()
        when (status) {
            PackageInstaller.STATUS_SUCCESS -> {}
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (manual && foreground > 0 && confirm != null) {
                    try { c.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (e: RuntimeException) { error = c.getString(R.string.install_no_installer) }
                } else {
                    // Nobody there to confirm: it is left for the button in the app
                    try {
                        c.packageManager.packageInstaller.abandonSession(i.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1))
                    } catch (e: SecurityException) {
                        // it was already closed
                    }
                }
            }
            PackageInstaller.STATUS_FAILURE_STORAGE -> error = c.getString(R.string.install_no_space)
            PackageInstaller.STATUS_FAILURE_ABORTED -> error = c.getString(R.string.install_cancelled)
            else -> error = c.getString(R.string.install_refused)
        }
        listener?.run()
    }

    /** What was downloaded is signed with another key. */
    private class OtherSignature : IOException("different signature")

    companion object {
        private const val REPO = "https://github.com/SchmidtiTv/orilla/releases"
        private val TAG = Regex(Regex.escape(REPO) + "/tag/v(\\d{1,6}(?:\\.\\d{1,6}){0,4})")
        private const val MAX_BYTES = 30 shl 20
        private const val MAX_REDIRECTS = 5

        /** App screens in view: with any of them open nothing is installed by surprise. */
        @Volatile var foreground = 0
        /** Set by whichever screen is in view; called on the main thread. */
        @Volatile var listener: Runnable? = null
        @Volatile var error = ""
        @Volatile private var installing = false

        /** Version that has already been answered "Not now" since the app was opened. */
        var postponed: String? = null

        fun prefs(c: Context): SharedPreferences = c.getSharedPreferences("version", Context.MODE_PRIVATE)

        fun installed(c: Context): String = checkNotNull(c.packageManager.getPackageInfo(c.packageName, 0).versionName)

        /** Number of the published version if it is newer than this one, or null. */
        fun available(c: Context): String? = prefs(c).getString("ultima", null)?.takeIf { compare(it, installed(c)) > 0 }

        fun compare(a: String, b: String): Int {
            val x = a.split(".")
            val y = b.split(".")
            for (i in 0 until maxOf(x.size, y.size)) {
                val d = (x.getOrNull(i)?.toInt() ?: 0).compareTo(y.getOrNull(i)?.toInt() ?: 0)
                if (d != 0) return d
            }
            return 0
        }

        fun canAutoInstall(): Boolean = Build.VERSION.SDK_INT >= 31
        fun hasPermission(c: Context): Boolean = c.packageManager.canRequestPackageInstalls()
        fun wantsAuto(c: Context): Boolean = canAutoInstall() && checksOnOpen(c) && prefs(c).getBoolean("sola", false)
        fun isAuto(c: Context): Boolean = wantsAuto(c) && hasPermission(c)

        /** Whether to show the dialog when the app opens. If it is going to install itself there is no need to bother anyone. */
        fun shouldPrompt(c: Context): Boolean {
            val v = available(c)
            if (v == null || v == postponed || v == prefs(c).getString("callada", "")) return false
            return !isAuto(c) || v == prefs(c).getString("fallida", "")
        }

        fun mute(c: Context) { prefs(c).edit().putString("callada", available(c)).commit() }

        /** Whether the app may look for new versions without being asked. */
        fun checksOnOpen(c: Context): Boolean = prefs(c).getBoolean("auto", true)
        fun setChecksOnOpen(c: Context, on: Boolean) { prefs(c).edit().putBoolean("auto", on).commit() }

        /** When the app opens, it checks at most once an hour. */
        fun shouldCheck(c: Context): Boolean {
            if (!checksOnOpen(c)) return false
            val age = System.currentTimeMillis() - prefs(c).getLong("mirado", 0)
            return age < 0 || age > Weather.HOUR
        }

        /** Asks GitHub which version is the latest. Uses the website's redirect, which does not have the API's limit per IP. */
        fun check(c: Context): Boolean {
            try {
                val h = URL("$REPO/latest").openConnection() as HttpURLConnection
                h.instanceFollowRedirects = false
                h.requestMethod = "HEAD"
                h.connectTimeout = 6000
                h.readTimeout = 6000
                try {
                    val to = h.getHeaderField("Location") ?: return false
                    // While nothing has been published, it leads to the empty list
                    val latest = if (to == REPO) null else (TAG.matchEntire(to) ?: return false).groupValues[1]
                    prefs(c).edit().putString("ultima", latest).putLong("mirado", System.currentTimeMillis()).commit()
                    return true
                } finally {
                    h.disconnect()
                }
            } catch (e: IOException) {
                return false
            }
        }

        /** Downloads the new version and hands it to Android. The result arrives in [onReceive]. */
        @Throws(IOException::class)
        fun install(c: Context, manual: Boolean) {
            val v = available(c) ?: return
            synchronized(this) { if (installing) return; installing = true }
            val f = File(c.cacheDir, "nueva.apk")
            var delivered = false
            try {
                download("$REPO/download/v$v${c.getString(R.string.release_suffix)}/orilla.apk", f)
                verify(c, f)

                val installer = c.packageManager.packageInstaller
                for (s in installer.mySessions) {
                    try { installer.abandonSession(s.sessionId) } catch (e: SecurityException) { /* it was already closed */ }
                }
                val p = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                p.setAppPackageName(c.packageName)
                p.setSize(f.length())
                if (Build.VERSION.SDK_INT >= 31) p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                val id = installer.createSession(p)
                try {
                    installer.openSession(id).use { s ->
                        f.inputStream().use { input ->
                            s.openWrite("orilla.apk", 0, f.length()).use { o ->
                                copy(input, o)
                                s.fsync(o)
                            }
                        }
                        // Android fills in the result in this intent, so it has to be mutable
                        val r = PendingIntent.getBroadcast(
                            c, 900, Intent(c, AppUpdater::class.java).putExtra("manual", manual).putExtra("version", v),
                            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0),
                        )
                        s.commit(r.intentSender)
                        delivered = true
                    }
                } finally {
                    if (!delivered) installer.abandonSession(id)
                }
            } finally {
                f.delete()
                if (!delivered) installing = false
            }
        }

        /** What to say when [install] fails. */
        fun reason(c: Context, e: IOException): String = c.getString(if (e is OtherSignature) R.string.release_not_signed else R.string.release_failed)

        /** Android checks all of this again when installing; here it is to be able to say what is wrong. If the signature cannot be read, Android decides. */
        @Suppress("DEPRECATION")
        @SuppressLint("PackageManagerGetSignatures")
        private fun verify(c: Context, f: File) {
            val pm = c.packageManager
            val i = pm.getPackageArchiveInfo(f.path, PackageManager.GET_SIGNATURES)
            val mine = try {
                pm.getPackageInfo(c.packageName, PackageManager.GET_SIGNATURES)
            } catch (e: PackageManager.NameNotFoundException) {
                throw IOException(e)
            }
            if (i == null || i.packageName != c.packageName || i.versionCode <= mine.versionCode) throw IOException("the file is not a newer version")
            val signatures = i.signatures
            if (!signatures.isNullOrEmpty() && !signatures.contentEquals(mine.signatures)) throw OtherSignature()
        }

        /** Only HTTPS and only from GitHub, also in each redirect. */
        private fun isGitHub(u: URL): Boolean {
            val h = u.host.lowercase(Locale.ROOT)
            return u.protocol == "https" && (h == "github.com" || h.endsWith(".github.com") || h.endsWith(".githubusercontent.com"))
        }

        private fun download(url: String, f: File) {
            var u = URL(url)
            for (i in 0..MAX_REDIRECTS) {
                if (!isGitHub(u)) throw IOException("not from GitHub")
                val h = u.openConnection() as HttpURLConnection
                h.instanceFollowRedirects = false
                h.connectTimeout = 8000
                h.readTimeout = 15000
                try {
                    val code = h.responseCode
                    val next = h.getHeaderField("Location")
                    if (code in 300..399 && next != null) u = URL(u, next)
                    else if (code != 200) throw IOException("http $code")
                    else {
                        h.inputStream.use { input -> f.outputStream().use { copy(input, it) } }
                        return
                    }
                } finally {
                    h.disconnect()
                }
            }
            throw IOException("too many redirects")
        }

        private fun copy(input: InputStream, o: OutputStream) {
            val b = ByteArray(16384)
            var total = 0
            while (true) {
                val n = input.read(b)
                if (n <= 0) break
                total += n
                if (total > MAX_BYTES) throw IOException("too big")
                o.write(b, 0, n)
            }
        }
    }
}
