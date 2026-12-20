package app.myjournal2

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.myjournal2.data.JournalDatabase
import app.myjournal2.data.Letter
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * "Your letter is ready to open" on the morning of a sealed letter's open date. WorkManager keeps
 * the job in its own database and reschedules it after a reboot, so no boot receiver is needed.
 */
object LetterReminder {
    private const val CHANNEL = "letters"

    fun schedule(context: Context, letter: Letter) {
        val at = LocalDateTime.of(LocalDate.parse(letter.openOn), LocalTime.of(9, 0)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val delay = (at - System.currentTimeMillis()).coerceAtLeast(0)
        val work = OneTimeWorkRequestBuilder<LetterWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("year" to letter.writtenYear, "id" to letter.id))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("letter-${letter.id}", ExistingWorkPolicy.REPLACE, work)
    }

    fun cancel(context: Context, id: String) = WorkManager.getInstance(context).cancelUniqueWork("letter-$id")

    fun canNotify(context: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(context: Context, year: Int, id: String) {
        if (!canNotify(context)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Letters to future me", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            context, id.hashCode(),
            Intent(context, MainActivity::class.java).putExtra(MainActivity.OPEN_LETTERS, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_moon)
            .setContentTitle("Your letter from $year is ready to open")
            .setContentText("Past you left you something. Open Goal Crusher to read it.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify(id.hashCode(), n) } catch (_: SecurityException) { }
    }
}

class LetterWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString("id") ?: return Result.success()
        // Only if the letter is still there and sealed.
        if (JournalDatabase.get(applicationContext).dao().letter(id)?.sealedAt == null) return Result.success()
        LetterReminder.show(applicationContext, inputData.getInt("year", 0), id)
        return Result.success()
    }
}
