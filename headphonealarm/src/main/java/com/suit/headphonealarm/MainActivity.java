package com.suit.headphonealarm;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Lifecycle;

import com.google.android.gms.ads.AdView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/** Alarms that ring in the headphones only. This screen lists them and sets the options they share. */
public class MainActivity extends AppCompatActivity {

    private static final int MENU_PRIVACY = 1;

    private SharedPreferences prefs;
    private TextView status, headphones, exactNote, sound;
    private LinearLayout rows;
    private Button test, addAlarm;
    private List<Alarms.Alarm> alarms = new ArrayList<>();
    private AudioManager audio;
    private MediaPlayer testPlayer;
    private AdView adView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            show();
            handler.postDelayed(this, 15_000);
        }
    };
    private final Runnable stopTest = this::stopTest;
    private final ActivityResultLauncher<String[]> phoneSounds =
            registerForActivityResult(new PhoneFolders(), this::takeOwnSound);
    private final AudioDeviceCallback devices = new AudioDeviceCallback() {
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] added) { show(); }
        @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] removed) { stopTest(); show(); }
    };
    private final BroadcastReceiver done = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { reload(); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_activity);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        prefs = Alarms.prefs(this);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        status = findViewById(R.id.status);
        headphones = findViewById(R.id.headphones);
        exactNote = findViewById(R.id.exactNote);
        rows = findViewById(R.id.alarms);
        addAlarm = findViewById(R.id.addAlarm);
        test = findViewById(R.id.test);
        sound = findViewById(R.id.sound);
        RadioGroup fallback = findViewById(R.id.fallback);
        SeekBar volume = findViewById(R.id.volume);

        addAlarm.setOnClickListener(v -> pickTime(null));
        fallback.check(prefs.getBoolean("speakerFallback", false) ? R.id.fallbackSpeaker : R.id.fallbackVibrate);
        fallback.setOnCheckedChangeListener((g, id) -> prefs.edit().putBoolean("speakerFallback", id == R.id.fallbackSpeaker).apply());
        volume.setMax(100);
        volume.setProgress(prefs.getInt("volume", 60));
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int value, boolean fromUser) {
                if (fromUser) prefs.edit().putInt("volume", Math.max(5, value)).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        test.setOnClickListener(v -> { if (testPlayer == null) startTest(Sounds.chosen(this)); else stopTest(); });
        sound.setOnClickListener(v -> pickSound());
        exactNote.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
                } catch (RuntimeException ignored) {
                }
            }
        });

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    /** Reads the saved alarms again and redraws their rows. */
    private void reload() {
        alarms = Alarms.load(this);
        rows.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Alarms.Alarm a : alarms) {
            View row = inflater.inflate(R.layout.alarm_row, rows, false);
            TextView time = row.findViewById(R.id.time);
            SwitchCompat on = row.findViewById(R.id.onSwitch);
            CheckBox repeat = row.findViewById(R.id.repeat);
            View delete = row.findViewById(R.id.delete);
            Calendar t = Calendar.getInstance();
            t.set(Calendar.HOUR_OF_DAY, a.hour);
            t.set(Calendar.MINUTE, a.minute);
            time.setText(DateFormat.getTimeFormat(this).format(t.getTime()));
            time.setAlpha(a.enabled ? 1f : 0.45f);
            time.setOnClickListener(v -> pickTime(a));
            on.setChecked(a.enabled);
            on.setOnCheckedChangeListener((b, checked) -> {
                a.enabled = checked;
                a.snoozeAt = 0;
                time.setAlpha(checked ? 1f : 0.45f);
                if (checked) askNotifications();
                commit();
                show();
            });
            repeat.setChecked(a.repeat);
            repeat.setOnCheckedChangeListener((b, checked) -> {
                a.repeat = checked;
                Alarms.save(this, alarms);
            });
            delete.setVisibility(alarms.size() > 1 ? View.VISIBLE : View.GONE);
            delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setMessage(R.string.delete_confirm)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.delete, (d, w) -> {
                        Alarms.cancel(this, a.id);
                        alarms.remove(a);
                        commit();
                        reload();
                    })
                    .show());
            rows.addView(row);
        }
        addAlarm.setVisibility(alarms.size() < Alarms.MAX ? View.VISIBLE : View.GONE);
        show();
    }

    private void commit() {
        Alarms.save(this, alarms);
        Alarms.schedule(this);
    }

    /** Sets the time of an alarm, or of a new alarm when none is given. Either way it is switched on. */
    private void pickTime(Alarms.Alarm existing) {
        new TimePickerDialog(this, (view, hour, minute) -> {
            Alarms.Alarm a = existing;
            if (a == null) {
                a = Alarms.create(alarms);
                alarms.add(a);
            }
            a.hour = hour;
            a.minute = minute;
            a.enabled = true;
            a.snoozeAt = 0;
            askNotifications();
            commit();
            reload();
        }, existing == null ? 7 : existing.hour, existing == null ? 0 : existing.minute, DateFormat.is24HourFormat(this)).show();
    }

    /** The list of sounds. Tapping one plays it; OK keeps it. */
    private void pickSound() {
        stopTest();
        List<String> keys = new ArrayList<>(Arrays.asList(Sounds.KEYS));
        if (Sounds.hasOwn(this)) keys.add(0, Sounds.OWN);
        String[] names = new String[keys.size()];
        for (int i = 0; i < names.length; i++) names[i] = Sounds.name(this, keys.get(i));
        int[] picked = {Math.max(0, keys.indexOf(Sounds.chosen(this)))};
        new AlertDialog.Builder(this)
                .setTitle(R.string.alarm_sound)
                .setSingleChoiceItems(names, picked[0], (d, i) -> {
                    picked[0] = i;
                    stopTest();
                    startTest(keys.get(i));
                })
                .setNeutralButton(R.string.own_sound, (d, w) -> {
                    try {
                        phoneSounds.launch(new String[]{"audio/*", "application/ogg"});
                    } catch (ActivityNotFoundException e) {
                        Toast.makeText(this, R.string.sound_bad, Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    Sounds.choose(this, keys.get(picked[0]));
                    show();
                })
                .setOnDismissListener(d -> stopTest())
                .show();
    }

    /** The phone's file picker, opened on the phone's folders. Its own start page shows recent files, which leaves out most music. */
    private static final class PhoneFolders extends ActivityResultContracts.OpenDocument {
        @NonNull
        @Override
        public Intent createIntent(@NonNull Context context, @NonNull String[] types) {
            return super.createIntent(context, types).putExtra("android.provider.extra.INITIAL_URI",
                    DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:"));
        }
    }

    /** Takes in the sound picked from the phone, then plays it so the user hears what the alarm will be. */
    private void takeOwnSound(Uri uri) {
        if (uri == null || Sounds.copying) return;
        Sounds.copying = true;
        Context app = getApplicationContext();
        new Thread(() -> {
            boolean good = Sounds.takeOwn(app, uri);
            Sounds.copying = false;
            handler.post(() -> {
                if (!good) Toast.makeText(app, R.string.sound_bad, Toast.LENGTH_LONG).show();
                if (isDestroyed()) return;
                show();
                if (good && testPlayer == null && getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                    startTest(Sounds.OWN);
                }
            });
        }, "own-sound").start();
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private void show() {
        if (RingService.ringing) {
            startActivity(new Intent(this, RingActivity.class));
        }
        boolean enabled = false;
        for (Alarms.Alarm a : alarms) enabled |= a.enabled;
        long at = Alarms.nextTrigger(this);
        if (at == 0) {
            status.setText(R.string.alarm_off);
        } else {
            long minutes = Math.max(1, (at - System.currentTimeMillis() + 59_999) / 60_000);
            status.setText(getString(R.string.rings_in, getString(R.string.duration, (int) (minutes / 60), (int) (minutes % 60))));
        }
        boolean on = Headphones.connected(this);
        headphones.setText(on ? R.string.headphones_on : R.string.headphones_off);
        headphones.setTextColor(ContextCompat.getColor(this, on ? R.color.good : R.color.warn));
        exactNote.setVisibility(enabled && !Alarms.exactAllowed(this) ? View.VISIBLE : View.GONE);
        test.setText(testPlayer == null ? R.string.test : R.string.stop);
        sound.setText(Sounds.copying ? "…" : Sounds.name(this, Sounds.chosen(this)));
        sound.setEnabled(!Sounds.copying);
    }

    /** Plays a sound for a few seconds the same way the alarm will: as media. */
    private void startTest(String key) {
        try {
            testPlayer = Sounds.prepare(this, key, AudioAttributes.USAGE_MEDIA);
            testPlayer.start();
            handler.postDelayed(stopTest, 8_000);
        } catch (Exception e) {
            testPlayer = null;
        }
        show();
    }

    private void stopTest() {
        handler.removeCallbacks(stopTest);
        if (testPlayer != null) {
            MediaPlayer old = testPlayer;
            testPlayer = null;
            Players.release(old);
            show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
        if (audio != null) audio.registerAudioDeviceCallback(devices, handler);
        ContextCompat.registerReceiver(this, done, new IntentFilter(RingService.ACTION_DONE), ContextCompat.RECEIVER_NOT_EXPORTED);
        reload();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        stopTest();
        unregisterReceiver(done);
        if (audio != null) audio.unregisterAudioDeviceCallback(devices);
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (adView != null) adView.destroy();
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        menu.add(0, MENU_PRIVACY, 0, R.string.privacy_settings);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        menu.findItem(MENU_PRIVACY).setVisible(AdsConsent.privacyOptionsRequired(this));
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == MENU_PRIVACY) {
            AdsConsent.showPrivacyOptions(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
