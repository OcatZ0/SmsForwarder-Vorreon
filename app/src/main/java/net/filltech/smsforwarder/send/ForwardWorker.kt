package net.filltech.smsforwarder.send

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.filltech.smsforwarder.core.SendOutcome
import net.filltech.smsforwarder.core.classifyStatus
import net.filltech.smsforwarder.data.DestinationStatus
import net.filltech.smsforwarder.data.Settings
import net.filltech.smsforwarder.data.Store

private const val MAX_ATTEMPTS = 10

class ForwardWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val historyId = inputData.getLong(KEY_HISTORY_ID, 0)
        val phone = inputData.getString(KEY_PHONE) ?: return Result.failure()
        val message = inputData.getString(KEY_MESSAGE) ?: return Result.failure()

        val isLastAttempt = runAttemptCount >= MAX_ATTEMPTS - 1
        // Any crash must still end in a visible status, never a forever-PENDING entry.
        val outcome = try {
            classifyStatus(withContext(Dispatchers.IO) { RelayClient.send(Settings(applicationContext), phone, message) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SendOutcome.RETRY
        }
        if (outcome == SendOutcome.RETRY && !isLastAttempt) return Result.retry()

        val status = when (outcome) {
            SendOutcome.SENT -> DestinationStatus.SENT
            SendOutcome.QUEUED -> DestinationStatus.QUEUED
            else -> DestinationStatus.FAILED
        }
        Store.setStatus(applicationContext, historyId, phone, status)
        return Result.success()
    }

    companion object {
        const val KEY_HISTORY_ID = "historyId"
        const val KEY_PHONE = "phone"
        const val KEY_MESSAGE = "message"
    }
}

fun enqueueForward(ctx: Context, historyId: Long, phone: String, message: String) {
    val request = OneTimeWorkRequestBuilder<ForwardWorker>()
        .setInputData(workDataOf(
            ForwardWorker.KEY_HISTORY_ID to historyId,
            ForwardWorker.KEY_PHONE to phone,
            ForwardWorker.KEY_MESSAGE to message,
        ))
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
        .build()
    // Wait until WorkManager has stored the job, so the receiver cannot finish before it is saved.
    WorkManager.getInstance(ctx).enqueue(request).result.get()
}
