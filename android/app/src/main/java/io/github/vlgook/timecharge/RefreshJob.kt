package io.github.vlgook.timecharge

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

/** Страховка раз на 15 хвилин: якщо прошивка скасувала будильник, завдання оновить віджет і поставить його знову. */
class RefreshJob : JobService() {
    @Volatile private var stopped = false
    @Volatile private var worker: Thread? = null

    override fun onStartJob(params: JobParameters): Boolean {
        stopped = false
        TimeChargeWidget.background(this)
        val app = applicationContext
        worker = Thread {
            try {
                WatchLink.ask(app)
            } finally {
                worker = null
                if (!stopped) jobFinished(params, false)
            }
        }.also { it.start() }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        stopped = true
        worker?.interrupt()
        worker = null
        return false
    }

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
