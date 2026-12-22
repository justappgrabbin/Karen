package com.example.notifications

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
import com.example.MainActivity
import com.example.R

object ProjectNotificationHelper {

    private const val CHANNEL_ID = "karen_project_exec"
    const val EXTRA_OPEN_TAB = "karen_open_tab"
    const val TAB_PROJECTS = "PROJECTS"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Project Execution & Proactive Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Proactive project updates, milestone alerts, and start/completion notices from Karen OS"
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyProjectStarted(context: Context, projectId: String, projectTitle: String) {
        post(
            context = context,
            notificationId = projectId.hashCode(),
            title = "Project Started: $projectTitle",
            body = "Autonomous execution engine & MCP/neural pipeline running.",
        )
    }

    fun notifyProjectMilestone(
        context: Context,
        projectId: String,
        projectTitle: String,
        progressPct: Int,
        stepTitle: String,
        detail: String,
    ) {
        post(
            context = context,
            notificationId = projectId.hashCode(),
            title = "$projectTitle ($progressPct%): $stepTitle",
            body = detail,
        )
    }

    fun notifyProjectCompleted(context: Context, projectId: String, projectTitle: String, deliverablesCount: Int) {
        post(
            context = context,
            notificationId = projectId.hashCode(),
            title = "Project Completed: $projectTitle",
            body = "$deliverablesCount deliverable(s) synthesized, verified, and stored in vault.",
        )
    }

    fun notifyProjectStopped(context: Context, projectId: String, projectTitle: String, reason: String) {
        post(
            context = context,
            notificationId = projectId.hashCode(),
            title = "Project Stopped: $projectTitle",
            body = reason,
        )
    }

    fun notifyProactiveProjectPulse(
        context: Context,
        headline: String,
        summaryBody: String,
    ) {
        post(
            context = context,
            notificationId = 42099,
            title = headline,
            body = summaryBody,
        )
    }

    private fun post(context: Context, notificationId: Int, title: String, body: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_PROJECTS)
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notif)
        }
    }
}
