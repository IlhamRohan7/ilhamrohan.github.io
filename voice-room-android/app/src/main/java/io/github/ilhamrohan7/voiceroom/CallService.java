package io.github.ilhamrohan7.voiceroom;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

// Keeps the app (and its WebView call) alive in the background while in a room.
public class CallService extends Service {
    PowerManager.WakeLock lock;

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        Notification.Builder nb;
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("call", "Voice call", NotificationManager.IMPORTANCE_LOW));
            nb = new Notification.Builder(this, "call");
        } else nb = new Notification.Builder(this);
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
            PendingIntent.FLAG_IMMUTABLE);
        Notification n = nb.setContentTitle("Voice Room").setContentText("In a call. Tap to open.")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentIntent(open).setOngoing(true).build();
        if (Build.VERSION.SDK_INT >= 30) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        else startForeground(1, n);
        if (lock == null) {
            lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "voiceroom:call");
            lock.acquire(4 * 60 * 60 * 1000L); // shortcut: 4 h cap so a forgotten call can't drain the battery forever
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent i) { stopSelf(); }

    @Override
    public void onDestroy() {
        if (lock != null && lock.isHeld()) lock.release();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) { return null; }
}
