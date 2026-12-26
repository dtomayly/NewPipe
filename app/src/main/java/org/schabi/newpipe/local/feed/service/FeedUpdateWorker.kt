package org.schabi.newpipe.local.feed.service

import android.content.Context
import android.util.Log
import androidx.preference.PreferenceManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.rxjava3.RxWorker
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.Single
import java.util.concurrent.TimeUnit
import org.schabi.newpipe.App
import org.schabi.newpipe.R
import org.schabi.newpipe.database.subscription.NotificationMode
import org.schabi.newpipe.ktx.getStringSafe
import org.schabi.newpipe.local.feed.notifications.NotificationHelper

/**
 * Periodically loads new streams of all subscriptions while the app is not being used, so that the
 * feed is already up to date when the user opens it.
 *
 * Android stops workers after ten minutes. What was loaded until then is kept, and the remaining
 * subscriptions are loaded when Android retries, since only outdated ones are considered.
 */
class FeedUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : RxWorker(appContext, workerParams) {

    private val feedLoadManager = FeedLoadManager(appContext)

    override fun createWork(): Single<Result> {
        val intervalSeconds = getIntervalSeconds(applicationContext)
        if (intervalSeconds <= 0) {
            return Single.just(Result.success())
        }

        return feedLoadManager
            .startLoading(
                // subscriptions which the user has refreshed recently can wait until the next time
                customOutdatedThresholdSeconds = intervalSeconds / 2,
                inBackground = true
            )
            .observeOn(AndroidSchedulers.mainThread())
            .map { feed ->
                notifyAboutNewStreams(feed.mapNotNull { it.value })
                Result.success()
            }
            .doOnDispose { feedLoadManager.cancel() }
            .doOnError { Log.e(TAG, "Error while updating the feed in background", it) }
            // not worth bothering the user, the feed will be updated the next time
            .onErrorReturnItem(Result.failure())
    }

    /**
     * Streams loaded here are not new anymore for the worker which shows notifications about new
     * streams, so the notifications need to be shown by this worker.
     */
    private fun notifyAboutNewStreams(updates: List<FeedUpdateInfo>) {
        if (!NotificationHelper.areNewStreamsNotificationsEnabled(applicationContext) ||
            !NotificationHelper.areNotificationsEnabledOnDevice(applicationContext)
        ) {
            return
        }

        val notificationHelper = NotificationHelper(applicationContext)
        updates
            .filter { it.notificationMode == NotificationMode.ENABLED && it.newStreams.isNotEmpty() }
            .forEach { notificationHelper.displayNewStreamsNotifications(it) }
    }

    companion object {
        private val TAG = FeedUpdateWorker::class.java.simpleName
        private const val WORK_NAME = App.PACKAGE_NAME + "_feed_update"

        private fun getIntervalSeconds(context: Context): Long {
            return PreferenceManager.getDefaultSharedPreferences(context)
                .getStringSafe(
                    context.getString(R.string.feed_background_update_interval_key),
                    context.getString(R.string.feed_background_update_interval_default_value)
                )
                .toLong()
        }

        /**
         * Schedule background updates with the interval chosen by the user, or cancel them if the
         * user disabled them. Does not influence when the next update happens if nothing changed.
         */
        @JvmStatic
        fun initialize(context: Context) {
            val intervalSeconds = getIntervalSeconds(context)
            if (intervalSeconds <= 0) {
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
                return
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .setRequiresBatteryNotLow(true)
                .build()
            val request = PeriodicWorkRequest
                .Builder(FeedUpdateWorker::class.java, intervalSeconds, TimeUnit.SECONDS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}
