package com.lyldz.evc.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.lyldz.evc.BuildConfig
import com.lyldz.evc.R
import com.lyldz.evc.data.AppData
import com.lyldz.evc.domain.Update
import com.lyldz.evc.domain.isNewerVersion

private const val CHANNEL = "guncelleme"

/** Gösterilmesi gereken yeni sürüm; kontrol kapalıysa yok. */
fun AppData.availableUpdate(): Update? =
    latestUpdate?.takeIf { updateCheck && isNewerVersion(it.version, BuildConfig.VERSION_NAME) }

private fun downloadIntent(url: String) = Intent(Intent.ACTION_VIEW, url.toUri())

fun openDownload(context: Context, update: Update) {
    if (!update.url.startsWith("https://github.com/")) return
    try {
        context.startActivity(downloadIntent(update.url))
    } catch (_: ActivityNotFoundException) {
        // Tarayıcı yok.
    }
}

/** Her yeni sürüm için bir kez sistem bildirimi gönderir; gerekirse önce izin ister. */
@Composable
fun UpdateNotification(data: AppData, onNotified: (String) -> Unit) {
    val context = LocalContext.current
    val update = data.availableUpdate()?.takeIf { it.version != data.notifiedVersion }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (update != null) {
            if (granted) notify(context, update)
            onNotified(update.version)
        }
    }
    LaunchedEffect(update?.version) {
        if (update == null) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notify(context, update)
            onNotified(update.version)
        }
    }
}

@SuppressLint("MissingPermission") // İzin yukarıda kontrol edilir.
private fun notify(context: Context, update: Update) {
    if (!update.url.startsWith("https://github.com/")) return
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(
        NotificationChannel(CHANNEL, "Güncellemeler", NotificationManager.IMPORTANCE_DEFAULT),
    )
    val open = PendingIntent.getActivity(context, 0, downloadIntent(update.url), PendingIntent.FLAG_IMMUTABLE)
    val notification = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat_evc)
        .setContentTitle("Evc v${update.version} hazır")
        .setContentText("İndirmek için dokun.")
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    NotificationManagerCompat.from(context).notify(1, notification)
}
