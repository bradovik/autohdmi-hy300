package br.com.autohdmi;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private TextView status;
    // Only touched on the main thread, in the same process as the boot guard.
    static boolean uiVisible;
    @Override protected void onStart() {
        super.onStart();
        uiVisible = true;
    }
    @Override protected void onStop() {
        uiVisible = false;
        super.onStop();
        BootGuardService.exitWhenIdle();
    }
    static SharedPreferences prefs(Context c) {
        return c.createDeviceProtectedStorageContext().getSharedPreferences("native_hdmi_v16", Context.MODE_PRIVATE);
    }
    static int boot(Context c) {
        return Settings.Global.getInt(c.getContentResolver(), "boot_count", -1);
    }
    static Intent source() {
        return new Intent().setClassName("com.hisilicon.tvsetting",
                "com.hisilicon.tvsetting.main.QuickSourceActivity");
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(36,36,36,36);
        TextView title = new TextView(this);
        title.setText("AutoHDMI 1.6 | HY300-A");
        title.setTextSize(26);
        layout.addView(title);
        status = new TextView(this);
        status.setTextSize(18);
        layout.addView(status);
        Button test = new Button(this);
        test.setText("Open HDMI now");
        test.setOnClickListener(v -> {
            try {
                startActivity(source());
                int current = boot(this);
                prefs(this).edit().putInt("requested_boot", current)
                        .putLong("request_ms", SystemClock.elapsedRealtime())
                        .putString("result", "Manual request sent").commit();
                finish();
            } catch (RuntimeException e) {
                Toast.makeText(this, e.toString(), Toast.LENGTH_LONG).show();
                Log.e("AutoHDMI", "Native launch test failed", e);
            }
        });
        layout.addView(test);
        Button close = new Button(this);
        close.setText("Close");
        close.setOnClickListener(v -> finish());
        layout.addView(close);
        setContentView(layout);
        test.requestFocus();
    }
    @Override public void onResume() {
        super.onResume();
        SharedPreferences p = prefs(this);
        int b = boot(this);
        status.setText("Current boot: " + b
                + "\nDirect Boot received: " + p.getInt("locked_boot", -1)
                + " | " + p.getLong("locked_ms", -1L) + " ms"
                + "\nBOOT_COMPLETED received: " + p.getInt("normal_boot", -1)
                + " | " + p.getLong("normal_ms", -1L) + " ms"
                + "\nLast request boot: " + p.getInt("requested_boot", -1)
                + " | " + p.getLong("request_ms", -1L) + " ms"
                + "\nResult: " + p.getString("result", "Waiting for boot")
                + "\nTemporary service: " + p.getString("guard", "Not started")
                + "\nNo accessibility service. Times are since boot.");
    }
}
