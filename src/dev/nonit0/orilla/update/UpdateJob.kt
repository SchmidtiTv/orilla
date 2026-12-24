package dev.nonit0.orilla.update

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import dev.nonit0.orilla.weather.Weather
import dev.nonit0.orilla.widget.Widget
import java.io.IOException
import kotlin.concurrent.thread

/** Background jobs when there is a connection: the weather every half hour and the app version once a day. They survive reboots. */
class UpdateJob : JobService() {
    override fun onStartJob(p: JobParameters): Boolean {
        val c = applicationContext
        thread {
            val ok = if (p.jobId == VERSION) updateApp(c) else Widget.refresh(c, Widget.placesWithWidget(c), true, 15 * Weather.MINUTE)
            jobFinished(p, !ok)
        }
        return true
    }

    override fun onStopJob(p: JobParameters): Boolean = true

    companion object {
        private const val WEATHER = 1
        private const val VERSION = 2

        fun schedule(c: Context) = schedule(c, WEATHER, 30 * Weather.MINUTE)
        fun cancel(c: Context) = c.getSystemService(JobScheduler::class.java).cancel(WEATHER)

        @JvmStatic
        fun scheduleVersionCheck(c: Context) {
            if (AppUpdater.wantsAuto(c)) schedule(c, VERSION, 24 * Weather.HOUR)
            else c.getSystemService(JobScheduler::class.java).cancel(VERSION)
        }

        private fun schedule(c: Context, id: Int, period: Long) {
            val j = c.getSystemService(JobScheduler::class.java)
            val service = ComponentName(c, UpdateJob::class.java)
            // One left over from when this class had another name has to be replaced
            if (j.getPendingJob(id)?.service == service) return
            j.schedule(
                JobInfo.Builder(id, service)
                    .setPeriodic(period).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build()
            )
        }

        /** Returns false if it has to be tried again in a while. */
        private fun updateApp(c: Context): Boolean {
            if (!AppUpdater.isAuto(c)) return true
            if (!AppUpdater.check(c)) return false
            val v = AppUpdater.available(c)
            if (v == null || v == AppUpdater.prefs(c).getString("fallida", "")) return true
            if (AppUpdater.foreground > 0) return false
            return try { AppUpdater.install(c, false); true } catch (e: IOException) { false }
        }
    }
}
