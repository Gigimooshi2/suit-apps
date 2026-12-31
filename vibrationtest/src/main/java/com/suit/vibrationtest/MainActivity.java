package com.suit.vibrationtest;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

/** One big button that makes the phone vibrate, and a clear answer whether the motor works. */
public class MainActivity extends BaseActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Motor motor;
    private PhoneView phone;
    private TextView status, strength;
    private SeekBar bar;
    private RadioGroup modes;
    private Button go;
    private View ask, help;
    private boolean running;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setup(R.layout.main_activity);
        motor = new Motor(this);
        phone = findViewById(R.id.phone);
        status = findViewById(R.id.status);
        strength = findViewById(R.id.strength);
        bar = findViewById(R.id.bar);
        modes = findViewById(R.id.modes);
        go = findViewById(R.id.go);
        ask = findViewById(R.id.ask);
        help = findViewById(R.id.help);
        go.setOnClickListener(v -> {
            if (running) finishRun(true);
            else start();
        });
        modes.setOnCheckedChangeListener((group, id) -> { if (running) start(); });
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int value, boolean byUser) { showStrength(); }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { if (running) start(); }
        });
        findViewById(R.id.yes).setOnClickListener(v -> answer(true));
        findViewById(R.id.no).setOnClickListener(v -> answer(false));
        findViewById(R.id.settings).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_SOUND_SETTINGS));
            } catch (ActivityNotFoundException e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        String demo = getIntent().getStringExtra("demo");  // for the store pictures
        boolean strengths = motor.hasStrengths() || demo != null;
        bar.setVisibility(strengths ? View.VISIBLE : View.GONE);
        strength.setVisibility(strengths ? View.VISIBLE : View.GONE);
        showStrength();
        say(motor.exists() || demo != null ? R.string.ready : R.string.no_motor, false);
        go.setEnabled(motor.exists() || demo != null);
        go.setAlpha(go.isEnabled() ? 1 : .4f);
        if (demo != null) demo(demo);
    }

    private int percent() { return (bar.getProgress() + 1) * 10; }

    private void showStrength() { strength.setText(getString(R.string.strength, percent())); }

    private void say(int text, boolean good) {
        status.setText(text);
        status.setTextColor(good ? ContextCompat.getColor(this, R.color.good) : strength.getCurrentTextColor());
    }

    private void start() {
        handler.removeCallbacksAndMessages(null);
        int id = modes.getCheckedRadioButtonId();
        Pattern p = Pattern.of(id == R.id.pulses ? Pattern.PULSES : id == R.id.nonstop ? Pattern.NONSTOP : Pattern.BUZZ);
        motor.run(p, percent());
        phone.start(p);
        phone.setKeepScreenOn(true);  // Android stops the motor when the screen goes off
        running = true;
        go.setText(R.string.stop);
        say(R.string.now, false);
        ask.setVisibility(View.GONE);
        help.setVisibility(View.GONE);
        if (p.length() >= 0) handler.postDelayed(() -> finishRun(true), p.length() + 100);
    }

    private void finishRun(boolean question) {
        handler.removeCallbacksAndMessages(null);
        motor.stop();
        phone.stop();
        phone.setKeepScreenOn(false);
        running = false;
        go.setText(R.string.vibrate);
        say(R.string.ready, false);
        if (question) {
            ask.setVisibility(View.VISIBLE);
            showBottom();
        }
    }

    private void answer(boolean felt) {
        ask.setVisibility(View.GONE);
        help.setVisibility(felt ? View.GONE : View.VISIBLE);
        say(felt ? R.string.works : R.string.silent, felt);
        if (!felt) showBottom();
        else findViewById(R.id.scroll).scrollTo(0, 0);
    }

    /** On small screens the question comes below the button. */
    private void showBottom() {
        View scroll = findViewById(R.id.scroll);
        scroll.post(() -> scroll.scrollTo(0, 100000));
    }

    @Override
    protected void onPause() {
        if (running) finishRun(false);
        super.onPause();
    }

    private void demo(String what) {
        if (what.equals("run")) {
            modes.check(R.id.nonstop);
            phone.freeze();
            go.setText(R.string.stop);
            say(R.string.now, false);
        } else if (what.equals("ask")) finishRun(true);
        else if (what.equals("yes")) answer(true);
        else if (what.equals("no")) answer(false);
        else if (what.equals("none")) {
            say(R.string.no_motor, false);
            bar.setVisibility(View.GONE);
            strength.setVisibility(View.GONE);
            go.setEnabled(false);
            go.setAlpha(.4f);
        }
    }
}
