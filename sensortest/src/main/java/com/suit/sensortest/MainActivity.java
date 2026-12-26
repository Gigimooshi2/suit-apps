package com.suit.sensortest;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Lists the phone's sensors, says which ones exist and work, and shows their live readings. */
public class MainActivity extends BaseActivity implements SensorEventListener {

    private static final int[] TYPES = {
            Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE, Sensor.TYPE_MAGNETIC_FIELD,
            Sensor.TYPE_PROXIMITY, Sensor.TYPE_LIGHT, Sensor.TYPE_PRESSURE,
            Sensor.TYPE_GRAVITY, Sensor.TYPE_LINEAR_ACCELERATION, Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_AMBIENT_TEMPERATURE, Sensor.TYPE_RELATIVE_HUMIDITY};
    private static final int[] NAMES = {
            R.string.s_accel, R.string.s_gyro, R.string.s_mag,
            R.string.s_prox, R.string.s_light, R.string.s_press,
            R.string.s_grav, R.string.s_lin, R.string.s_rot,
            R.string.s_temp, R.string.s_hum};
    private static final int[] AXES = {3, 3, 3, 1, 1, 1, 3, 3, 3, 1, 1};
    private static final String[] UNITS = {"m/s\u00B2", "rad/s", "\u00B5T", "cm", "lx", "hPa", "m/s\u00B2", "m/s\u00B2", "", "\u00B0C", "%"};
    /** Readings of a phone lying on a table, for store pictures (started with the test-only extra "demo"). */
    private static final float[][] DEMO = {
            {0.12f, 0.31f, 9.78f}, {0.01f, -0.02f, 0.00f}, {-18.4f, 6.2f, -41.7f},
            {5.0f}, {320.0f}, {1013.2f},
            {0.11f, 0.30f, 9.80f}, {0.01f, 0.01f, -0.02f}, {0.02f, 0.01f, 0.71f},
            null, null};
    private static final long REDRAW_MS = 250;

    private SensorManager manager;
    private final Sensor[] sensors = new Sensor[TYPES.length];
    private final TextView[] stateV = new TextView[TYPES.length];
    private final TextView[] valueV = new TextView[TYPES.length];
    private final boolean[] present = new boolean[TYPES.length];
    private final boolean[] working = new boolean[TYPES.length];
    private final long[] drawnAt = new long[TYPES.length];
    private boolean demo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup(R.layout.main_activity);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        demo = getIntent().getStringExtra("demo") != null;
        manager = (SensorManager) getSystemService(SENSOR_SERVICE);
        LinearLayout list = findViewById(R.id.list);
        for (int i = 0; i < TYPES.length; i++) {
            if (demo) present[i] = DEMO[i] != null;
            else {
                sensors[i] = manager == null ? null : manager.getDefaultSensor(TYPES[i]);
                present[i] = sensors[i] != null;
            }
            View row = getLayoutInflater().inflate(R.layout.sensor_row, list, false);
            ((TextView) row.findViewById(R.id.name)).setText(NAMES[i]);
            stateV[i] = row.findViewById(R.id.state);
            valueV[i] = row.findViewById(R.id.value);
            list.addView(row);
            if (present[i]) {
                stateV[i].setText(R.string.waiting);
                stateV[i].setTextColor(getColor(R.color.wait));
                valueV[i].setText(Readings.format(AXES[i], UNITS[i], null));
            } else {
                stateV[i].setText(R.string.missing);
                stateV[i].setTextColor(getColor(R.color.off));
                valueV[i].setVisibility(View.GONE);
            }
        }
        ((TextView) findViewById(R.id.summary)).setText(
                getString(R.string.found, Readings.count(present), TYPES.length));
        if (demo) for (int i = 0; i < TYPES.length; i++) if (present[i]) show(i, DEMO[i]);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (demo || manager == null) return;
        for (Sensor s : sensors) if (s != null) manager.registerListener(this, s, SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    protected void onPause() {
        if (manager != null) manager.unregisterListener(this);
        super.onPause();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        int type = event.sensor.getType();
        for (int i = 0; i < TYPES.length; i++) {
            if (TYPES[i] != type) continue;
            long now = SystemClock.elapsedRealtime();
            if (drawnAt[i] != 0 && now - drawnAt[i] < REDRAW_MS) return;
            drawnAt[i] = now;
            show(i, event.values);
            return;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    private void show(int i, float[] values) {
        if (!working[i] && Readings.valid(AXES[i], values)) {
            working[i] = true;
            stateV[i].setText(R.string.working);
            stateV[i].setTextColor(getColor(R.color.ok));
        }
        valueV[i].setText(Readings.format(AXES[i], UNITS[i], values));
    }
}
