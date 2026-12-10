package br.com.autohdmi;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.os.UserManager;
import android.util.Log;

/** Short-lived foreground work, not a watchdog or a persistent service. */
public final class BootGuardService extends Service {
    private static final String CHANNEL = "autohdmi_boot";
    private static final int ID = 1501;
    private static final long MAX_MS = 75000L;
    // Empirical HY300-A readiness margin, not a video-ready signal.
    private static final long READY_DELAY_MS = 8000L;
    static boolean running;
    static boolean fallbackPending;
    static void exitWhenIdle() {
        // Exit only our own process, after its work is done. Unlike force-stop,
        // this does not ask PackageManager to mark the package stopped.
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!running && !fallbackPending && !MainActivity.uiVisible) {
                android.os.Process.killProcess(android.os.Process.myPid());
            }
        }, 400L);
    }
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long started;
    private long unlockedAt = -1;
    private int boot = -1;
    private boolean attempted;
    private boolean active;
    private void guardStatus(String s) {
        MainActivity.prefs(this).edit().putString("guard", s).commit();
        Log.i(BootReceiver.TAG, s + " elapsed_ms=" + SystemClock.elapsedRealtime());
    }
    private final Runnable stop = () -> {
        guardStatus("Temporary service stopped");
        stopForeground(true);
        stopSelf();
    };
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!active || attempted) return;
            if (BootReceiver.requested(MainActivity.prefs(BootGuardService.this), boot)) return;
            long now = SystemClock.elapsedRealtime();
            if (now - started >= MAX_MS || boot != MainActivity.boot(BootGuardService.this)) return;
            UserManager um = getSystemService(UserManager.class);
            if (um != null && um.isUserUnlocked()) {
                if (unlockedAt < 0) unlockedAt = now;
                if (now - unlockedAt >= READY_DELAY_MS) {
                    // Hand off directly to the manufacturer's activity; no intermediary window.
                    // The service remains foreground briefly while the firmware finishes boot.
                    attempted = BootReceiver.requestSource(BootGuardService.this, boot, "Guarded Direct Boot (8s)");
                    // Retry only a synchronous exception, never a successful
                    // request: returning Home must remain a user choice.
                    if (attempted) return;
                    handler.postDelayed(this, 2000L);
                    return;
                }
            }
            handler.postDelayed(this, 150L);
        }
    };
    @Override public void onCreate() {
        super.onCreate();
        running = true;
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26 && manager != null) {
            manager.createNotificationChannel(new NotificationChannel(CHANNEL, "HDMI startup", NotificationManager.IMPORTANCE_LOW));
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("AutoHDMI")
                .setContentText("Preparing HDMI input").setOngoing(true).setShowWhen(false);
        startForeground(ID, b.build());
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (active) return START_NOT_STICKY;
        boot = intent == null ? -1 : intent.getIntExtra("boot", -1);
        if (boot < 0 || boot != MainActivity.boot(this)) {
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        active = true;
        started = SystemClock.elapsedRealtime();
        guardStatus("Temporary foreground service running");
        handler.postDelayed(stop, MAX_MS);
        handler.post(tick);
        return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() {
        active = false;
        running = false;
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
        exitWhenIdle();
    }
}
