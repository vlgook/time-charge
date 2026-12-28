package io.github.vlgook.timecharge

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

/** Страховка раз на 15 хвилин: якщо прошивка скасувала будильник, завдання оновить віджет і поставить його знову. */
class RefreshJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        TimeChargeWidget.background(this)
        val app = applicationContext
        Thread {
            try { WatchLink.ask(app) } finally { jobFinished(params, false) }
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = false

    companion object {
        private const val ID = 1
        private const val PERIOD = 15 * 60_000L

        fun ensure(ctx: Context) {
            val js = ctx.getSystemService(JobScheduler::class.java)
            if (js.getPendingJob(ID) != null) return
            js.schedule(JobInfo.Builder(ID, ComponentName(ctx, RefreshJob::class.java))
                .setPeriodic(PERIOD).setPersisted(true).build())
        }

        fun cancel(ctx: Context) = ctx.getSystemService(JobScheduler::class.java).cancel(ID)
    }
}
