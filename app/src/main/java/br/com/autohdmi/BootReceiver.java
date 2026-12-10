package br.com.autohdmi;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

public final class BootReceiver extends BroadcastReceiver {
    static final String TAG = "AutoHDMI";
    static boolean requested(SharedPreferences p, int boot) {
        return boot >= 0 && p.getInt("requested_boot", -1) == boot;
    }
    static void record(Context c, String result) {
        MainActivity.prefs(c).edit().putString("result", result).commit();
        Log.i(TAG, result + " elapsed_ms=" + SystemClock.elapsedRealtime());
    }
    static boolean requestSource(Context c, int boot, String method) {
        SharedPreferences p = MainActivity.prefs(c);
        if (requested(p, boot)) return true;
        try {
            c.startActivity(MainActivity.source().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            p.edit().putInt("requested_boot", boot)
                    .putLong("request_ms", SystemClock.elapsedRealtime())
                    .putString("result", method + ": request sent; HDMI not confirmed").commit();
            Log.i(TAG, method + " HDMI request boot=" + boot + " elapsed_ms=" + SystemClock.elapsedRealtime());
            return true;
        } catch (RuntimeException e) {
            record(c, method + ": failed " + e.getClass().getSimpleName());
            Log.e(TAG, "HDMI launch failed", e);
            return false;
        }
    }
    @Override public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        boolean early = Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action);
        if (!early && !Intent.ACTION_BOOT_COMPLETED.equals(action)) return;
        Context c = context.getApplicationContext();
        int boot = MainActivity.boot(c);
        SharedPreferences p = MainActivity.prefs(c);
        String prefix = early ? "locked" : "normal";
        if (boot >= 0 && p.getInt(prefix + "_boot", -1) == boot) return;
        p.edit().putInt(prefix + "_boot", boot).putLong(prefix + "_ms", SystemClock.elapsedRealtime()).commit();
        Log.i(TAG, action + " boot=" + boot + " elapsed_ms=" + SystemClock.elapsedRealtime());
        if (requested(p, boot)) {
            BootGuardService.exitWhenIdle();
            return;
        }
        if (early) {
            if (boot < 0) return;
            try {
                Intent guard = new Intent(c, BootGuardService.class).putExtra("boot", boot);
                if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(guard);
                else c.startService(guard);
            } catch (RuntimeException e) {
                record(c, "Direct Boot: failed ao iniciar servico temporario");
                Log.e(TAG, "Service failed", e);
            }
            return;
        }
        // An active guard owns the timing; the normal broadcast must not
        // preempt its readiness margin or duplicate a source request.
        if (BootGuardService.running) return;
        // Fallback from 1.2 only when the early guard is unavailable.
        BootGuardService.fallbackPending = true;
        final PendingResult pending = goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try { requestSource(c, boot, "BOOT_COMPLETED fallback"); }
            finally { pending.finish(); BootGuardService.fallbackPending = false; BootGuardService.exitWhenIdle(); }
        }, 4000L);
    }
}
