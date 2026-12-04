package com.stride.app;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

/**
 * Reads the phone's hardware step counter (TYPE_STEP_COUNTER). The hardware keeps
 * counting all day even when the app is closed. Each time the app asks, we turn the
 * running total into "steps today" and keep a history of finished days.
 */
@CapacitorPlugin(
    name = "StepCounter",
    permissions = { @Permission(strings = { Manifest.permission.ACTIVITY_RECOGNITION }, alias = "activity") }
)
public class StepCounterPlugin extends Plugin {

    @PluginMethod
    public void reset(PluginCall call) {
        getContext().getSharedPreferences("stride_steps", Context.MODE_PRIVATE).edit().clear().apply();
        call.resolve();
    }

    @PluginMethod
    public void getSteps(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 29 && getPermissionState("activity") != PermissionState.GRANTED) {
            requestPermissionForAlias("activity", call, "permDone");
            return;
        }
        read(call);
    }

    @PermissionCallback
    private void permDone(PluginCall call) {
        if (getPermissionState("activity") == PermissionState.GRANTED) {
            read(call);
        } else {
            call.reject("Permission denied");
        }
    }

    private void read(PluginCall call) {
        final SensorManager sm = (SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
        Sensor sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if (sensor == null) {
            call.reject("No step counter on this device");
            return;
        }
        final AtomicBoolean done = new AtomicBoolean(false);
        final SensorEventListener listener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent e) {
                if (done.getAndSet(true)) return;
                sm.unregisterListener(this);
                try {
                    call.resolve(update((long) e.values[0]));
                } catch (Exception ex) {
                    call.reject(String.valueOf(ex.getMessage()));
                }
            }

            @Override
            public void onAccuracyChanged(Sensor s, int accuracy) {}
        };
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL);
        new Handler(Looper.getMainLooper()).postDelayed(
            () -> {
                if (!done.getAndSet(true)) {
                    sm.unregisterListener(listener);
                    call.reject("No step reading");
                }
            },
            4000
        );
    }

    private JSObject update(long cnt) throws Exception {
        SharedPreferences p = getContext().getSharedPreferences("stride_steps", Context.MODE_PRIVATE);
        String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String sd = p.getString("day", "");
        long base = p.getLong("base", 0);
        long acc = p.getLong("acc", 0);
        long last = p.getLong("last", 0);
        JSONObject hist = new JSONObject(p.getString("hist", "{}"));

        boolean reboot = !sd.isEmpty() && cnt < last;
        if (sd.isEmpty()) {
            // First ever reading: start counting from now.
            base = cnt;
            acc = 0;
        } else {
            if (reboot) {
                // The hardware counter restarts at 0 after a reboot: bank what we had.
                acc = acc + (last - base);
                base = 0;
            }
            if (!sd.equals(day)) {
                // A new day began since the last reading: save the finished day.
                long prev = reboot ? acc : acc + (last - base);
                hist.put(sd, prev);
                base = reboot ? 0 : last;
                acc = 0;
            }
        }
        long today = acc + (cnt - base);

        p.edit()
            .putString("day", day)
            .putLong("base", base)
            .putLong("acc", acc)
            .putLong("last", cnt)
            .putString("hist", hist.toString())
            .apply();

        JSObject r = new JSObject();
        r.put("today", today);
        r.put("day", day);
        r.put("history", new JSObject(hist.toString()));
        return r;
    }
}
